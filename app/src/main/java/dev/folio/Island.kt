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

enum class IslandState { Hidden, Compact, Expanded, Processing, Success, Warning, Error }

fun islandState(failed:Boolean,kind:Kind?,miss:Boolean,success:Boolean=false,processing:Boolean=false)=when{
    failed->IslandState.Error
    miss->IslandState.Warning
    kind!=null->IslandState.Expanded
    processing->IslandState.Processing
    success->IslandState.Success
    else->IslandState.Hidden
}

class RecognitionGate{
    private var last:Long?=null
    fun allow(now:Long):Boolean{
        if(last?.let{now-it<2200L}==true)return false
        last=now
        return true
    }
}

private val found=listOf(R.string.found_line,R.string.found_rectangle,R.string.found_square,
    R.string.found_circle,R.string.found_ellipse,R.string.found_triangle)

@Composable fun Island(state:IslandState,kind:Kind?,store:Store,modifier:Modifier){
    AnimatedContent(state to kind,modifier,transitionSpec={
        (fadeIn(tween(160))+scaleIn(tween(200),initialScale=.9f)) togetherWith fadeOut(tween(100))
    },contentAlignment=Alignment.Center){(event,shape)->
        if(event!=IslandState.Hidden)CompositionLocalProvider(LocalContentColor provides Color.White){
            Row(Modifier.shadow(8.dp,CircleShape).background(Brush.linearGradient(listOf(Color(0xff303135),Color(0xff101113))),CircleShape)
                .border(1.dp,Color.White.copy(.15f),CircleShape).semantics{liveRegion=LiveRegionMode.Polite}
                .padding(horizontal=16.dp).heightIn(min=50.dp),Arrangement.spacedBy(12.dp),Alignment.CenterVertically){
                val error=event==IslandState.Error
                val tint=if(error)Color(0xffff928c) else if(event==IslandState.Warning)intelligence else Color(0xff6aef93)
                Box(Modifier.size(34.dp).background(tint.copy(.14f),CircleShape),Alignment.Center){
                    IconLine(if(event==IslandState.Success)Glyph.Check else shape?.let{shapeIcons[it.ordinal]}?:Glyph.Scan,tint)
                }
                Column(Modifier.widthIn(max=232.dp).padding(vertical=6.dp)){
                    Text(s(when(event){
                        IslandState.Error->R.string.error
                        IslandState.Warning->R.string.miss
                        IslandState.Processing->R.string.convert
                        else->shape?.let{found[it.ordinal]}?:R.string.recognized
                    }),style=label)
                    if(event==IslandState.Expanded)Text(s(R.string.release_hint),style=meta,color=Color(0xffd5d6de))
                }
                if(error)Action(Glyph.Redo,R.string.retry){store.retrySave()}
            }
        }
    }
}

@Composable fun ToolPanel(p:Prefs,save:(Prefs)->Unit,close:()->Unit){
    val erasing=p.tool==Tool.Eraser
    val max=if(erasing||p.tool==Tool.Marker)60f else 12f
    var tab by remember{mutableIntStateOf(0)}
    Row(verticalAlignment=Alignment.CenterVertically){
        if(!erasing)Segments(listOf(s(R.string.stroke),s(R.string.color)),tab){tab=it}
        else Segments(listOf(s(R.string.whole),s(R.string.partial)),if(p.partial)1 else 0){save(p.copy(partial=it==1))}
        Spacer(Modifier.weight(1f))
        Action(Glyph.Close,R.string.close,click=close)
    }
    if(tab==1){ColorPicker(p,save);return}
    val alpha=p.opacity[p.tool.ordinal]
    Canvas(Modifier.fillMaxWidth().height(64.dp).background(Color.White,round)){
        val path=Path().apply{
            moveTo(size.width*.08f,size.height*.65f)
            cubicTo(size.width*.45f,-size.height*.32f,size.width*.56f,size.height*1.35f,size.width*.92f,size.height*.38f)
        }
        drawPath(path,if(erasing)Color.LightGray else Color(p.current).copy(alpha/255f),
            style=Stroke(p.width.coerceAtMost(34f).dp.toPx(),cap=StrokeCap.Round))
    }
    Row{
        Text(s(R.string.width),Modifier.weight(1f),style=label)
        Text(String.format(androidx.compose.ui.platform.LocalConfiguration.current.locales[0],"%.2f mm",p.width/4),style=meta)
    }
    FolioSlider(p.width,{save(p.resize(it))},valueRange=.6f..max)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
        listOf(.06f,.15f,.25f,.42f,.65f,.92f).forEach{ratio->
            val width=max*ratio
            val desc=s(R.string.width)
            Box(Modifier.size(46.dp).clip(round).semantics{contentDescription="$desc $width"}
                .clickable{save(p.resize(width))},Alignment.Center){
                Box(Modifier.size((4+ratio*16).dp).background(if(kotlin.math.abs(width-p.width)<.2f)brand else colors.onSurface,CircleShape))
            }
        }
    }
    if(!erasing){
        Text(s(R.string.opacity)+"  "+(alpha*100/255)+"%",style=label)
        FolioSlider(alpha.toFloat(),{value->save(p.copy(opacity=p.opacity.mapIndexed{i,a->if(i==p.tool.ordinal)value.toInt() else a}))},valueRange=10f..255f)
    }
}
