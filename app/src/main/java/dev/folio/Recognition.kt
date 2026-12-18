package dev.folio

import kotlin.math.*

data class Candidate(val figure:Figure,val confidence:Float)

fun manual(kind:Kind,a:Sample,b:Sample):Figure{
    val dx=b.x-a.x
    val dy=b.y-a.y
    val center=Sample(a.x+dx/2,a.y+dy/2)
    if(!kind.closed)return Figure(kind,center,a.distance(b),0f,a.angleTo(b))
    if(kind==Kind.Square||kind==Kind.Circle){
        val size=max(abs(dx),abs(dy))
        return Figure(kind,Sample(a.x+if(dx<0)-size/2 else size/2,a.y+if(dy<0)-size/2 else size/2),size,size)
    }
    return Figure(kind,center,abs(dx),abs(dy))
}

private fun distance(p:Sample,a:Sample,b:Sample):Float{
    val x=b.x-a.x
    val y=b.y-a.y
    val t=(((p.x-a.x)*x+(p.y-a.y)*y)/max(.000001f,x*x+y*y)).coerceIn(0f,1f)
    return hypot(p.x-a.x-x*t,p.y-a.y-y*t)
}

private fun simplify(points:List<Sample>,epsilon:Float):List<Sample>{
    val start=points.first()
    val end=points.last()
    val i=points.indices.maxBy{distance(points[it],start,end)}
    if(i==0||i==points.lastIndex||distance(points[i],start,end)<=epsilon)return listOf(start,end)
    return simplify(points.subList(0,i+1),epsilon).dropLast(1)+simplify(points.subList(i,points.size),epsilon)
}

// Uniform arc length spacing prevents a slow corner or a stationary pen from biasing the fit.
private fun resample(p:List<Sample>,length:Float):List<Sample>{
    var index=1
    var traversed=0f
    return List(97){i->
        val target=length*i/96
        while(index<p.lastIndex){
            val segment=p[index-1].distance(p[index])
            if(traversed+segment>=target)break
            traversed+=segment
            index++
        }
        val a=p[index-1]
        val b=p[index]
        val t=((target-traversed)/max(.00001f,a.distance(b))).coerceIn(0f,1f)
        Sample(a.x+t*(b.x-a.x),a.y+t*(b.y-a.y))
    }
}
private fun length(p:List<Sample>):Float{
    var total=0f
    for(i in 1 until p.size)total+=p[i-1].distance(p[i])
    return total
}

object Recognizer {
    const val HOLD_MS=520L
    fun recognize(raw:List<Sample>):Candidate?{
        if(raw.size<2)return null
        val length=length(raw)
        if(length<28f)return null
        val p=resample(raw,length)
        val a=p.first()
        val b=p.last()
        val gap=a.distance(b)
        if(gap/length>.96f){
            val error=p.maxOf{distance(it,a,b)}/length
            return if(error<.045f)Candidate(manual(Kind.Segment,a,b),1f-error*5) else null
        }
        if(raw.size<4)return null
        val bounds=p.bounds()
        val diagonal=hypot(bounds.width,bounds.height)
        if(diagonal<22f||gap>diagonal*.19f||length/diagonal !in 1.8f..3.55f)return null
        val loop=p.dropLast(1)
        val first=loop.indices.maxBy{loop[it].distance(bounds.center)}
        val rotated=loop.drop(first)+loop.take(first)+loop[first]
        val corners=simplify(rotated,diagonal*.042f).dropLast(1)
        val figure=when(corners.size){
            3->triangle(corners)
            4->rectangle(corners)
            in 5..14->ellipse(loop)
            else->null
        }?:return null
        if(figure.w<diagonal*.12f||figure.h<diagonal*.12f)return null
        val path=figure.outline()
        val ratio=length/length(path)
        if(ratio !in .87f..1.15f)return null
        var sum=0f
        var worst=0f
        for(q in p){
            var d=Float.MAX_VALUE
            for(i in 1 until path.size)d=min(d,distance(q,path[i-1],path[i]))
            worst=max(worst,d/diagonal)
            sum+=d/diagonal
        }
        val mean=sum/p.size
        val confidence=1f-mean*6-worst*1.1f-gap/diagonal*.32f
        if(worst>.085f||mean>.032f||confidence<.72f)return null
        return Candidate(figure,confidence)
    }
    private fun triangle(v:List<Sample>):Figure{
        val i=v.indices.maxBy{v[it].distance(v[(it+1)%3])}
        var a=v[i]
        var b=v[(i+1)%3]
        val tip=v[(i+2)%3]
        if(cross(a,b,tip)>0){val swap=a;a=b;b=swap}
        val angle=a.angleTo(b)
        val w=a.distance(b)
        val top=tip.rotate(a,-angle)
        val h=a.y-top.y
        return Figure(Kind.Triangle,Sample(a.x+w/2,a.y-h/2).rotate(a,angle),w,h,angle,apex=(top.x-a.x)/w)
    }
    private fun rectangle(v:List<Sample>):Figure?{
        for(i in v.indices){
            val a=v[i]
            val b=v[(i+1)%4]
            val c=v[(i+2)%4]
            if(abs(cos(a.angleTo(b)-b.angleTo(c)))>.29f)return null
        }
        val center=Sample(v.sumOf{it.x.toDouble()}.toFloat()/4,v.sumOf{it.y.toDouble()}.toFloat()/4)
        val angle=atan2(v[1].y-v[0].y+v[2].y-v[3].y,v[1].x-v[0].x+v[2].x-v[3].x)
        val u=v.map{it.rotate(center,-angle)}
        val w=u.sumOf{abs(it.x-center.x).toDouble()}.toFloat()/2
        val h=u.sumOf{abs(it.y-center.y).toDouble()}.toFloat()/2
        return regular(center,w,h,angle,false)
    }
    private fun ellipse(loop:List<Sample>):Figure?{
        val mean=Sample(loop.sumOf{it.x.toDouble()}.toFloat()/loop.size,loop.sumOf{it.y.toDouble()}.toFloat()/loop.size)
        var xx=0f;var yy=0f;var xy=0f
        loop.forEach{
            val x=it.x-mean.x
            val y=it.y-mean.y
            xx+=x*x;yy+=y*y;xy+=x*y
        }
        val angle=atan2(2*xy,xx-yy)/2
        val aligned=loop.map{it.rotate(mean,-angle)}
        val box=aligned.bounds()
        val center=box.center
        if(box.height<1f)return null
        val residual=aligned.map{abs(hypot(2*(it.x-center.x)/box.width,2*(it.y-center.y)/box.height)-1)}
        if(residual.average()>.068||residual.max()>.195f)return null
        return regular(center.rotate(mean,angle),box.width,box.height,angle,true)
    }
    private fun regular(center:Sample,w:Float,h:Float,angle:Float,oval:Boolean):Figure{
        val same=min(w,h)/max(w,h)>.91f
        val kind=if(oval){if(same)Kind.Circle else Kind.Ellipse}else{if(same)Kind.Square else Kind.Rectangle}
        return Figure(kind,center,if(same)(w+h)/2 else w,if(same)(w+h)/2 else h,angle)
    }
}
