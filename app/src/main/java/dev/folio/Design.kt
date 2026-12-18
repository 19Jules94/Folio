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


object Space {
    val xs=4.dp;val sm=8.dp;val md=12.dp;val lg=16.dp
    val xl=20.dp;val inset=24.dp;val section=32.dp;val edge=40.dp
}
private val inter=FontFamily(*listOf(FontWeight.Normal,FontWeight.Medium,FontWeight.SemiBold,FontWeight.Bold).map{
    Font(R.font.inter,weight=it,variationSettings=FontVariation.Settings(FontVariation.weight(it.weight)))
}.toTypedArray())
val display=TextStyle(fontFamily=inter,fontSize=34.sp,lineHeight=44.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-1.5).sp)
val bodyText=TextStyle(fontFamily=inter,fontSize=16.sp,lineHeight=22.sp)
val secondaryText=bodyText.copy(fontSize=14.sp)
val toolbarLabel=TextStyle(fontFamily=inter,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
val settingsLabel=bodyText.copy(fontWeight=FontWeight.Medium)
val cardShape=RoundedCornerShape(18.dp)
val floatShape=RoundedCornerShape(26.dp)
val smallShape=RoundedCornerShape(9.dp)
val islandColor=Color(0xff161618)
val success=Color(0xff34c759)
val intelligence=Color(0xffbfabff)
val brand=Color(0xff007aff)
val actionBlue=Color(0xff0665ce)
val gap = Space.md
val round = RoundedCornerShape(13.dp)
val lift = 7.dp
const val fadeMs = 180
val title = TextStyle(fontFamily=inter,fontSize=28.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-1).sp)
val heading = TextStyle(fontFamily=inter,fontSize=20.sp,fontWeight=FontWeight.SemiBold)
val label = TextStyle(fontFamily=inter,fontSize=15.sp,fontWeight=FontWeight.Medium)
val meta = TextStyle(fontFamily=inter,fontSize=13.sp)
val colors @Composable get() = MaterialTheme.colorScheme
@Composable fun Theme(dark:Boolean, content:@Composable ()->Unit){
    val fg=Color(if(dark) 0xfff5f5f7 else 0xff1d1d1f)
    val scheme=(if(dark) darkColorScheme() else lightColorScheme()).copy(
        background=Color(if(dark) 0xff111113 else 0xfff5f5f7),
        surface=Color(if(dark) 0xff222225 else 0xffffffff),
        surfaceVariant=Color(if(dark) 0xff2c2c30 else 0xffebebf0),
        surfaceContainer=Color(if(dark)0xff171719 else 0xfff2f2f5),
        surfaceContainerLow=Color(if(dark)0xff29292e else 0xfff8f8fa),
        outline=Color(if(dark)0xff3c3c42 else 0xffdcdce2),
        primaryContainer=Color(if(dark)0xff173552 else 0xffe8f2ff),
        error=Color(if(dark)0xffff817c else 0xffc42f29),
        onSurface=fg,onBackground=fg,
        onSurfaceVariant=Color(if(dark) 0xffb7b7c0 else 0xff626571),
        primary=Color(if(dark) 0xff409cff else 0xff0665ce),
        outlineVariant=Color(if(dark) 0xff35353b else 0xffe5e5ea))
    MaterialTheme(colorScheme=scheme){ CompositionLocalProvider(LocalContentColor provides fg){ProvideTextStyle(bodyText,content)} }
}
@Composable fun s(id:Int)=stringResource(id)

