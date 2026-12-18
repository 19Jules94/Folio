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

import androidx.compose.foundation.lazy.grid.*
import androidx.compose.ui.geometry.Offset
import java.text.DateFormat

private fun date(b:Book)=java.text.SimpleDateFormat("d MMM · HH:mm",java.util.Locale.getDefault()).format(java.util.Date(b.changed))
private fun pages(b:Book,id:String)=b.pages.size.toString()+" "+id.lowercase()

@Composable fun Cover(b:Book,width:Dp){
    val shape=RoundedCornerShape(6.dp,14.dp,14.dp,6.dp)
    val color=covers[b.cover]
    Box(Modifier.width(width).aspectRatio(.89f).shadow(4.dp,shape).background(
        Brush.linearGradient(listOf(lerp(color,Color.White,.14f),color,lerp(color,Color.Black,.12f))),shape).clip(shape)){
        Canvas(Modifier.matchParentSize()){
            val w=size.width
            val h=size.height
            when(b.cover){
                0->repeat(9){drawCircle(Color.White.copy(.28f),w*(.18f+it*.062f),Offset(w*.91f,h*1.04f),style=Stroke(w*.003f))}
                1,7->repeat(5){i->
                    val base=if(b.cover==7)Color(0xff9b9761) else Color(0xff5d8656)
                    translate(w*(.1f+i*.17f),h*(1.12f-i*.145f)){
                        rotate(if(i%2==0)32f else -28f,Offset.Zero){
                            val leaf=Path().apply{
                                moveTo(0f,0f)
                                quadraticTo(-w*.36f,-h*.26f,0f,-h*.64f)
                                quadraticTo(w*.37f,-h*.22f,0f,0f)
                            }
                            drawPath(leaf,Brush.horizontalGradient(listOf(lerp(base,Color.Black,.42f),base,lerp(base,Color.White,.27f)), -w*.17f,w*.17f))
                            drawLine(Color.White.copy(.48f),Offset.Zero,Offset(0f,-h*.64f),w*.004f)
                            for(k in 1..7)for(sign in listOf(-1,1)){
                                drawLine(Color.White.copy(.19f),Offset(0f,-h*k*.06f),Offset(sign*w*.13f,-h*(k*.06f+.1f)),w*.003f)
                            }
                        }
                    }
                }
                2,4->{
                    for(i in 0..110){
                        drawLine(Color.White.copy(.14f),Offset(i*w/110,0f),Offset(i*w/110,h),w*.003f)
                        drawLine(Color.Black.copy(.13f),Offset(0f,i*h/110),Offset(w,i*h/110),w*.003f)
                    }
                    drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(.34f),Color.White.copy(.22f),Color.Black.copy(.18f)),w*.81f,w*.88f),Offset(w*.81f,0f),androidx.compose.ui.geometry.Size(w*.07f,h))
                }
                5->for(i in -9..15)translate(i*.075f*w,0f){
                    val curve=Path().apply{moveTo(0f,h);cubicTo(0f,h*.48f,w*.56f,h*.64f,w*.6f,0f)}
                    drawPath(curve,Color.White.copy(.33f),style=Stroke(w*.003f))
                }
                else->repeat(4){i->
                    val path=Path().apply{
                        moveTo(0f,h*(.42f+i*.13f))
                        cubicTo(.46f*w,h*(.4f+i*.14f),.54f*w,h*(1.03f-i*.14f),w,h*(.84f-i*.11f))
                        lineTo(w,h);lineTo(0f,h);close()
                    }
                    drawPath(path,if(i%2==0)Color.White.copy(.24f) else Color.Black.copy(.17f))
                }
            }
            drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(.24f),Color.Transparent,Color.White.copy(.18f),Color.Black.copy(.19f),Color.Transparent),0f,w*.13f),
                size=androidx.compose.ui.geometry.Size(w*.13f,h))
            drawLine(Color.Black.copy(.18f),Offset(w*.095f,0f),Offset(w*.095f,h),w*.009f)
        }
        if(width>=56.dp&&b.cover==0)Text(b.name,Modifier.fillMaxWidth().padding(start=width*.14f,top=width*.20f,end=width*.08f),Color.White,
            fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center,
            fontSize=if(width>=110.dp)20.sp else 11.sp,lineHeight=if(width>=110.dp)24.sp else 13.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
    }
}

