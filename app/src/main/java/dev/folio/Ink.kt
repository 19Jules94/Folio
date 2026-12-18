package dev.folio

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*
import kotlinx.coroutines.*

class Trace(private val tool:Tool,color:Int,private val width:Float,alpha:Int,private val smoothing:Float=.55f){
    private val variable=tool==Tool.Pen||tool==Tool.Pencil
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{
        this.color=color
        this.alpha=alpha
        strokeCap=Paint.Cap.ROUND
        strokeJoin=Paint.Join.ROUND
        style=if(variable)Paint.Style.FILL else Paint.Style.STROKE
        strokeWidth=width
    }
    private val path=Path()
    private var last:Sample?=null
    private var mx=0f
    private var my=0f
    fun append(raw:Sample){
        val prev=last
        // Smooth pressure spikes, preserving original samples and the exact tip endpoint.
        val q=if(variable&&prev!=null)raw.copy(p=raw.p+(prev.p-raw.p)*.32f) else raw
        if(prev==null){
            mx=q.x;my=q.y
            path.moveTo(mx,my)
            path.rLineTo(.001f,0f)
        }else{
            val x=smooth(prev.x,q.x)
            val y=smooth(prev.y,q.y)
            val strength=(1f-smoothing)*.44f
            val cx=prev.x+((mx+x)/2-prev.x)*strength
            val cy=prev.y+((my+y)/2-prev.y)*strength
            if(!variable)path.quadTo(cx,cy,x,y)
            else{
                val dx=x-mx
                val dy=y-my
                val r=thickness(tool,width,prev.p)/2
                val norm=r/max(.001f,hypot(dx,dy))
                val u=-dy*norm
                val v=dx*norm
                path.moveTo(mx+u,my+v)
                path.quadTo(cx+u,cy+v,x+u,y+v)
                path.lineTo(x-u,y-v)
                path.quadTo(cx-u,cy-v,mx-u,my-v)
                path.close()
                path.addCircle(mx,my,r,Path.Direction.CCW)
            }
            mx=x; my=y
        }
        last=q
    }
    fun finish(){last?.let{append(it)}}
    fun draw(c:Canvas)=c.drawPath(path,paint)
}
fun Line.trace()=Trace(tool,color,width,alpha,smoothing).also{t->points.forEach(t::append);t.finish()}

