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

// Layered instruments in a 36 x 64 viewport, lit from the left.
private val bodies=listOf(
    "M11 68V22L15 9H21L25 22V68Z",
    "M10 68V36L7 24L18 2L29 24L26 36V68Z",
    "M10 68V20L18 2L26 20V68Z",
    "M6 68V29L11 21V12L25 5V21L30 29V68Z",
    "M7 51V17Q7 11 13 11H23Q29 11 29 17V51Q29 56 24 56H12Q7 56 7 51Z"
)
private val seams=listOf(
    "M11 23H25M11 26H25M11 45H25M11 48H25M14 30V42",
    "M18 3V21M10 34H26M10 38H26M10 42H26M14 46V66",
    "M10 20L14 17L18 20L22 17L26 20M14 17V68M22 17V68",
    "M11 21H25M6 29H30M6 34H30",
    "M7 32H29M7 47H29"
)
private val inserts=listOf("M15 10L17 3H19L21 10Z","M10 39H26V68H10Z","M10 20L14 17L18 20L22 17L26 20V68H10Z",
    "M11 12L25 5V21H11ZM6 34H30V68H6Z","M7 32H29V47H7Z")

@Composable fun Instrument(tool:Tool,p:Prefs,click:()->Unit){
    val i=tool.ordinal
    val paths=remember(tool){listOf(bodies[i],seams[i],inserts[i]).map{PathParser().parsePathString(it).toPath()}}
    val active=p.mode==Mode.Ink&&p.tool==tool
    val desc=s(toolNames[i])
    val ink=Color(p.copy(tool=tool).current)
    val rise by androidx.compose.animation.core.animateDpAsState(if(active)0.dp else 7.dp,androidx.compose.animation.core.tween(160))
    Box(Modifier.size(58.dp,62.dp).clip(RoundedCornerShape(22.dp)).background(if(active)colors.primaryContainer else Color.Transparent)
        .semantics{contentDescription=desc;selected=active}.clickable(role=Role.Button,onClick=click),Alignment.TopCenter){
        Canvas(Modifier.offset{IntOffset(0,rise.roundToPx())}.size(36.dp,64.dp).rotate(when(tool){
            Tool.Pen->0f;Tool.Eraser->32f;Tool.Marker->16f;else->23f
        })){
            scale(size.width/36f,pivot=Offset.Zero){
                val edge=Color(0xff191e2c)
                val metal=Brush.horizontalGradient(listOf(Color(0xff75869b),Color.White,Color(0xffccd5e0),Color.White,Color(0xff6d7782)),6f,30f)
                val gloss=Brush.horizontalGradient(listOf(Color.Black.copy(.35f),Color.Transparent,Color.White.copy(.52f),Color.Transparent,Color.Black.copy(.34f)),7f,29f)
                if(tool==Tool.Pencil)drawPath(paths[0],Color(0xfff4d0a1)) else drawPath(paths[0],metal)
                if(tool==Tool.Ball)drawRect(edge,Offset(11f,26f),androidx.compose.ui.geometry.Size(14f,19f))
                drawPath(paths[2],when(tool){
                    Tool.Eraser->if(p.partial)Color(0xff9ed7fa) else Color(0xffffb1be)
                    Tool.Pencil->Color(0xffffb525)
                    else->ink
                })
                drawPath(paths[2],gloss)
                if(tool==Tool.Pen)drawCircle(edge,2.1f,Offset(18f,21f))
                if(tool==Tool.Pencil)drawPath(Path().apply{moveTo(15f,9f);lineTo(18f,2f);lineTo(21f,9f);close()},edge)
                drawPath(paths[0],edge,style=Stroke(1.05f,join=StrokeJoin.Round))
                drawPath(paths[1],edge.copy(.82f),style=Stroke(.9f,cap=StrokeCap.Round))
                if(tool==Tool.Ball)drawLine(Color.White.copy(.7f),Offset(14f,28f),Offset(14f,42f),1.4f)
            }
        }
        if(active)Box(Modifier.align(Alignment.BottomEnd).padding(10.dp).size(6.dp).background(brand,CircleShape))
    }
}
@Composable fun Rule()=VerticalDivider(Modifier.height(24.dp).padding(horizontal=5.dp),color=colors.outlineVariant)


val shapeNames=listOf(R.string.segment,R.string.rectangle,R.string.square,R.string.circle,R.string.ellipse,R.string.triangle,R.string.arrow,R.string.diamond,R.string.rounded,R.string.hexagon)

@Composable fun ShapePalette(p:Prefs,save:(Prefs)->Unit,close:()->Unit){
    Popover(close,318.dp){
        Text(s(R.string.shapes),Modifier.padding(8.dp),style=toolbarLabel)
        Kind.entries.chunked(5).forEach{group->
            Row{
                for(k in group){
                    val active=p.mode==Mode.Shapes&&p.shape==k
                    Column(Modifier.weight(1f).clip(round).background(if(active)colors.primaryContainer else Color.Transparent)
                        .selectableRow(active){
                            save(p.copy(mode=Mode.Shapes,shape=k,tool=if(p.tool==Tool.Eraser)Tool.Ball else p.tool))
                            close()
                        }.padding(vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally){
                        IconLine(shapeIcons[k.ordinal],size=26)
                        Text(s(shapeNames[k.ordinal]),Modifier.padding(top=3.dp),style=meta.copy(fontSize=10.sp),maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                }
            }
        }
        HorizontalDivider(color=colors.outlineVariant)
        Text(s(R.string.stroke),Modifier.padding(8.dp),style=label)
        val ink=if(p.tool==Tool.Eraser)p.copy(tool=Tool.Ball) else p
        val inks=(listOf(ink.current)+ink.favorites+palette).distinct().take(5)
        Swatches(inks.map{Color(it)},0){save(ink.paint(inks[it]))}
        Text(s(R.string.fill),style=meta)
        Row(verticalAlignment=Alignment.CenterVertically){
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

@Composable fun Toolbar(p:Prefs,save:(Prefs)->Unit){
    var menu by remember{mutableIntStateOf(0)}
    fun close(){menu=0}
    Row(Modifier.glass(CircleShape).horizontalScroll(rememberScrollState()).padding(horizontal=14.dp,vertical=4.dp),
        verticalAlignment=Alignment.CenterVertically){
        Tool.entries.forEach{t->
            if(t==Tool.Eraser)Rule()
            Box{
                Instrument(t,p){
                    if(p.mode==Mode.Ink&&p.tool==t)menu=R.string.width
                    else save(p.copy(tool=t,mode=Mode.Ink))
                }
                if(menu==R.string.width&&p.tool==t)Popover(::close,318.dp){ToolPanel(p,save,::close)}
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
                        Box(Modifier.size(48.dp,48.dp).clip(round).semantics{contentDescription="$quick ${i+1}"}
                            .clickable{save(p.paint(c))}.padding(10.dp).background(Color(c),CircleShape).border(.6.dp,Color.Gray.copy(.25f),CircleShape))
                    }
            }
            Box{
                Action(Glyph.More,R.string.width){menu=R.string.details}
                if(menu==R.string.details)Popover(::close,318.dp){ToolPanel(p,save,::close)}
            }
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