@Composable fun NotebookCard(b:Book,list:Boolean,open:()->Unit,action:(Int)->Unit){
    var menu by remember{mutableStateOf(false)}
    @Composable fun Caption(){
        Row(verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                Text(b.name,style=toolbarLabel,maxLines=2,overflow=TextOverflow.Ellipsis)
                Text(pages(b,s(if(b.pages.size==1)R.string.page else R.string.pages)),style=meta,color=colors.onSurfaceVariant)
                Text(date(b),maxLines=1,style=meta.copy(fontSize=12.sp),color=colors.onSurfaceVariant)
            }
            if(list&&b.favorite)IconLine(Glyph.Star,Color(0xffcc8300))
            Box{
                Action(Glyph.More,R.string.more){menu=true}
                if(menu)Popover({menu=false},252.dp){
                    fun send(id:Int){menu=false;action(id)}
                    if(b.trashed){
                        MenuItem(Glyph.Undo,R.string.restore){send(R.string.restore)}
                        MenuItem(Glyph.Copy,R.string.backup_export_book){send(R.string.backup_export_book)}
                        MenuItem(Glyph.Trash,R.string.forever,true){send(R.string.forever)}
                    }else{
                        MenuItem(Glyph.Pencil,R.string.rename){send(R.string.rename)}
                        MenuItem(Glyph.Copy,R.string.copy){send(R.string.copy)}
                        MenuItem(Glyph.Folder,R.string.move){send(R.string.move)}
                        MenuItem(Glyph.Copy,R.string.backup_export_book){send(R.string.backup_export_book)}
                        MenuItem(Glyph.Star,if(b.favorite)R.string.unstar else R.string.star){send(R.string.star)}
                        HorizontalDivider(color=colors.outlineVariant)
                        MenuItem(Glyph.Trash,R.string.remove,true){send(R.string.remove)}
                    }
                }
            }
        }
    }
    val mod=Modifier.clip(cardShape).clickable{if(b.trashed)menu=true else open()}.padding(6.dp)
    if(list)Row(mod,Arrangement.spacedBy(18.dp),Alignment.CenterVertically){
        Cover(b,60.dp);Caption()
    }else Column(mod,horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(gap)){
        Box(Modifier.fillMaxWidth(),Alignment.TopCenter){
            Cover(b,176.dp)
            if(b.favorite)Box(Modifier.align(Alignment.TopEnd).background(colors.surface,smallShape).padding(5.dp)){
                IconLine(Glyph.Star,Color(0xffca8000),18)
            }
        }
        Caption()
    }
}

@Composable fun ContinueCard(b:Book,open:()->Unit){
    val page=b.pages.indexOfFirst{it.id==b.lastPage}.coerceAtLeast(0)+1
    Column(Modifier.padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(gap)){
        Text(s(R.string.resume),style=heading)
        Row(Modifier.fillMaxWidth().glass(cardShape)
            .clickable(onClick=open).padding(20.dp,10.dp),Arrangement.spacedBy(20.dp),Alignment.CenterVertically){
            Cover(b,62.dp)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                Text(b.name,style=heading,maxLines=1,overflow=TextOverflow.Ellipsis)
                FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Text(s(R.string.page)+" $page / ${b.pages.size}",style=meta,color=colors.onSurfaceVariant)
                    Text(s(R.string.edited)+" · "+date(b),style=meta,color=colors.onSurfaceVariant)
                }
            }
            Box(Modifier.background(colors.surfaceVariant,CircleShape).padding(10.dp)){IconLine(Glyph.Next,size=18)}
        }
    }
}

@Composable fun EmptyWorkspace(message:Int){
    Column(Modifier.fillMaxWidth().padding(vertical=40.dp),horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(22.dp)){
        if(message==R.string.empty)Box(Modifier.size(160.dp,120.dp),Alignment.Center){
            Box(Modifier.offset((-24).dp).rotate(-13f)){Cover(Book("I",cover=1),86.dp)}
            Box(Modifier.offset(20.dp).rotate(9f)){Cover(Book("Folio"),90.dp)}
        }else IconLine(when(message){
            R.string.empty_trash->Glyph.Trash
            R.string.empty_search->Glyph.Search
            R.string.empty_stars->Glyph.Star
            else->Glyph.Folder
        },colors.onSurfaceVariant,36)
        Text(s(message),style=heading,textAlign=TextAlign.Center)
    }
}
