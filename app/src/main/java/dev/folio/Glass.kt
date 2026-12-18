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

import androidx.compose.ui.window.*
import androidx.compose.animation.*
import androidx.compose.animation.core.tween

@Composable fun Modifier.glass(shape:Shape=floatShape)=this
    .shadow(lift,shape,ambientColor=Color(0x50556887),spotColor=Color(0x80556887)).background(Brush.linearGradient(listOf(colors.surface.copy(.98f),colors.surfaceContainerLow.copy(.94f))),shape)
    .border(.8.dp,colors.surface.copy(.87f),shape).clip(shape)

@Composable fun Brand(compact:Boolean=false){
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(Space.sm)){
        Image(painterResource(R.drawable.mark),null,Modifier.size(if(compact)24.dp else 38.dp)
            .background(Brush.linearGradient(listOf(brand,Color(0xff165af5))),smallShape))
        Text("Folio",style=title.copy(fontSize=if(compact)20.sp else 28.sp))
    }
}

private class AnchorPosition(val gap:Int):PopupPositionProvider{
    override fun calculatePosition(anchorBounds:IntRect,windowSize:IntSize,layoutDirection:LayoutDirection,popupContentSize:IntSize):IntOffset{
        val x=anchorBounds.center.x-popupContentSize.width/2
        val below=anchorBounds.bottom+gap
        val above=anchorBounds.top-popupContentSize.height-gap
        val y=if(below+popupContentSize.height<=windowSize.height-gap)below else above
        return IntOffset(x.coerceIn(gap,maxOf(gap,windowSize.width-popupContentSize.width-gap)),
            y.coerceIn(gap,maxOf(gap,windowSize.height-popupContentSize.height-gap)))
    }
}
@Composable fun Popover(close:()->Unit,width:Dp=300.dp,body:@Composable ColumnScope.()->Unit){
    val margin=with(androidx.compose.ui.platform.LocalDensity.current){8.dp.roundToPx()}
    Popup(popupPositionProvider=remember(margin){AnchorPosition(margin)},onDismissRequest=close,
        properties=PopupProperties(focusable=true)){
        var open by remember{mutableStateOf(false)}
        LaunchedEffect(Unit){open=true}
        val alpha by androidx.compose.animation.core.animateFloatAsState(if(open)1f else .2f,tween(fadeMs))
        Column(Modifier.width(width).heightIn(max=480.dp).graphicsLayer{
            this.alpha=alpha;scaleX=.97f+.03f*alpha;scaleY=scaleX
        }.glass(cardShape).verticalScroll(rememberScrollState()).padding(Space.md),verticalArrangement=Arrangement.spacedBy(Space.xs),content=body)
    }
}
@Composable fun MenuItem(g:Glyph,id:Int,danger:Boolean=false,action:()->Unit){
    CompositionLocalProvider(LocalContentColor provides if(danger)colors.error else colors.onSurface){
        Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(round).clickable(onClick=action).padding(horizontal=Space.md),
            Arrangement.spacedBy(Space.md),Alignment.CenterVertically){
            IconLine(g,size=19)
            Text(s(id),style=label)
        }
    }
}
@Composable fun Segments(items:List<String>,index:Int,select:(Int)->Unit){
    Row(Modifier.background(colors.surfaceVariant,round).padding(3.dp).horizontalScroll(rememberScrollState())){
        items.forEachIndexed{i,t->
            Box(Modifier.clip(smallShape).background(if(i==index)colors.surface else Color.Transparent)
                .selectableRow(i==index){select(i)}.padding(14.dp,12.dp)){
                Text(t,style=if(index==i)toolbarLabel else secondaryText,color=if(index==i)colors.onSurface else colors.onSurfaceVariant)
            }
        }
    }
}

@Composable fun FolioSlider(
    value:Float,onValueChange:(Float)->Unit,modifier:Modifier=Modifier,
    valueRange:ClosedFloatingPointRange<Float>,darkSurface:Boolean=false
){
    val active=if(darkSurface)Color(0xff84baff) else colors.primary
    val rest=if(darkSurface)Color(0xff56565d) else colors.outline
    val fraction=((value-valueRange.start)/(valueRange.endInclusive-valueRange.start)).coerceIn(0f,1f)
    val slider=remember(valueRange){SliderState(fraction)}
    SideEffect{slider.value=fraction}
    Slider(slider,{onValueChange(valueRange.start+it*(valueRange.endInclusive-valueRange.start))},modifier,
        thumb={
            Box(Modifier.size(22.dp).shadow(3.dp,CircleShape).background(Color.White)
                .border(1.dp,Color.Black.copy(.1f),CircleShape))
        },track={
            Box(Modifier.fillMaxWidth().height(5.dp).background(rest,CircleShape)){
                Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(active,CircleShape))
            }
        })
}

@Composable fun GentleDim(){
    val dialog=androidx.compose.ui.platform.LocalView.current.parent as? DialogWindowProvider
    SideEffect{dialog?.window?.setDimAmount(.18f)}
}
