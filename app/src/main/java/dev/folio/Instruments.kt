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

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.PathParser

// Instrument silhouettes share a 32 x 40 viewport. The nib and band use the actual ink.
private val silhouettes=listOf(
    "M12 37L10 30V8Q10 5 13 5H19Q22 5 22 8V30L20 37Z M13 5V2H19V5",
    "M9 38V28L6 21L16 2L26 21L23 28V38Z",
    "M10 37V15L16 2L22 15V37Z",
    "M6 38V19L10 15V8L22 3V15L26 19V38Z",
    "M6 36V12Q6 6 12 6H20Q26 6 26 12V36Z"
)
private val details=listOf(
    "M11 14H21M11 18H21M19 22V31",
    "M16 4V17M18 18A2 2 0 1 1 14 18A2 2 0 1 1 18 18M10 27H22",
    "M10 15L13 18L16 15L19 18L22 15M13 18V36M19 18V36",
    "M10 15H22M7 21H25",
    "M7 18H25M7 31H25"
)
private val bands=listOf("M11 23H21V29H11Z","M10 30H22V37H10Z","M11 29H21V36H11ZM14 8L16 3L18 8Z",
    "M11 9L21 5V14H11ZM7 26H25V33H7Z","M7 18H25V30H7Z")

@Composable fun Instrument(tool:Tool,p:Prefs,click:()->Unit){
    val i=tool.ordinal
    val paths=remember(tool){listOf(silhouettes[i],details[i],bands[i]).map{PathParser().parsePathString(it).toPath()}}
    val active=p.mode==Mode.Ink&&p.tool==tool
    val desc=s(toolNames[i])
    val tint=when(tool){
        Tool.Marker->Color(p.highlight)
        Tool.Eraser->Color(0xffc7a69f)
        else->Color(p.copy(tool=tool).current)
    }
    val rise by androidx.compose.animation.core.animateDpAsState(if(active)(-1).dp else 1.dp)
    Box(Modifier.size(48.dp).clip(round).background(if(active)colors.primaryContainer else Color.Transparent).semantics{contentDescription=desc;selected=active}
        .clickable(role=Role.Button,onClick=click),Alignment.Center){
        Canvas(Modifier.offset{IntOffset(0,rise.roundToPx())}.size(26.dp,33.dp).rotate(when(tool){Tool.Ball,Tool.Pencil->-137f;Tool.Eraser->38f;else->0f})){
            scale(size.width/32f,pivot=Offset.Zero){
                val edge=Color(0xff303446)
                drawPath(paths[0],if(tool==Tool.Pencil)Color(0xffebcc9d) else Color(0xffeef0f2))
                drawPath(paths[2],tint)
                drawPath(paths[0],Brush.horizontalGradient(listOf(Color.Black.copy(.13f),Color.Transparent,Color.White.copy(.18f)),6f,26f))
                drawPath(paths[0],edge,style=Stroke(1.4f,join=StrokeJoin.Round))
                drawPath(paths[1],edge,style=Stroke(1.2f,cap=StrokeCap.Round))
            }
        }
        if(active)Box(Modifier.align(Alignment.BottomCenter).padding(bottom=3.dp).size(4.dp).background(colors.primary,CircleShape))
    }
}
@Composable fun Rule()=VerticalDivider(Modifier.height(24.dp).padding(horizontal=5.dp),color=colors.outlineVariant)


val shapeNames=listOf(R.string.segment,R.string.rectangle,R.string.square,R.string.circle,R.string.ellipse,R.string.triangle,R.string.arrow,R.string.diamond,R.string.rounded,R.string.hexagon)