class InkView(context:Context):View(context){
    private var w=840f
    private var h=1188f
    private var page=Page()
    private var pages=listOf(page)
    private var active=0
    private var document=""
    private val pull=PullPage(resources.displayMetrics.density)
    private var navigating=false
    private var pinching=false
    private var blocked=false
    private val neighbours=android.util.LruCache<String,Pair<Page,Picture>>(6)
    private var fragments:List<Element>?=null
    var erase:(List<Element>)->Unit={}
    var onPage:(Int)->Unit={}
    var onPull:(Int)->Unit={}
    var onAppend:()->Unit={}
    var onViewport:(Viewport)->Unit={}
    var onSelectionBounds:(Bounds?)->Unit={}
    private fun strip(scale:Float=transform.scale)=PageStrip(h*scale,margin,pages.lastIndex)
    private fun rememberPosition(){
        if(width>0&&height>0&&document.isNotEmpty()){
            onViewport(Viewport(page.id,transform.scale/fitScale(),transform.x(width/2f),transform.y(0f)))
        }
    }
    private fun activate(target:Int){
        if(target==active)return
        val top=strip().topAt(active,transform.top,target)
        active=target
        transform=transform.copy(top=top)
        ids=emptySet();selectedBox=null;handles=null
        setPage(pages[target])
        onPage(target)
    }
    private fun setPage(next:Page){
        if(page===next)return
        page=next
        traces.keys.retainAll(page.lines.mapTo(hashSetOf()){it.id})
        sources.keys.retainAll(traces.keys)
        dirty=true
        frame=Picture().apply{
            val c=beginRecording(w.toInt(),h.toInt())
            drawPaper(c,w,h,page.paper)
            page.lines.forEach{line->
                if(sources[line.id]!==line){
                    traces[line.id]=line.render()
                    sources[line.id]=line
                }
                traces.getValue(line.id).draw(c)
            }
            endRecording()
        }
        invalidate()
    }
    private fun drawAdjacent(canvas:Canvas){
        val strip=strip()
        for(i in strip.visible(active,transform.top,height)){
            if(i==active)continue
            val other=pages[i]
            val cached=neighbours.get(other.id)
            val picture=if(cached?.first===other)cached.second else Picture().apply{
                val c=beginRecording(w.toInt(),h.toInt())
                drawPaper(c,w,h,other.paper)
                other.lines.forEach{it.render().draw(c)}
                endRecording()
                neighbours.put(other.id,other to this)
            }
            canvas.save()
            canvas.translate(transform.left,strip.topAt(active,transform.top,i))
            canvas.scale(transform.scale,transform.scale)
            canvas.drawRect(0f,0f,w,h,shadow)
            canvas.clipRect(0f,0f,w,h)
            canvas.drawPicture(picture)
            canvas.restore()
        }
    }
    private var prefs=Prefs()
    private var transform=Transform(1f,0f,0f)
    private var fitKey=-1
    private val margin=resources.displayMetrics.density*14f
    private var pointer=-1
    private var stylus=false
    private var brush=prefs
    private var opacity=255
    private var trace:Trace?=null
    private val samples=ArrayList<Sample>()
    private val removed=hashSetOf<String>()
    private val traces=linkedMapOf<String,Rendered>()
    private val sources=mutableMapOf<String,Element>()
    private var frame=Picture()
    private val layer=if(android.os.Build.VERSION.SDK_INT>=29)PageLayer() else null
    private var dirty=true
    private val shadow=Paint().apply{color=Color.WHITE;setShadowLayer(14f,0f,5f,0x30000000)}
    private val ring=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.GRAY;style=Paint.Style.STROKE}
    private var px=0f
    private var py=0f
    private var span=0f
    private var fingers=0
    private var ids=emptySet<String>()
    private var selectedBox:Bounds?=null
    private var handles:Handles?=null
    private var drag:Drag?=null
    private var motion:Motion?=null
    private val unit get()=resources.displayMetrics.density/transform.scale
    private val polygon=Path()
    private var lastVertex:Sample?=null
    private val vertices=ArrayList<Sample>()
    private val selectionPaint=Paint(Paint.ANTI_ALIAS_FLAG).apply{
        color=0xff405e7a.toInt()
        style=Paint.Style.STROKE
    }
    var choose:(Set<String>)->Unit={}
    var move:(Set<String>,Motion)->Unit={_,_->}
    private fun refreshHandles(){
        handles=selectedBox?.let{Handles(it,unit)}
        onSelectionBounds(selectedBox?.let{
            val t=transform
            Bounds(t.left+it.left*t.scale,t.top+it.top*t.scale,t.left+it.right*t.scale,t.top+it.bottom*t.scale)
        })
    }
    var commit:(Element?,Set<String>,Line?)->Unit={_,_,_->}
    private var candidate:Figure?=null
    private var preview:Rendered?=null
    private val hold=Hold()
    var detected:(Kind?)->Unit={}
    private var pending:Job?=null
    private var generation=0L
    private fun previewFigure(figure:Figure?){
        candidate=figure?.copy(color=brush.current,width=brush.width,alpha=opacity,
            fill=if(brush.mode==Mode.Shapes&&figure.kind.closed)brush.shapeFill else null)
        preview=candidate?.render()
        if(brush.mode==Mode.Ink)detected(candidate?.kind)
        invalidate()
    }
    private fun watch(q:Sample){
        if(!brush.smart||brush.tool==Tool.Marker)return
        if(!hold.restart(q,samples.size+1,unit))return
        if(preview!=null)previewFigure(null)
        generation++
        pending?.cancel()
        removeCallbacks(recognize)
        if(samples.isNotEmpty())postDelayed(recognize,brush.delayMs.coerceIn(450,650))
    }
    private val recognize:Runnable=Runnable{
        val token=generation
        val raw=samples.take(hold.count)
        pending=CoroutineScope(Dispatchers.Main.immediate).launch{
            val match=withContext(Dispatchers.Default){Recognizer.recognize(raw.forRecognition())}
            if(token==generation && pointer>=0 && match!=null)previewFigure(match.figure)
        }
    }
    override fun onWindowFocusChanged(hasWindowFocus:Boolean){
        super.onWindowFocusChanged(hasWindowFocus)
        if(!hasWindowFocus){
            if(navigating)rememberPosition()
            navigating=false;pull.clear();onPull(0)
            cancelStroke()
        }
    }
    override fun onDetachedFromWindow(){
        cancelStroke()
        super.onDetachedFromWindow()
    }
    init {contentDescription=context.getString(R.string.ink); isClickable=true}
    fun bind(book:Book,next:Page,p:Prefs,fit:Int,selection:Set<String>){
        val refresh=selection!=ids||page!==next
        if(pointer>=0 && (p.mode!=prefs.mode||p.tool!=prefs.tool||p.smart!=prefs.smart))cancelStroke()
        prefs=p
        val initial=document!=book.id
        val jump=page.id!=next.id
        if(jump)cancelStroke()
        document=book.id
        w=book.width;h=book.height
        pages=book.pages
        active=pages.indexOfFirst{it.id==next.id}.coerceAtLeast(0)
        setPage(next)
        if(initial)restore=book.viewport?.takeIf{it.page==next.id}
        if(jump&&!initial){position(transform.scale,transform.left,margin);rememberPosition()}
        if(refresh){
            ids=selection
            selectedBox=next.lines.selectedBounds(ids)
            refreshHandles()
            invalidate()
        }
        if(fitKey!=fit){fitKey=fit;if(width>0){if(initial)restorePosition() else {fitWidth();rememberPosition()}}}
    }
    private var restore:Viewport?=null
    private fun restorePosition(){
        val pos=restore
        restore=null
        if(pos==null)fitWidth() else{
            val s=fitScale()*pos.zoom.coerceIn(.1f,6f)
            position(s,width/2f-pos.x*s,-pos.y*s)
        }
    }
    override fun onSizeChanged(width:Int,height:Int,oldw:Int,oldh:Int){
        if(oldw>0){
            cancelStroke()
            restore=Viewport(page.id,transform.scale/max(.05f,(oldw-2*margin)/w),transform.x(oldw/2f),transform.y(0f))
        }
        restorePosition()
    }
    var zoomChanged:(Int)->Unit={}
    fun fitPage(){
        val s=minOf(fitScale(),(height-2*margin)/h).coerceAtLeast(.05f)
        position(s,(width-w*s)/2,(height-h*s)/2)
        rememberPosition()
    }
    fun zoomBy(factor:Float){
        if(factor==0f){fitWidth();rememberPosition();return}
        val s=(transform.scale*factor).coerceIn(fitScale()*.35f,fitScale()*6)
        position(s,width/2f-transform.x(width/2f)*s,height/2f-transform.y(height/2f)*s)
        rememberPosition()
    }
    private fun fitScale()=max(.05f,(width-2*margin)/w)
    private fun fitWidth(){
        val scale=fitScale()
        position(scale,margin,max(margin,(height-h*scale)/2))
    }
    private fun position(s:Float,x:Float,y:Float){
        fun clamp(v:Float,extent:Float,limit:Int)=if(extent+2*margin<=limit)(limit-extent)/2 else v.coerceIn(limit-extent-margin,margin)
        // Keep both paper edges reachable behind the floating Dock and zoom bar.
        val clearance=margin*8
        val total=h*s
        val middle=(height-total)/2
        val strip=strip(s)
        val bottom=min(middle,height-total-clearance)-(strip.last-active)*strip.stride
        val top=max(middle,clearance)+active*strip.stride
        transform=Transform(s,clamp(x,w*s,width),y.coerceIn(bottom,top))
        if(navigating)activate(strip.pageAt(active,transform.top,height/2f))
        refreshHandles()
        zoomChanged((100*s/fitScale()).roundToInt())
        invalidate()
    }
    override fun onDraw(canvas:Canvas){
        super.onDraw(canvas)
        drawAdjacent(canvas)
        canvas.save()
        canvas.translate(transform.left,transform.top)
        canvas.scale(transform.scale,transform.scale)
        canvas.drawRect(0f,0f,w,h,shadow)
        canvas.clipRect(0f,0f,w,h)
        if(removed.isEmpty()&&motion==null&&fragments==null){
            if(android.os.Build.VERSION.SDK_INT>=29 && canvas.isHardwareAccelerated){
                checkNotNull(layer).draw(canvas,frame,dirty)
                dirty=false
            }else canvas.drawPicture(frame)
        }
        else {
            drawPaper(canvas,w,h,page.paper)
            for(item in fragments?:page.lines){
                if(item.id in removed)continue
                canvas.save()
                if(item.id in ids)motion?.let{canvas.applyMotion(it)}
                if(sources[item.id]===item)traces[item.id]?.draw(canvas) else item.render().draw(canvas)
                canvas.restore()
            }
        }
        preview?.draw(canvas)?:trace?.draw(canvas)
        if(prefs.mode==Mode.Lasso){
            canvas.save()
            motion?.let{canvas.applyMotion(it)}
            handles?.draw(canvas)
            canvas.restore()
            if(pointer>=0&&drag==null)canvas.drawPath(polygon,selectionPaint)
        }
        if(brush.mode==Mode.Ink&&brush.tool==Tool.Eraser)samples.lastOrNull()?.let{canvas.drawCircle(it.x,it.y,brush.width/2,ring)}
        canvas.restore()
    }
    private fun cancelStroke(){
        generation++
        pending?.cancel()
        removeCallbacks(recognize)
        if(candidate!=null)detected(null)
        hold.clear();candidate=null;preview=null
        drag=null;motion=null;polygon.rewind();lastVertex=null;vertices.clear()
        pointer=-1;trace=null;samples.clear();removed.clear();fragments=null;invalidate()
    }
    private fun add(e:MotionEvent,i:Int,j:Int){
        fun axis(axis:Int)=if(j<0)e.getAxisValue(axis,i) else e.getHistoricalAxisValue(axis,i,j)
        val p=axis(MotionEvent.AXIS_PRESSURE)
        val q=Sample(transform.x(axis(MotionEvent.AXIS_X)),transform.y(axis(MotionEvent.AXIS_Y)),
            if(stylus&&brush.pressure&&p>0)p else .55f,
            if(j<0)e.eventTime else e.getHistoricalEventTime(j),axis(MotionEvent.AXIS_TILT))
        if(brush.mode==Mode.Shapes){
            if(samples.isNotEmpty())previewFigure(manual(brush.shape,samples.first(),q))
        }else if(brush.mode==Mode.Lasso){
            if(samples.isEmpty()){
                drag=handles?.begin(q)
                selectionPaint.strokeWidth=unit*1.6f
                selectionPaint.pathEffect=DashPathEffect(floatArrayOf(unit*5,unit*4),0f)
                polygon.moveTo(q.x,q.y)
                vertices+=q;lastVertex=q
            }else if(drag!=null)motion=drag!!.motion(q)
            else if(q.distance(lastVertex!!)>unit*1.5f){
                polygon.lineTo(q.x,q.y)
                vertices+=q;lastVertex=q
            }
        }else if(brush.tool==Tool.Eraser){
            val prev=samples.lastOrNull()?:q
            if(brush.partial){
                fragments=(fragments?:page.lines).flatMap{item->
                    when{
                        item is Line->item.cut(prev,q,brush.width/2)
                        item.hit(prev,q,brush.width/2)->emptyList()
                        else->listOf(item)
                    }
                }
            }else for(line in page.lines)if(line.id !in removed&&line.hit(prev,q,brush.width/2))removed.add(line.id)
        }else {trace?.append(q);if(e.actionMasked==MotionEvent.ACTION_MOVE)watch(q)}
        samples.add(q)
    }
    private fun gesture(e:MotionEvent){
        val n=e.pointerCount
        if(n>1&&abs(hypot(e.x-e.getX(1),e.y-e.getY(1))-span)>resources.displayMetrics.density*3&&span>0)pinching=true
        if(e.actionMasked==MotionEvent.ACTION_UP){
            val append=navigating&&pull.release()
            navigating=false;pinching=false;fingers=0;onPull(0)
            rememberPosition()
            if(append)onAppend()
            return
        }
        val x=(e.x+e.getX(min(1,n-1)))/2
        val y=(e.y+e.getY(min(1,n-1)))/2
        val d=if(n>1)hypot(e.x-e.getX(1),e.y-e.getY(1)) else 0f
        if(n==fingers&&e.actionMasked==MotionEvent.ACTION_MOVE){
            val s=if(span>1f)(transform.scale*d/span).coerceIn(fitScale()*.35f,fitScale()*6) else transform.scale
            navigating=true
            val atEnd=active==pages.lastIndex&&transform.top+h*s<=height-margin*8+1
            pull.step(py-y,atEnd&&prefs.pull&&!pinching)
            onPull(if(pull.ready)2 else if(pull.showing)1 else 0)
            position(s,x-transform.x(px)*s,y-transform.y(py)*s)
        }
        fingers=n;px=x;py=y;span=d
    }
    override fun performClick():Boolean=super.performClick()
    override fun onTouchEvent(e:MotionEvent):Boolean{
        val action=e.actionMasked
        val i=e.actionIndex
        if(action==MotionEvent.ACTION_DOWN)blocked=false
        if(blocked)return true
        val type=e.getToolType(i)
        val pen=type==MotionEvent.TOOL_TYPE_STYLUS||type==MotionEvent.TOOL_TYPE_ERASER
        if(action==MotionEvent.ACTION_CANCEL){cancelStroke();fingers=0;pull.clear();onPull(0);navigating=false;return true}
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
            if(pointer>=0&&stylus)return true
            cancelStroke()
            fingers=0
            if(action==MotionEvent.ACTION_DOWN||pen){pinching=false;navigating=false;pull.clear();onPull(0)}
            if(pen||prefs.finger&&e.pointerCount==1){
                val target=strip().pageAt(active,transform.top,e.getY(i))
                if(target!=active){activate(target);rememberPosition()}
            }
            if(page.cold&&(pen||prefs.finger&&e.pointerCount==1)){blocked=true;return true}
            if(!page.cold&&(pen||(prefs.finger&&e.pointerCount==1)) && (prefs.mode==Mode.Lasso ||
                (transform.x(e.getX(i)) in 0f..w && transform.y(e.getY(i)) in 0f..h))){
                pointer=e.getPointerId(i);stylus=pen
                brush=if(type==MotionEvent.TOOL_TYPE_ERASER)prefs.copy(tool=Tool.Eraser,mode=Mode.Ink) else prefs
                opacity=brush.opacity[brush.tool.ordinal]
                if(brush.mode==Mode.Ink&&brush.tool!=Tool.Eraser)trace=Trace(brush.tool,brush.current,brush.width,opacity,brush.smoothing)
                requestUnbufferedDispatch(e)
                add(e,i,-1)
            }else gesture(e)
        }else if(pointer<0)gesture(e)
        else if(action==MotionEvent.ACTION_MOVE){
            val index=e.findPointerIndex(pointer)
            if(index<0)cancelStroke() else for(j in 0..e.historySize)add(e,index,if(j==e.historySize)-1 else j)
        }else if((action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP)&&e.getPointerId(i)==pointer){
            if(android.os.Build.VERSION.SDK_INT<33||e.flags and MotionEvent.FLAG_CANCELED==0){
                add(e,i,-1)
                if(brush.mode==Mode.Lasso){
                    val start=samples.first()
                    val end=samples.last()
                    if(drag!=null){
                        if(start.distance(end)>unit)motion?.let{move(ids,it)}
                    }else{
                        polygon.close()
                        choose(if(samples.all{start.distance(it)<5*unit})pick(page.lines,start,7*unit)
                            else lasso(page.lines,vertices))
                    }
                    cancelStroke(); fingers=0
                    return true
                }
                if(brush.mode==Mode.Shapes){
                    candidate?.takeIf{it.w>3f && (!it.kind.closed||it.h>3f)}?.let{commit(it,emptySet(),null)}
                    cancelStroke(); fingers=0
                    return true
                }
                val line=trace?.let{Line(brush.tool,brush.current,brush.width,opacity,samples.toList(),smoothing=brush.smoothing)}
                if(line!=null&&candidate==null){
                    trace!!.finish()
                    traces[line.id]=Rendered(trace!!::draw)
                    sources[line.id]=line
                }
                if(samples.size<=2)performClick()
                if(fragments!=null)erase(fragments!!)
                else if(line!=null||removed.isNotEmpty())commit(candidate?:line,removed.toSet(),if(candidate!=null)line else null)
            }
            cancelStroke();fingers=0
        }
        invalidate()
        return true
    }
}
