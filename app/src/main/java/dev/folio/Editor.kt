package dev.folio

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

val shapeIcons=listOf(Glyph.Segment,Glyph.Rectangle,Glyph.Square,Glyph.Circle,Glyph.Ellipse,Glyph.Triangle)
val tools=listOf(Glyph.Ball,Glyph.Pen,Glyph.Pencil,Glyph.Marker,Glyph.Erase)
val toolNames=listOf(R.string.ball,R.string.pen,R.string.pencil,R.string.marker,R.string.eraser)

@Composable fun ColorPicker(p:Prefs,save:(Prefs)->Unit){
    val options=(palette+p.recent).distinct()
    Swatches(options.map{Color(it)},options.indexOf(p.current)){save(p.paint(options[it]))}
    var hex by rememberSaveable(p.current){mutableStateOf(Integer.toHexString(p.current).takeLast(6))}
    Field(hex,s(R.string.custom)+" · #RRGGBB"){hex=it.removePrefix("#").take(6)}
    Pill(s(R.string.custom),true,hex.matches(Regex("[a-fA-F0-9]{6}"))){save(p.paint(hex.toInt(16) or 0xff000000.toInt()))}
}
@Composable fun WeightPicker(p:Prefs,save:(Prefs)->Unit){
    val max=if(p.tool==Tool.Marker||p.tool==Tool.Eraser)60f else 12f
    Box(Modifier.fillMaxWidth().height(68.dp).background(Color.White,round),Alignment.Center){
        Box(Modifier.fillMaxWidth(.7f).height(p.width.dp).background(if(p.tool==Tool.Eraser)Color.LightGray else Color(p.current),CircleShape))
    }
    Slider(p.width,{save(p.resize(it))},valueRange=.6f..max,colors=SliderDefaults.colors(inactiveTrackColor=colors.outlineVariant))
}
@Composable fun Editor(b:Book,p:Prefs,vm:Desk,back:()->Unit){
    var index by rememberSaveable(b.id){mutableIntStateOf(0)}
    val at=index.coerceIn(b.pages.indices)
    val page=b.pages[at]
    val history=remember(page.id){History()}
    var panel by rememberSaveable{mutableStateOf(false)}
    var focus by rememberSaveable{mutableStateOf(false)}
    var dialog by rememberSaveable{mutableIntStateOf(0)}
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
        vm.put(b.copy(pages=b.pages.toMutableList().apply{add(at+1,next)}))
        index=at+1
        close()
    }
    val saving by vm.store.saving.collectAsState()
    val failed by vm.store.failed.collectAsState()
    val zoom=remember{ZoomControl()}
    var percent by remember{mutableIntStateOf(100)}
    BoxWithConstraints(Modifier.fillMaxSize()){
    val narrow=maxWidth<840.dp
    Column(Modifier.fillMaxSize()){
        if(!focus)Row(Modifier.fillMaxWidth().background(colors.surface).padding(horizontal=10.dp,vertical=3.dp),verticalAlignment=Alignment.CenterVertically){
            Action(Glyph.Back,R.string.back,click=back)
            Column(Modifier.weight(1f)){
                Text(b.name,style=label,maxLines=1,overflow=TextOverflow.Ellipsis)
                Text(s(if(failed)R.string.error else if(saving)R.string.saving else R.string.saved),
                    style=meta,color=colors.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            Text("${at+1} / ${b.pages.size}",style=meta,color=colors.onSurfaceVariant)
            Action(Glyph.Panel,R.string.pages,panel){panel=!panel}
            if(!narrow)Rule()
            Action(Glyph.Undo,R.string.undo,enabled=history.canUndo){ids=emptySet();change{it.copy(lines=history.undo(it.lines))}}
            Action(Glyph.Redo,R.string.redo,enabled=history.canRedo){ids=emptySet();change{it.copy(lines=history.redo(it.lines))}}
            if(!narrow)Action(Glyph.Focus,R.string.focus){focus=true;panel=false}
            Action(Glyph.More,R.string.more){dialog=R.string.more}
        }
        if(panel&&narrow){
            androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth().background(colors.surfaceVariant),
                verticalAlignment=Alignment.CenterVertically){
                item{Action(Glyph.Plus,R.string.add){insert(Page(page.paper))}}
                itemsIndexed(b.pages,key={_,v->v.id}){i,v->
                    Row(Modifier.padding(4.dp).clip(round).selectableRow(i==at){index=i}
                        .border(1.dp,if(i==at)colors.primary else Color.Transparent,round).padding(6.dp),
                        verticalAlignment=Alignment.CenterVertically){
                        PreviewPage(b,v,Modifier.width(44.dp))
                        Text((i+1).toString(),Modifier.padding(8.dp),style=meta)
                        if(i==at)Action(Glyph.More,R.string.actions){dialog=R.string.more}
                    }
                }
            }
        }
        Row(Modifier.weight(1f)){
            if(panel&&!narrow)Column(Modifier.width(136.dp).fillMaxHeight().background(colors.surfaceVariant),horizontalAlignment=Alignment.CenterHorizontally){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Text(s(R.string.pages),style=label)
                    Action(Glyph.Plus,R.string.add){insert(Page(page.paper))}
                }
                val scroll=androidx.compose.foundation.lazy.rememberLazyListState()
                LaunchedEffect(at){scroll.scrollToItem(at)}
                LazyColumn(state=scroll){
                    itemsIndexed(b.pages,key={_,v->v.id}){i,v->
                        Column(Modifier.padding(4.dp).clip(round).selectableRow(i==at){index=i}
                            .border(if(i==at)2.dp else 0.dp,if(i==at)colors.primary else Color.Transparent,round).padding(10.dp),
                            horizontalAlignment=Alignment.CenterHorizontally){
                            PreviewPage(b,v,Modifier.width(100.dp))
                            Row(verticalAlignment=Alignment.CenterVertically){
                                Text((i+1).toString(),Modifier.padding(8.dp),style=meta)
                                if(i==at)Action(Glyph.More,R.string.actions){dialog=R.string.more}
                            }
                        }
                    }
                }
            }
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                androidx.compose.animation.AnimatedVisibility(!focus,enter=androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(fadeMs)),exit=androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(fadeMs))){Toolbar(p,{if(it.mode!=Mode.Lasso)ids=emptySet();vm.preferences(it)}){dialog=it}}
                Box(Modifier.fillMaxWidth().weight(1f)){
                val inkLabel=s(R.string.ink)
                AndroidView(::InkView,Modifier.fillMaxSize().semantics{contentDescription=inkLabel}){view->
                    zoom.view=view
                    view.zoomChanged={percent=it}
                    view.bind(b,page,p,fit,ids)
                    view.choose={ids=it}
                    view.move={selected,motion->revise{it.transform(selected,motion)}}
                    view.commit={line,removed,raw->
                        change{it.copy(lines=if(raw!=null&&line is Figure)history.convert(it.lines,raw,line)
                            else history.edit(it.lines,line,removed))}
                        if(line is Figure && raw==null){
                            ids=setOf(line.id)
                            vm.preferences(p.copy(mode=Mode.Lasso))
                        }
                    }
                }
                if(ids.isNotEmpty()&&!focus)Row(Modifier.align(Alignment.BottomCenter).padding(12.dp).shadow(3.dp,round).background(colors.surface).horizontalScroll(rememberScrollState())){
                    Action(Glyph.Pen,R.string.stroke){dialog=R.string.stroke}
                    Action(Glyph.Settings,R.string.style){dialog=R.string.style}
                    if(page.lines.any{it.id in ids&&it is Figure&&it.kind!=Kind.Segment})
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
                if(focus)Box(Modifier.align(Alignment.TopEnd).padding(8.dp).shadow(lift,round).background(colors.surface)){
                    Action(Glyph.Focus,R.string.exit_focus){focus=false}
                }else if(ids.isEmpty())ZoomBar(zoom,percent,Modifier.align(Alignment.BottomEnd))
                }
            }
        }
    }
    }
    when(dialog){
        R.string.more->Sheet(b.name,::close){
            Navigation(s(R.string.add),Glyph.Plus){insert(Page(page.paper))}
            Navigation(s(R.string.copy)+" · "+s(R.string.page),Glyph.Panel){insert(page.duplicate())}
            Navigation(s(R.string.paper),Glyph.ListRows){dialog=R.string.paper}
            Navigation(s(R.string.fit),Glyph.Width){fit++;close()}
            Navigation(s(R.string.focus),Glyph.Focus,focus){focus=!focus;panel=false;close()}
            Navigation(s(R.string.finger),Glyph.Pencil,p.finger){vm.preferences(p.copy(finger=!p.finger));close()}
            if(b.pages.size>1)Navigation(s(R.string.remove)+" · "+s(R.string.page),Glyph.Erase){dialog=R.string.remove}
        }
        R.string.paper->Sheet(s(dialog),::close){PaperChoices(page.paper){n->change{it.copy(paper=n)};close()}}
        R.string.shapes->Sheet(s(dialog),::close){
            val names=listOf(R.string.segment,R.string.rectangle,R.string.square,R.string.circle,R.string.ellipse,R.string.triangle)
            Kind.entries.forEach{kind->
                Navigation(s(names[kind.ordinal]),shapeIcons[kind.ordinal],p.mode==Mode.Shapes&&p.shape==kind){
                    ids=emptySet()
                    vm.preferences(p.copy(shape=kind,mode=Mode.Shapes,tool=if(p.tool==Tool.Eraser)Tool.Ball else p.tool))
                    close()
                }
            }
        }
        R.string.style->Sheet(s(dialog),::close){
            val first=page.lines.first{it.id in ids}
            var weight by remember{mutableFloatStateOf(first.width)}
            var alpha by remember{mutableFloatStateOf(first.alpha.toFloat())}
            Text(s(R.string.width),style=label)
            Box(Modifier.fillMaxWidth().height(40.dp),Alignment.Center){
                Box(Modifier.fillMaxWidth(.7f).height(weight.coerceAtMost(40f).dp)
                    .background(Color(first.color).copy(alpha=alpha/255f),CircleShape))
            }
            Slider(weight,{weight=it},valueRange=.5f..maxOf(32f,first.width))
            Text(s(R.string.opacity)+"   "+(alpha/2.55f).toInt()+"%",style=label)
            Slider(alpha,{alpha=it},valueRange=10f..255f)
            Pill(s(R.string.save),true){
                revise{list->list.map{if(it.id in ids)it.style(weight=if(weight==first.width)it.width else weight,
                    opacity=if(alpha==first.alpha.toFloat())it.alpha else alpha.toInt()) else it}}
                close()
            }
        }
        R.string.fill->Sheet(s(dialog),::close){
            fun fill(c:Int?){
                revise{list->list.map{if(it.id in ids&&it is Figure&&it.kind!=Kind.Segment)it.copy(fill=c) else it}}
                close()
            }
            Pill(s(R.string.nofill)){fill(null)}
            val soft=listOf(0xffc7dae7,0xffcce5d8,0xfff5dfb1,0xffebc3b9,0xffd9cfeb).map{it.toInt()}
            val fillColor=page.lines.filterIsInstance<Figure>().first{it.id in ids&&it.kind!=Kind.Segment}.fill
            Swatches(soft.map{Color(it)},soft.indexOf(fillColor)){fill(soft[it])}
            ColorPicker(p.copy(tool=Tool.Ball,color=fillColor?:p.color)){fill(it.color)}
        }
        R.string.stroke->Sheet(s(dialog),::close){
            val selectedColor=page.lines.first{it.id in ids}.color
            ColorPicker(p.copy(tool=Tool.Ball,color=selectedColor)){choice->
                revise{list->list.map{if(it.id in ids)it.style(c=choice.color) else it}}
                vm.preferences(p.copy(recent=choice.recent))
                close()
            }
        }
        R.string.color->Sheet(s(dialog),::close){ColorPicker(p){vm.preferences(it);close()}}
        R.string.width->Sheet(s(dialog),::close){WeightPicker(p,vm::preferences);Pill(s(R.string.save),true,click=::close)}
        R.string.remove->Confirm(::close){
            vm.put(b.copy(pages=b.pages.filterNot{it.id==page.id}))
            index=minOf(at,b.pages.size-2)
            close()
        }
    }
}
@androidx.compose.ui.tooling.preview.Preview(widthDp=600)
@Composable fun ToolbarPreview()=Theme(false){Toolbar(Prefs(),{},{})}