@Composable fun ShapePalette(p:Prefs,save:(Prefs)->Unit,close:()->Unit){
    Popover(close,398.dp){
        Text(s(R.string.shapes),Modifier.padding(8.dp),style=toolbarLabel)
        Kind.entries.chunked(5).forEach{group->
            Row{
                for(k in group){
                    val active=p.mode==Mode.Shapes&&p.shape==k
                    Column(Modifier.weight(1f).clip(round).background(if(active)colors.primaryContainer else Color.Transparent)
                        .selectableRow(active){
                            save(p.copy(mode=Mode.Shapes,shape=k,tool=if(p.tool==Tool.Eraser)Tool.Ball else p.tool))
                            close()
                        }.padding(vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally){
                        IconLine(shapeIcons[k.ordinal],size=26)
                        Text(s(shapeNames[k.ordinal]),Modifier.padding(top=6.dp),style=meta,maxLines=2)
                    }
                }
            }
        }
        HorizontalDivider(color=colors.outlineVariant)
        Text(s(R.string.stroke),Modifier.padding(8.dp),style=label)
        val ink=if(p.tool==Tool.Eraser)p.copy(tool=Tool.Ball) else p
        val inks=(listOf(ink.current)+ink.favorites+palette).distinct().take(5)
        Swatches(inks.map{Color(it)},0){save(ink.paint(inks[it]))}
        Row(verticalAlignment=Alignment.CenterVertically){
            Text(s(R.string.fill),Modifier.padding(6.dp),style=meta)
            val fills=listOf(0xffc7dae7,0xffcce5d8,0xfff5dfb1,0xffebc3b9,0xffd9cfeb).map{it.toInt()}
            Row(Modifier.horizontalScroll(rememberScrollState())){
                Action(Glyph.Close,R.string.nofill,p.shapeFill==null){save(p.copy(shapeFill=null))}
                Swatches(fills.map{Color(it)},fills.indexOf(p.shapeFill)){save(p.copy(shapeFill=fills[it]))}
            }
        }
        Text(s(R.string.width),style=meta)
        FolioSlider(ink.width,{save(ink.resize(it))},valueRange=.6f..if(ink.tool==Tool.Marker)60f else 12f)
    }
}

@Composable fun Toolbar(p:Prefs,save:(Prefs)->Unit,show:(Int)->Unit){
    var menu by remember{mutableIntStateOf(0)}
    fun close(){menu=0}
    Row(Modifier.glass(CircleShape).horizontalScroll(rememberScrollState()).padding(horizontal=14.dp,vertical=6.dp),
        verticalAlignment=Alignment.CenterVertically){
        Tool.entries.forEach{t->
            if(t==Tool.Eraser)Rule()
            Instrument(t,p){
                if(p.mode==Mode.Ink&&p.tool==t)show(R.string.width)
                else save(p.copy(tool=t,mode=Mode.Ink))
            }
        }
        Action(Glyph.Lasso,R.string.lasso,p.mode==Mode.Lasso){save(p.copy(mode=Mode.Lasso))}
        Box{
            Action(if(p.mode==Mode.Shapes)shapeIcons[p.shape.ordinal] else Glyph.Shapes,R.string.shapes,p.mode==Mode.Shapes){menu=R.string.shapes}
            if(menu==R.string.shapes)ShapePalette(p,save,::close)
        }
        if(p.mode!=Mode.Lasso){
            Rule()
            if(p.tool!=Tool.Eraser){
                val desc=s(R.string.color)
                Box{
                    Box(Modifier.size(48.dp).clip(CircleShape).semantics{contentDescription=desc}
                        .clickable{menu=R.string.color}.padding(7.dp).border(2.dp,colors.primary,CircleShape)
                        .padding(4.dp).background(Color(p.current),CircleShape))
                    if(menu==R.string.color)Popover(::close,330.dp){
                        ColorPicker(p){save(it);close()}
                    }
                }
                val quick=s(R.string.quick)
                (p.favorites+p.recent+listOf(palette[0],palette[2],palette[3],palette[4],palette[5])).distinct()
                    .filter{it!=p.current}.take(4).forEachIndexed{i,c->
                        Box(Modifier.size(43.dp,48.dp).clip(round).semantics{contentDescription="$quick ${i+1}"}
                            .clickable{save(p.paint(c))}.padding(9.dp,12.dp).background(Color(c),CircleShape).border(.6.dp,Color.Gray.copy(.25f),CircleShape))
                    }
            }
            Action(Glyph.Wave,R.string.width){show(R.string.width)}
        }
    }
}

class ZoomControl {var view:InkView?=null}
@Composable fun ZoomBar(control:ZoomControl,percent:Int,modifier:Modifier){
    Row(modifier.glass(cardShape),verticalAlignment=Alignment.CenterVertically){
        Action(Glyph.Minus,R.string.zoom_out,enabled=percent>35){control.view?.zoomBy(.8f)}
        val desc=s(R.string.reset)
        Text("$percent%",Modifier.semantics{contentDescription=desc}.clickable{control.view?.zoomBy(0f)}.padding(6.dp,14.dp),style=meta)
        Action(Glyph.Plus,R.string.zoom_in,enabled=percent<600){control.view?.zoomBy(1.25f)}
        Rule()
        Action(Glyph.Fit,R.string.fit_page){control.view?.fitPage()}
    }
}
