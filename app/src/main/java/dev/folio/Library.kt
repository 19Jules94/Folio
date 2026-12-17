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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.geometry.Offset
import java.text.DateFormat

val covers=listOf(0xff506e89,0xff658273,0xffb59469,0xffb56550,0xff414650,0xff82749f).map{Color(it)}
val papers=listOf(R.string.white,R.string.cream,R.string.ruled,R.string.grid,R.string.dots)
@Composable fun PaperChoices(index:Int,onPick:(Int)->Unit)=Choices(papers.map{s(it)},index,onPick)

@Composable fun Cover(b:Book,width:Dp){
    val shape=RoundedCornerShape(4.dp,11.dp,11.dp,4.dp)
    Box(Modifier.width(width).aspectRatio(.76f).shadow(4.dp,shape).background(covers[b.cover],shape).clip(shape)){
        Canvas(Modifier.matchParentSize()){
            val w=size.width
            val h=size.height
            drawLine(Color.Black.copy(.14f),Offset(w*.06f,0f),Offset(w*.06f,h),w*.014f)
            drawLine(Color.White.copy(.24f),Offset(w*.072f,0f),Offset(w*.072f,h),w*.007f)
            drawLine(Color.Black.copy(.23f),Offset(w*.88f,0f),Offset(w*.88f,h),w*.045f)
            repeat(5){drawCircle(Color.White.copy(.13f),w*(.25f+it*.07f),Offset(w*.29f,h*.99f),style=Stroke(w*.006f))}
        }
        if(width>100.dp)Text(b.name,Modifier.padding(start=22.dp,top=30.dp,end=28.dp),Color.White,
            fontFamily=FontFamily.Serif,fontSize=19.sp,lineHeight=22.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
    }
}
@Composable fun Navigation(text:String,g:Glyph,chosen:Boolean=false,click:()->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(round)
        .background(if(chosen)colors.primary.copy(.12f) else Color.Transparent)
        .selectableRow(chosen,click).padding(horizontal=14.dp),Arrangement.spacedBy(gap),Alignment.CenterVertically){
        IconLine(g,colors.primary)
        Text(text,style=if(chosen) heading.copy(fontSize=15.sp) else label,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
fun Modifier.selectableRow(chosen:Boolean,click:()->Unit)=semantics{selected=chosen}.clickable(onClick=click)

@Composable fun LibraryScreen(lib:Library,vm:Desk,open:(String)->Unit,settings:()->Unit){
    val p=lib.prefs
    var section by rememberSaveable{mutableIntStateOf(0)}
    var folder by rememberSaveable{mutableStateOf<String?>(null)}
    var query by rememberSaveable{mutableStateOf("")}
    var dialog by rememberSaveable{mutableIntStateOf(0)}
    var target by rememberSaveable{mutableStateOf<String?>(null)}
    val book=lib.books.find{it.id==target}
    val sections=listOf(R.string.books,R.string.recent,R.string.stars)
    val selectedFolder=lib.folders.find{it.id==folder}
    val books=lib.books.filter{it.name.contains(query.trim(),true)&&(section!=2||it.favorite)&&(folder==null||it.folder==folder)}
        .let{if(p.byName&&section!=1)it.sortedBy{b->b.name.lowercase()} else it.sortedByDescending(Book::changed)}
        .let{if(section==1)it.take(12) else it}
    BoxWithConstraints(Modifier.fillMaxSize()){
        val compact=maxWidth<840.dp
        var side by remember(compact){mutableStateOf(!compact)}
        fun navigate(i:Int,f:String?=null){section=i;folder=f;query="";if(compact)side=false}
        @Composable fun Sidebar(){
            Column(Modifier.width(240.dp).fillMaxHeight().background(colors.surfaceVariant).padding(16.dp)){
                Row(Modifier.padding(10.dp,18.dp),verticalAlignment=Alignment.CenterVertically){
                    Image(painterResource(R.drawable.mark),null,Modifier.size(36.dp).background(Color(0xff1469ea),RoundedCornerShape(10.dp)))
                    Text("Folio",Modifier.padding(start=10.dp),style=title.copy(fontSize=26.sp))
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())){
                    sections.forEachIndexed{i,id-> Navigation(s(id),listOf(Glyph.Books,Glyph.Clock,Glyph.Star)[i],section==i&&folder==null){navigate(i)}}
                    HorizontalDivider(Modifier.padding(vertical=16.dp),color=colors.outlineVariant)
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text(s(R.string.folders),Modifier.weight(1f).padding(start=12.dp),style=meta,color=colors.onSurfaceVariant)
                        Action(Glyph.Plus,R.string.folder){dialog=R.string.folder}
                    }
                    lib.folders.forEach{Navigation(it.name,Glyph.Folder,folder==it.id){navigate(0,it.id)}}
                }
                Navigation(s(R.string.settings),Glyph.Settings,click=settings)
            }
        }
        Row {
            if(side&&!compact)Sidebar()
            Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal=if(compact)16.dp else 36.dp)){
                Row(Modifier.padding(vertical=16.dp),verticalAlignment=Alignment.CenterVertically){
                    Action(Glyph.Panel,R.string.menu){side=!side}
                    Spacer(Modifier.weight(1f))
                    if(section!=1) Action(Glyph.Sort,R.string.sort){dialog=R.string.sort}
                    Action(if(p.list)Glyph.Grid else Glyph.ListRows,R.string.view){vm.preferences(p.copy(list=!p.list))}
                    Pill("+  "+s(R.string.create),true){dialog=R.string.create}
                }
                Text(selectedFolder?.name?:s(sections[section]),style=title,maxLines=1,overflow=TextOverflow.Ellipsis)
                Row(Modifier.padding(vertical=18.dp).widthIn(max=420.dp).background(colors.surface,round).padding(start=14.dp),
                    verticalAlignment=Alignment.CenterVertically){
                    IconLine(Glyph.Search,colors.onSurfaceVariant)
                    Box(Modifier.weight(1f)){Field(query,s(R.string.search),colors.surface){query=it}}
                }
                if(books.isEmpty())Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical=36.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(20.dp)){
                    Box(Modifier.size(148.dp,132.dp),Alignment.Center){
                        Box(Modifier.offset((-21).dp).rotate(-13f)){Cover(Book("F",cover=1),85.dp)}
                        Box(Modifier.offset(16.dp).rotate(9f)){Cover(Book("Folio"),90.dp);Image(painterResource(R.drawable.mark),null,Modifier.padding(22.dp).size(42.dp))}
                    }
                    Text(s(if(lib.books.isEmpty())R.string.empty else R.string.none),style=heading)
                    Pill(s(R.string.create),true){dialog=R.string.create}
                }
                else LazyVerticalGrid(if(p.list)GridCells.Fixed(1) else GridCells.Adaptive(166.dp),
                    horizontalArrangement=Arrangement.spacedBy(16.dp),verticalArrangement=Arrangement.spacedBy(if(p.list)4.dp else 24.dp)){
                    items(books,key={it.id}){b->
                        @Composable fun Caption(){
                            Row(verticalAlignment=Alignment.CenterVertically){
                                Column(Modifier.weight(1f)){
                                    Row(verticalAlignment=Alignment.CenterVertically){
                                        if(b.favorite) IconLine(Glyph.Star,colors.primary,16)
                                        Text(b.name,style=label,maxLines=1,overflow=TextOverflow.Ellipsis)
                                    }
                                    Text("${b.pages.size} "+s(if(b.pages.size==1)R.string.page else R.string.pages).lowercase()+" · "+
                                        DateFormat.getDateInstance(DateFormat.SHORT).format(java.util.Date(b.changed)),style=meta,color=colors.onSurfaceVariant)
                                }
                                Action(Glyph.More,R.string.more){target=b.id;dialog=R.string.more}
                            }
                        }
                        val mod=Modifier.clip(round).clickable{open(b.id)}.padding(10.dp)
                        if(p.list)Row(mod.background(colors.surface,round).padding(10.dp),Arrangement.spacedBy(18.dp),Alignment.CenterVertically){
                            Cover(b,50.dp);Caption()
                        } else Column(mod,horizontalAlignment=Alignment.CenterHorizontally){
                            Cover(b,146.dp);Spacer(Modifier.height(gap));Caption()
                        }
                    }
                }
            }
        }
        if(side&&compact){
            Box(Modifier.fillMaxSize().background(Color.Black.copy(.25f)).clickable{side=false})
            Sidebar()
            androidx.activity.compose.BackHandler{side=false}
        }
    }
    fun close(){dialog=0}
    when(dialog){
        R.string.create->Create(lib,folder,::close){vm.put(it);close();open(it.id)}
        R.string.sort->Sheet(s(dialog),::close){
            Choices(listOf(s(R.string.date),s(R.string.name)),if(p.byName)1 else 0){vm.preferences(p.copy(byName=it==1));close()}
        }
        R.string.folder,R.string.rename->Sheet(s(dialog),::close){
            var name by rememberSaveable{mutableStateOf(if(dialog==R.string.folder)"" else book!!.name)}
            Field(name,s(R.string.name)){name=it}
            Pill(s(R.string.save),true,valid(name)){if(dialog==R.string.folder)vm.folder(name)else vm.put(book!!.copy(name=name.trim()));close()}
        }
        R.string.move->Sheet(s(dialog),::close){Folders(lib,book!!.folder){vm.put(book.copy(folder=it));close()}}
        R.string.remove->Confirm(::close){vm.delete(book!!);close()}
        R.string.more->Sheet(book!!.name,::close){
            Navigation(s(if(book.favorite)R.string.unstar else R.string.star),Glyph.Star){vm.put(book.copy(favorite=!book.favorite));close()}
            Navigation(s(R.string.rename),Glyph.Pencil){dialog=R.string.rename}
            Navigation(s(R.string.copy),Glyph.Panel){vm.put(book.duplicate());close()}
            Navigation(s(R.string.move),Glyph.Folder){dialog=R.string.move}
            Navigation(s(R.string.remove),Glyph.Erase){dialog=R.string.remove}
        }
    }
}
@Composable fun Confirm(close:()->Unit,remove:()->Unit)=Sheet(s(R.string.confirm),close){
    Row(horizontalArrangement=Arrangement.spacedBy(gap)){
        Pill(s(R.string.cancel),click=close);Pill(s(R.string.remove),true,click=remove)
    }
}
@Composable fun Folders(lib:Library,id:String?,choose:(String?)->Unit){
    Choices(listOf(s(R.string.root))+lib.folders.map{it.name},lib.folders.indexOfFirst{it.id==id}+1){choose(lib.folders.getOrNull(it-1)?.id)}
}
@Composable fun Create(lib:Library,initial:String?,close:()->Unit,save:(Book)->Unit){
    var name by rememberSaveable{mutableStateOf("")}
    var folder by rememberSaveable{mutableStateOf(initial)}
    var cover by rememberSaveable{mutableIntStateOf(0)}
    var format by rememberSaveable{mutableIntStateOf(0)}
    var landscape by rememberSaveable{mutableStateOf(false)}
    var paper by rememberSaveable{mutableIntStateOf(lib.prefs.paper)}
    val b=Book(if(valid(name))name.trim() else "Folio",folder,cover,format,landscape,listOf(Page(paper)))
    Sheet(s(R.string.create),close){
        val focus=androidx.compose.ui.platform.LocalFocusManager.current
        Field(name,s(R.string.name)){name=it}
        Row(Modifier.fillMaxWidth(),Arrangement.SpaceEvenly,Alignment.CenterVertically){
            Cover(b,78.dp)
            PreviewPage(b,b.pages.first(),Modifier.width(if(landscape)144.dp else 78.dp))
        }
        Text(s(R.string.cover),style=label)
        Swatches(covers,cover){focus.clearFocus();cover=it}
        if(lib.folders.isNotEmpty())Folders(lib,folder){folder=it}
        Text(s(R.string.format),style=label)
        Choices(listOf("A4","A5","Letter"),format){focus.clearFocus();format=it}
        Choices(listOf(s(R.string.portrait),s(R.string.landscape)),if(landscape)1 else 0){landscape=it==1}
        PaperChoices(paper){focus.clearFocus();paper=it}
        Row(horizontalArrangement=Arrangement.spacedBy(gap)){
            Pill(s(R.string.cancel),click=close);Pill(s(R.string.start),true,valid(name)){save(b)}
        }
    }
}
@Composable fun Swatches(items:List<Color>,index:Int,pick:(Int)->Unit){
    val desc=s(R.string.color)
    FlowRow{
        items.forEachIndexed{i,c->
            Box(Modifier.size(48.dp).clip(CircleShape).semantics{contentDescription="$desc ${i+1}"}
                .selectableRow(i==index){pick(i)}.padding(7.dp).background(c,CircleShape).border(1.dp,Color.Gray.copy(.3f),CircleShape),Alignment.Center){
                if(i==index)IconLine(Glyph.Check,if(c.luminance()>.42f) Color.Black else Color.White)
            }
        }
    }
}
@Preview(widthDp=1040,heightDp=740)
@Composable fun CreatePreview()=Theme(false){Create(Library(),null,{},{})}


