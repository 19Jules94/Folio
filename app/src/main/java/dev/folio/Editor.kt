package dev.folio

import kotlinx.coroutines.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalDensity

val shapeIcons=listOf(Glyph.Segment,Glyph.Rectangle,Glyph.Square,Glyph.Circle,Glyph.Ellipse,Glyph.Triangle,Glyph.Arrow,Glyph.Diamond,Glyph.Rounded,Glyph.Hexagon)
val tools=listOf(Glyph.Ball,Glyph.Pen,Glyph.Pencil,Glyph.Marker,Glyph.Erase)
val toolNames=listOf(R.string.ball,R.string.pen,R.string.pencil,R.string.marker,R.string.eraser)

@Composable fun ColorPicker(p:Prefs,save:(Prefs)->Unit){
    val options=(palette+p.recent).distinct()
    Swatches(options.map{Color(it)},options.indexOf(p.current)){save(p.paint(options[it]))}
    var expanded by rememberSaveable{mutableStateOf(false)}
    if(!expanded){
        MenuItem(Glyph.Plus,R.string.custom){expanded=true}
        return
    }
    var hex by rememberSaveable(p.current){mutableStateOf(Integer.toHexString(p.current).takeLast(6))}
    Field(hex,s(R.string.custom)+" · #RRGGBB"){hex=it.removePrefix("#").take(6)}
    Pill(s(R.string.custom),true,hex.matches(Regex("[a-fA-F0-9]{6}"))){save(p.paint(hex.toInt(16) or 0xff000000.toInt()))}
}
@Composable fun WeightPicker(p:Prefs,save:(Prefs)->Unit){
    val max=if(p.tool==Tool.Marker||p.tool==Tool.Eraser)60f else 12f
    Box(Modifier.fillMaxWidth().height(68.dp).background(Color.White,round),Alignment.Center){
        Box(Modifier.fillMaxWidth(.7f).height(p.width.dp).background(if(p.tool==Tool.Eraser)Color.LightGray else Color(p.current),CircleShape))
    }
    FolioSlider(p.width,{save(p.resize(it))},valueRange=.6f..max)
}
@Composable fun Editor(b:Book,p:Prefs,vm:Desk,back:()->Unit){
    var index by rememberSaveable(b.id){mutableIntStateOf(b.pages.indexOfFirst{it.id==b.lastPage}.coerceAtLeast(0))}
    val at=index.coerceIn(b.pages.indices)
    val page=b.pages[at]
    val histories=remember(b.id){android.util.LruCache<String,History>(8)}
    fun historyFor(key:String)=histories.get(key)?:History().also{histories.put(key,it)}
    val history=historyFor(page.id)
    var pull by remember{mutableIntStateOf(0)}
    var bounds by remember{mutableStateOf<Bounds?>(null)}
    var success by remember{mutableStateOf(false)}
    var processing by remember{mutableStateOf(false)}
    val gate=remember{RecognitionGate()}
    var retry by remember{mutableIntStateOf(0)}
    val readError by vm.store.readError.collectAsState()
    fun latest()=vm.store.state.value!!.books.first{it.id==b.id}
    fun reorder(step:Int){
        val source=latest()
        val target=(at+step).coerceIn(source.pages.indices)
        vm.put(source.copy(pages=source.pages.toMutableList().apply{add(target,removeAt(at))}))
        index=target
    }
    var panel by rememberSaveable{mutableStateOf(false)}
    var focus by rememberSaveable{mutableStateOf(false)}
    var dialog by remember{mutableIntStateOf(0)}
    var ids by remember(page.id){mutableStateOf(emptySet<String>())}
    var fit by remember{mutableIntStateOf(0)}
    fun close(){dialog=0}
    fun change(edit:(Page)->Page){
        val latest=vm.store.state.value!!.books.first{it.id==b.id}
        vm.put(latest.copy(pages=latest.pages.map{if(it.id==page.id)edit(it) else it}))
    }
    fun revise(action:(List<Element>)->List<Element>){
        change{it.copy(lines=history.record(it.lines,action(it.lines)))}
    }
    fun insert(next:Page){
        val source=latest()
        val dest=(index+1).coerceAtMost(source.pages.size)
        vm.put(source.copy(pages=source.pages.toMutableList().apply{add(dest,next)},lastPage=next.id,viewport=null))
        index=dest
        close()
    }
    val failed by vm.store.failed.collectAsState()
    val zoom=remember{ZoomControl()}
    var percent by remember{mutableIntStateOf(100)}
    var detected by remember(page.id){mutableStateOf<Kind?>(null)}
    var miss by remember(page.id){mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    LaunchedEffect(miss){if(miss){delay(1400);miss=false}}
    val inspecting=androidx.compose.ui.platform.LocalInspectionMode.current
    LaunchedEffect(page.id,retry){
        if(!inspecting){
            vm.visit(b.id,page.id)
            vm.store.window(b.id,at)
        }
    }
    LaunchedEffect(b.id,at){
        vm.store.saving.collect{saving->if(!saving&&!inspecting)vm.store.trim(b.id,at)}
    }
    LaunchedEffect(success){if(success){delay(950);success=false}}
    val state=islandState(failed,detected,miss,success,processing)
    val selected=remember(page,ids){page.lines.filter{it.id in ids}}
    fun changeTool(next:Prefs){
        ids=emptySet()
        close()
        vm.preferences(next)
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.surfaceContainer)){
        val narrow=maxWidth<700.dp
        val wide=maxWidth>=1040.dp
        val titleInset=if(wide&&state!=IslandState.Hidden)(maxWidth*.5f-72.dp) else 0.dp
        val islandBelow=(!wide) && state!=IslandState.Hidden
        Column(Modifier.fillMaxSize()){
            if(!focus)Row(Modifier.fillMaxWidth().background(colors.surface.copy(.76f))
                .padding(horizontal=12.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically){
                Action(Glyph.Back,R.string.back,click=back)
                if(wide){Brand(true);Spacer(Modifier.width(14.dp));Rule()}
                Text(b.name,Modifier.weight(1f).padding(horizontal=8.dp).padding(end=titleInset),style=heading.copy(fontSize=17.sp),maxLines=1,overflow=TextOverflow.Ellipsis)
                if(!narrow)Text("${at+1} / ${b.pages.size}",Modifier.border(1.dp,colors.outline,CircleShape).padding(14.dp,6.dp),style=toolbarLabel)
                else Text("${at+1} / ${b.pages.size}",style=meta)
                Action(Glyph.Panel,R.string.pages,panel){panel=!panel}
                if(!narrow)Rule()
                Action(Glyph.Undo,R.string.undo,enabled=history.canUndo){ids=emptySet();change{it.copy(lines=history.undo(it.lines))}}
                Action(Glyph.Redo,R.string.redo,enabled=history.canRedo){ids=emptySet();change{it.copy(lines=history.redo(it.lines))}}
                Box{
                    Action(Glyph.More,R.string.more){dialog=R.string.more}
                    if(dialog==R.string.more)Popover(::close){
            Navigation(s(R.string.add),Glyph.Plus){insert(Page(page.paper))}
            if(!page.cold)Navigation(s(R.string.copy)+" · "+s(R.string.page),Glyph.Copy){insert(page.duplicate())}
            if(at>0)Navigation(s(R.string.earlier),Glyph.Front){reorder(-1);close()}
            if(at<b.pages.lastIndex)Navigation(s(R.string.later),Glyph.ListRows){reorder(1);close()}
            if(!page.cold)Navigation(s(R.string.paper),Glyph.ListRows){dialog=R.string.paper}
            Navigation(s(R.string.fit),Glyph.Width){fit++;close()}
            Navigation(s(R.string.focus),Glyph.Focus,focus){focus=!focus;panel=false;close()}
            Navigation(s(R.string.finger),Glyph.Pencil,p.finger){vm.preferences(p.copy(finger=!p.finger));close()}
            if(b.pages.size>1)Navigation(s(R.string.remove)+" · "+s(R.string.page),Glyph.Erase){dialog=R.string.remove}
        }
                }
            }
        if(panel&&narrow){
            androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth().background(colors.surfaceVariant),
                verticalAlignment=Alignment.CenterVertically){
                item{Action(Glyph.Plus,R.string.add){insert(Page(page.paper))}}
                itemsIndexed(b.pages,key={_,v->v.id}){i,v->
                    Row(Modifier.padding(4.dp).clip(round).selectableRow(i==at){if(i==at)zoom.view?.zoomBy(0f) else index=i}
                        .border(1.dp,if(i==at)colors.primary else Color.Transparent,round).padding(6.dp),
                        verticalAlignment=Alignment.CenterVertically){
                        Thumbnail(vm,b,v,Modifier.width(44.dp))
                        Text((i+1).toString(),Modifier.padding(8.dp),style=meta)
                        if(i==at)Action(Glyph.More,R.string.actions){dialog=R.string.more}
                    }
                }
            }
        }
        Row(Modifier.weight(1f)){
            if(panel&&!narrow)Column(Modifier.width(108.dp).fillMaxHeight().background(colors.surfaceVariant),horizontalAlignment=Alignment.CenterHorizontally){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(s(R.string.pages),style=meta)
                    Action(Glyph.Plus,R.string.add){insert(Page(page.paper))}
                }
                val scroll=androidx.compose.foundation.lazy.rememberLazyListState()
                LaunchedEffect(at){scroll.scrollToItem(at)}
                LazyColumn(state=scroll){
                    itemsIndexed(b.pages,key={_,v->v.id}){i,v->
                        Column(Modifier.padding(4.dp).clip(round).selectableRow(i==at){if(i==at)zoom.view?.zoomBy(0f) else index=i}
                            .border(if(i==at)2.dp else 0.dp,if(i==at)colors.primary else Color.Transparent,round).padding(8.dp),
                            horizontalAlignment=Alignment.CenterHorizontally){
                            Thumbnail(vm,b,v,Modifier.width(72.dp))
                            Row(verticalAlignment=Alignment.CenterVertically){
                                Text((i+1).toString(),Modifier.padding(8.dp),style=meta)
                                if(i==at)Action(Glyph.More,R.string.actions){dialog=R.string.more}
                            }
                        }
                    }
                }
            }
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                BoxWithConstraints(Modifier.fillMaxSize()){
                    val room=maxWidth>=1140.dp
                val inkLabel=s(R.string.ink)
                AndroidView(::InkView,Modifier.fillMaxSize().clipToBounds().semantics{contentDescription=inkLabel}){view->
                    zoom.view=view
                    view.zoomChanged={percent=it}
                    view.onPage={index=it;ids=emptySet();bounds=null}
                    view.onViewport={vm.visit(b.id,it.page,it)}
                    view.onPull={pull=it}
                    view.onAppend={insert(Page(latest().pages.last().paper))}
                    view.onSelectionBounds={bounds=it}
                    view.detected={detected=if(it!=null&&gate.allow(android.os.SystemClock.uptimeMillis()))it else null}
                    view.bind(b,page,p,fit,ids)
                    view.choose={ids=it}
                    view.move={selected,motion->revise{it.transform(selected,motion)}}
                    view.erase={remaining->
                        val source=latest()
                        val target=source.pages[index]
                        val edited=historyFor(target.id).record(target.lines,remaining)
                        if(edited!==target.lines)vm.put(source.copy(pages=source.pages.map{if(it.id==target.id)target.copy(lines=edited) else it}))
                    }
                    view.commit={line,removed,raw->
                        val source=latest()
                        val target=source.pages[index]
                        val edits=historyFor(target.id)
                        val updated=if(raw!=null&&line is Figure)edits.convert(target.lines,raw,line)
                            else edits.edit(target.lines,line,removed)
                        vm.put(source.copy(pages=source.pages.map{if(it.id==target.id)target.copy(lines=updated) else it}))
                        if(line is Figure && raw==null){
                            ids=setOf(line.id)
                            vm.preferences(p.copy(mode=Mode.Lasso))
                        }
                    }
                }

                    if(focus){
                        Box(Modifier.align(Alignment.TopEnd).padding(8.dp).glass()){
                            Action(Glyph.Focus,R.string.exit_focus){focus=false}
                        }
                    }else{
                        val placement=if(p.dockTop)Alignment.TopCenter else Alignment.BottomCenter
                        Box(Modifier.align(placement).padding(horizontal=10.dp,vertical=18.dp)){
                            Toolbar(p,::changeTool)
                        }
                        if(ids.isEmpty()){
                            val bottom=if(room||p.dockTop)22.dp else 96.dp
                            ZoomBar(zoom,percent,Modifier.align(Alignment.BottomEnd).padding(end=16.dp,bottom=bottom))
                        }
                    }
                }
            }
        }
        }
        if(!focus||failed)Island(state,detected,vm.store,
            Modifier.align(Alignment.TopCenter).padding(top=if(islandBelow)58.dp else 3.dp).padding(horizontal=10.dp))
        if(pull>0)Text(s(if(pull==2)R.string.release_page else R.string.pull),Modifier.align(Alignment.BottomCenter).padding(bottom=106.dp).glass().padding(14.dp),style=label)
        if(page.cold&&!readError)CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp),strokeWidth=2.dp)
        if(readError)Row(Modifier.align(Alignment.Center).glass().padding(12.dp),verticalAlignment=Alignment.CenterVertically){
            Text(s(R.string.loaderror),Modifier.widthIn(max=260.dp))
            Action(Glyph.Redo,R.string.retry){retry++}
        }
        if(!focus&&selected.isNotEmpty()){
            val box=bounds
            val density=LocalDensity.current
            val inset=if(panel&&!narrow)108.dp else 0.dp
            val panelTop=if(panel&&narrow)158.dp else 56.dp
            val menuWidth=minOf(maxWidth-20.dp,if(selected.any{it is Figure&&it.kind.closed}||selected.singleOrNull() is Line)348.dp else 300.dp)
            val x=with(density){(box?.center?.x?:0f).toDp()}+inset-menuWidth/2
            val y=with(density){(box?.bottom?:0f).toDp()}+panelTop+18.dp
            val above=with(density){(box?.top?:0f).toDp()}+panelTop-102.dp
            val bottomLimit=maxOf(58.dp,maxHeight-154.dp)
            Box(Modifier.offset(x.coerceIn(8.dp,maxOf(8.dp,maxWidth-menuWidth-8.dp)),
                (if(y<bottomLimit)y else above).coerceIn(58.dp,bottomLimit)).width(menuWidth).glass(cardShape)){
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal=6.dp,vertical=2.dp)){
                    val original=selected.singleOrNull() as? Line
                    if(original!=null)Action(Glyph.Scan,R.string.convert){
                        scope.launch{
                            processing=true
                            val converted=withContext(Dispatchers.Default){original.asFigure()}
                            processing=false
                            val latest=vm.store.state.value?.books?.find{it.id==b.id}
                            if(latest?.pages?.getOrNull(index)===page && original.id in ids){
                                if(converted==null)miss=true
                                else {success=true;revise{items->items.map{if(it.id==original.id)converted else it}}}
                            }
                        }
                    }
                    Action(Glyph.Pen,R.string.stroke){dialog=R.string.stroke}
                    Action(Glyph.Settings,R.string.style){dialog=R.string.style}
                    if(page.lines.any{it.id in ids&&it is Figure&&it.kind.closed})
                        Action(Glyph.Bucket,R.string.fill){dialog=R.string.fill}
                    Action(Glyph.Copy,R.string.copy){
                        val copies=page.lines.filter{it.id in ids}.map{Motion(Sample(0f,0f),20f,20f).apply(it.cloneElement())}
                        revise{it+copies}
                        ids=copies.mapTo(hashSetOf()){it.id}
                    }
                    Action(Glyph.Front,R.string.front){revise{list->list.sortedBy{it.id in ids}}}
                    Action(Glyph.Trash,R.string.remove){revise{list->list.filterNot{it.id in ids}};ids=emptySet()}
                    Action(Glyph.Close,R.string.deselect){ids=emptySet()}
                }

                CompositionLocalProvider(LocalContentColor provides colors.onSurface){
                    when(dialog){
        R.string.style->Popover(::close,330.dp){
            val first=page.lines.first{it.id in ids}
            var weight by remember{mutableFloatStateOf(first.width)}
            var alpha by remember{mutableFloatStateOf(first.alpha.toFloat())}
            Text(s(R.string.width),style=label)
            Box(Modifier.fillMaxWidth().height(40.dp),Alignment.Center){
                Box(Modifier.fillMaxWidth(.7f).height(weight.coerceAtMost(40f).dp)
                    .background(Color(first.color).copy(alpha=alpha/255f),CircleShape))
            }
            FolioSlider(weight,{weight=it},valueRange=.5f..maxOf(32f,first.width))
            Text(s(R.string.opacity)+"   "+(alpha/2.55f).toInt()+"%",style=label)
            FolioSlider(alpha,{alpha=it},valueRange=10f..255f)
            Pill(s(R.string.save),true){
                revise{list->list.map{if(it.id in ids)it.style(weight=if(weight==first.width)it.width else weight,
                    opacity=if(alpha==first.alpha.toFloat())it.alpha else alpha.toInt()) else it}}
                close()
            }
        }
        R.string.fill->Popover(::close,330.dp){
            fun fill(c:Int?){
                revise{list->list.map{if(it.id in ids&&it is Figure&&it.kind.closed)it.copy(fill=c) else it}}
                close()
            }
            Pill(s(R.string.nofill)){fill(null)}
            val soft=listOf(0xffc7dae7,0xffcce5d8,0xfff5dfb1,0xffebc3b9,0xffd9cfeb).map{it.toInt()}
            val fillColor=page.lines.filterIsInstance<Figure>().first{it.id in ids&&it.kind.closed}.fill
            Swatches(soft.map{Color(it)},soft.indexOf(fillColor)){fill(soft[it])}
            ColorPicker(p.copy(tool=Tool.Ball,color=fillColor?:p.color)){fill(it.color)}
        }
        R.string.stroke->Popover(::close,330.dp){
            val selectedColor=page.lines.first{it.id in ids}.color
            ColorPicker(p.copy(tool=Tool.Ball,color=selectedColor)){choice->
                revise{list->list.map{if(it.id in ids)it.style(c=choice.color) else it}}
                vm.preferences(p.copy(recent=choice.recent))
                close()
            }
        }

                    }
                }
            }
        }
    }
    when(dialog){
        R.string.paper->Sheet(s(dialog),::close){PaperChoices(page.paper){n->change{it.copy(paper=n)};close()}}
        R.string.remove->Confirm(::close){
            val source=latest()
            vm.put(source.copy(pages=source.pages.filterNot{it.id==page.id},viewport=null,lastPage=null))
            index=minOf(at,b.pages.size-2)
            close()
        }
    }
}
@androidx.compose.ui.tooling.preview.Preview(widthDp=600)
@Composable fun ToolbarPreview()=Theme(false){Toolbar(Prefs(),{})}

@Composable private fun Thumbnail(vm:Desk,b:Book,page:Page,modifier:Modifier){
    val loaded by produceState(page,page){
        if(page.cold)try{value=vm.store.resolve(page)}catch(e:CancellationException){throw e}
        catch(_:Exception){vm.store.readError.value=true}
    }
    PreviewPage(b,loaded,modifier)
}