enum class Glyph(val path:String){
    Home("M2 11L12 2L22 11M4 10V19Q4 21 6 21H10V14H14V21H18Q20 21 20 19V10"), Next("M9 5L16 12L9 19"),
    Scan("M4 9V4H9M15 4H20V9M20 15V20H15M9 20H4V15M8 12H16"),
    Wave("M2 15Q7 4 12 12T22 9"),
    Minus("M5 12H19"), Fit("M3 5V19M21 5V19M6 12H18M9 9L6 12L9 15M15 9L18 12L15 15"),
    Focus("M4 10V4H10M14 4H20V10M20 14V20H14M10 20H4V14"),
    Trash("M4 6H20M9 6V3H15V6M6 6L7 21H17L18 6M10 10V17M14 10V17"),
    Copy("M8 8H20V21H8ZM4 16V4H15"), Bucket("M4 13L13 4L21 12L12 21ZM6 3L13 10M19 19L20 21"),
    Arrow("M4 20L20 4H11M20 4V13"), Diamond("M12 2L22 12L12 22L2 12Z"),
    Rounded("M7 5H17Q22 5 22 10V14Q22 19 17 19H7Q2 19 2 14V10Q2 5 7 5Z"),
    Hexagon("M2 12L7 3H17L22 12L17 21H7Z"),
    Segment("M4 20L20 4"), Rectangle("M2 5H22V19H2Z"), Square("M4 4H20V20H4Z"),
    Circle("M21 12A9 9 0 1 1 3 12A9 9 0 1 1 21 12Z"), Ellipse("M22 12A10 7 0 1 1 2 12A10 7 0 1 1 22 12Z"),
    Triangle("M12 3L22 20H2Z"),
    Lasso("M9 18C-2 15 2 3 13 3C25 3 25 17 13 18C6 18 7 11 11 14C14 17 9 23 5 21"),
    Shapes("M3 4H15V16H3ZM21 15A6 6 0 1 1 9 15A6 6 0 1 1 21 15"),
    Close("M6 6L18 18M6 18L18 6"), Front("M5 10L12 3L19 10M12 3V20"),
    Plus("M5 12H19M12 5V19"), Back("M15 5L8 12L15 19"),
    Books("M4 4H8V20H4ZM12 4V20M16 5L20 19"),
    Clock("M21 12A9 9 0 1 1 3 12A9 9 0 1 1 21 12M12 7V12L16 14"),
    Star("M12 2L15 9L22 10L17 15L18 22L12 18L6 22L7 15L2 10L9 9Z"),
    Folder("M3 6Q3 4 5 4H10L13 7H19Q21 7 21 9V18Q21 20 19 20H5Q3 20 3 18Z"),
    Settings("M10 2H14L15 5L17 6L20 5L22 9L20 11V13L22 15L20 19L17 18L15 19L14 22H10L9 19L7 18L4 19L2 15L4 13V11L2 9L4 5L7 6L9 5ZM16 12A4 4 0 1 1 8 12A4 4 0 1 1 16 12"),
    Search("M16 10A6 6 0 1 1 4 10A6 6 0 1 1 16 10M15 15L21 21"),
    Sort("M3 6H14M3 12H11M3 18H8M18 5V19L14 15M18 19L21 15"),
    Grid("M4 4H10V10H4ZM14 4H20V10H14ZM4 14H10V20H4ZM14 14H20V20H14Z"),
    ListRows("M3 6H4M8 6H21M3 12H4M8 12H21M3 18H4M8 18H21"),
    Panel("M6 4H18Q21 4 21 7V17Q21 20 18 20H6Q3 20 3 17V7Q3 4 6 4ZM10 4V20"),
    More("M5 12h.3M12 12h.3M19 12h.3"),
    Undo("M9 5L4 10L9 15M5 10H15Q21 10 20 16Q19 19 15 19H12"),
    Redo("M15 5L20 10L15 15M19 10H9Q3 10 4 16Q5 19 9 19H12"),
    Ball("M4 20L6 14L17 3Q19 2 21 6L10 17ZM6 14L10 17M13 7L17 11"),
    Pen("M3 21L6 10L14 7L17 10L14 18ZM3 21L10 14M13 6L18 11L21 8L16 3Z"),
    Pencil("M3 21L5 14L16 3L21 8L10 19ZM5 14L10 19M13 6L18 11"),
    Marker("M3 18L7 14L7 11L16 2L22 8L13 17H10L7 20ZM7 11L13 17M3 22H16"),
    Erase("M9 20L3 14L15 2L22 9L11 20H9M8 9L15 16M11 20H21"),
    Width("M4 7H20M4 12H20M4 17H20M4 18H20M4 16H20"),
    Check("M4 12L10 18L20 6")
}
@Composable fun IconLine(g:Glyph,tint:Color=LocalContentColor.current,size:Int=23){
    val path=remember(g){androidx.compose.ui.graphics.vector.PathParser().parsePathString(g.path).toPath()}
    Canvas(Modifier.size(size.dp)){
        scale(this.size.width/24f,pivot=androidx.compose.ui.geometry.Offset.Zero){
            drawPath(path,tint,style=Stroke(if(g==Glyph.More) 3.6f else 1.65f,pathEffect=if(g==Glyph.Lasso)PathEffect.dashPathEffect(floatArrayOf(3f,3f)) else null,cap=StrokeCap.Round,join=StrokeJoin.Round))
        }
    }
}
@Composable fun Action(g:Glyph,id:Int,active:Boolean=false,enabled:Boolean=true,click:()->Unit){
    val desc=s(id)
    Box(Modifier.size(48.dp).clip(round).background(if(active) colors.primary.copy(.13f) else Color.Transparent)
        .semantics{ contentDescription=desc; selected=active }.clickable(enabled=enabled,role=Role.Button,onClick=click)
        .alpha(if(enabled) 1f else .3f),Alignment.Center){
        IconLine(g,if(active) colors.primary else LocalContentColor.current)
        if(active) Box(Modifier.align(Alignment.BottomCenter).padding(bottom=4.dp).size(4.dp).background(colors.primary,CircleShape))
    }
}
@Composable fun Pill(text:String,primary:Boolean=false,enabled:Boolean=true,click:()->Unit){
    Box(Modifier.heightIn(min=48.dp).alpha(if(enabled)1f else .4f).clip(round)
        .clickable(enabled=enabled,role=Role.Button,onClick=click),Alignment.Center){
        Text(text,Modifier.background(if(primary)Brush.verticalGradient(listOf(brand,Color(0xff075ad9))) else Brush.verticalGradient(listOf(colors.surfaceVariant,colors.surfaceVariant)),CircleShape).padding(21.dp,12.dp),
            color=if(primary) Color.White else colors.onSurface,style=label,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
@Composable fun Field(value:String,hint:String,bg:Color=colors.background,change:(String)->Unit){
    BasicTextField(value,change,Modifier.fillMaxWidth().background(bg,round).padding(14.dp)
        .semantics{contentDescription=hint},singleLine=true,textStyle=label.copy(color=colors.onSurface),cursorBrush=SolidColor(colors.primary)){
        if(value.isEmpty()) Text(hint,style=label,color=colors.onSurfaceVariant)
        it()
    }
}
@Composable fun Sheet(name:String,close:()->Unit,body:@Composable ColumnScope.()->Unit){
    androidx.compose.ui.window.Dialog(close){
        GentleDim()
        Column(Modifier.widthIn(max=480.dp).background(colors.surface,RoundedCornerShape(24.dp))
            .verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(gap)){
            Text(name,style=heading)
            body()
        }
    }
}
@Composable fun Choices(items:List<String>,index:Int,select:(Int)->Unit){
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        items.forEachIndexed{i,t->Pill(if(i==index)"✓  $t" else t,i==index){select(i)}}
    }
}
@androidx.compose.ui.tooling.preview.Preview
@Composable fun ComponentsPreview()=Theme(false){Row {Action(Glyph.Pen,R.string.pen,true){};Pill(s(R.string.create),true){}}}
