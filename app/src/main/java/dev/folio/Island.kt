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

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay

enum class IslandState { Hidden, Saving, Saved, Error, Detected, Tool, Selection, Miss }

fun islandState(failed:Boolean,kind:Kind?,tool:Boolean,miss:Boolean,selection:Boolean,notice:IslandState)=when{
    failed->IslandState.Error
    kind!=null->IslandState.Detected
    tool->IslandState.Tool
    miss->IslandState.Miss
    selection->IslandState.Selection
    else->notice
}

@Composable fun saveNotice(store:Store):IslandState{
    val saving by store.saving.collectAsState()
    val committed by store.committed.collectAsState()
    var seen by remember(store){mutableLongStateOf(committed)}
    var notice by remember{mutableStateOf(IslandState.Hidden)}
    LaunchedEffect(saving,committed){
        if(saving){
            delay(400)
            if(store.saving.value)notice=IslandState.Saving
        }else if(committed>seen){
            seen=committed
            notice=IslandState.Saved
            delay(1250)
            notice=IslandState.Hidden
        }else notice=IslandState.Hidden
    }
    return notice
}

private val found=listOf(R.string.found_line,R.string.found_rectangle,R.string.found_square,
    R.string.found_circle,R.string.found_ellipse,R.string.found_triangle)

@Composable fun Island(state:IslandState,kind:Kind?,store:Store,modifier:Modifier,
    tool:@Composable ()->Unit,selection:@Composable ()->Unit){
    AnimatedVisibility(state!=IslandState.Hidden,modifier,
        enter=fadeIn(tween(190))+scaleIn(tween(210),initialScale=.92f),
        exit=fadeOut(tween(180))+scaleOut(tween(180),targetScale=.95f)){
        CompositionLocalProvider(LocalContentColor provides Color.White){
            Box(Modifier.shadow(12.dp,floatShape).background(islandColor.copy(.98f),floatShape)
                .border(1.dp,Color.White.copy(.12f),floatShape).animateContentSize(tween(220))
                .semantics{liveRegion=LiveRegionMode.Polite},Alignment.Center){
                when(state){
                    IslandState.Selection->selection()
                    IslandState.Tool->tool()
                    IslandState.Detected->if(kind!=null) Row(Modifier.padding(22.dp,14.dp),
                        Arrangement.spacedBy(16.dp),Alignment.CenterVertically){
                        IconLine(shapeIcons[kind.ordinal],Color(0xff74baff),32)
                        Column{
                            Text(s(found[kind.ordinal]),style=heading)
                            Text(s(R.string.release_hint),style=meta,color=Color(0xffcbccd4))
                        }
                    }
                    IslandState.Hidden->Unit
                    else->Row(Modifier.padding(18.dp,12.dp),Arrangement.spacedBy(gap),Alignment.CenterVertically){
                        when(state){
                            IslandState.Saved->IconLine(Glyph.Check,success)
                            IslandState.Saving->CircularProgressIndicator(Modifier.size(18.dp),color=Color.White,strokeWidth=2.dp)
                            else->IconLine(Glyph.Scan,intelligence)
                        }
                        Text(s(when(state){
                            IslandState.Error->R.string.error
                            IslandState.Saved->R.string.saved
                            IslandState.Miss->R.string.miss
                            else->R.string.saving
                        }),Modifier.weight(1f,fill=false),style=toolbarLabel)
                        if(state==IslandState.Error)Action(Glyph.Redo,R.string.retry){store.retrySave()}
                    }
                }
            }
        }
    }
}

@Composable fun ToolIsland(p:Prefs,save:(Prefs)->Unit,close:()->Unit){
    val erasing=p.tool==Tool.Eraser
    val max=if(erasing||p.tool==Tool.Marker)60f else 12f
    Column(Modifier.widthIn(max=360.dp).padding(horizontal=16.dp,vertical=6.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            IconLine(tools[p.tool.ordinal])
            Text(s(toolNames[p.tool.ordinal]),Modifier.weight(1f).padding(start=12.dp),style=toolbarLabel)
            Text(String.format(java.util.Locale.getDefault(),"%.1f",p.width),style=label)
            Action(Glyph.Close,R.string.close,click=close)
        }
        if(!erasing){
            val inks=(p.favorites+p.recent+listOf(p.current)+palette).distinct().take(7)
            Row(Modifier.horizontalScroll(rememberScrollState())){
                Swatches(inks.map{Color(it)},inks.indexOf(p.current)){save(p.paint(inks[it]))}
            }
        }
        Row(verticalAlignment=Alignment.CenterVertically){
            listOf(.1f,.32f,.65f).forEach{ratio->
                val width=max*ratio
                val desc=s(R.string.width)
                Box(Modifier.size(44.dp).clip(round).semantics{contentDescription="$desc $width"}
                    .clickable{save(p.resize(width))},Alignment.Center){
                    Box(Modifier.width(27.dp).height((ratio*12).dp).background(Color.White,CircleShape))
                }
            }
            Slider(p.width,{save(p.resize(it))},Modifier.weight(1f),valueRange=.6f..max,
                colors=SliderDefaults.colors(activeTrackColor=Color.White,thumbColor=Color.White,inactiveTrackColor=Color.Gray))
        }
        if(!erasing){
            val alpha=p.opacity[p.tool.ordinal]
            Row(verticalAlignment=Alignment.CenterVertically){
                Text(s(R.string.opacity)+"  "+(alpha*100/255)+"%",style=meta)
                Slider(alpha.toFloat(),{value->save(p.copy(opacity=p.opacity.mapIndexed{i,a->if(i==p.tool.ordinal)value.toInt() else a}))},
                    Modifier.weight(1f).padding(start=12.dp),valueRange=10f..255f)
            }
        }
    }
}
