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

val covers=listOf(0xff365982,0xff285139,0xffe6c499,0xffdb8164,0xff323441,0xff8871b5,0xff7ca9d8,0xffeee5d3).map{Color(it)}
val papers=listOf(R.string.white,R.string.cream,R.string.ruled,R.string.grid,R.string.dots,R.string.cornell,R.string.diagram,R.string.millimeter)
@Composable fun PaperChoices(index:Int,onPick:(Int)->Unit){
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
        papers.forEachIndexed{i,id->
            val sample=remember(i){Book("F",pages=listOf(Page(i)))}
            Column(Modifier.width(90.dp).clip(round).background(if(index==i)colors.primaryContainer else Color.Transparent)
                .selectableRow(index==i){onPick(i)}.padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally){
                PreviewPage(sample,sample.pages.first(),Modifier.width(48.dp),true)
                Text(s(id),Modifier.padding(top=6.dp),style=meta,color=if(index==i)colors.primary else colors.onSurface,
                    fontWeight=if(index==i)FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable private fun FolderIcon(index:Int){
    val tint=listOf(0xff4caff5,0xfffd7362,0xffffbf38,0xff916bdd)[index%4]
    val path=remember{androidx.compose.ui.graphics.vector.PathParser().parsePathString(Glyph.Folder.path).toPath()}
    Canvas(Modifier.size(25.dp)){
        scale(size.width/24f,pivot=Offset.Zero){ drawPath(path,Brush.verticalGradient(listOf(lerp(Color(tint),Color.White,.45f),Color(tint)),4f,20f)) }
    }
}

@Composable fun Navigation(text:String,g:Glyph,chosen:Boolean=false,folderColor:Int=0,click:()->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clip(round)
        .background(if(chosen)colors.primary.copy(.12f) else Color.Transparent)
        .selectableRow(chosen,click).padding(horizontal=14.dp),Arrangement.spacedBy(gap),Alignment.CenterVertically){
        if(g==Glyph.Folder)FolderIcon(folderColor) else IconLine(g,if(chosen)colors.primary else colors.onSurface)
        Text(text,style=if(chosen) heading.copy(fontSize=15.sp) else label,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
fun Modifier.selectableRow(chosen:Boolean,click:()->Unit)=semantics{selected=chosen}.clickable(onClick=click)

@Composable fun LibraryScreen(lib:Library,vm:Desk,open:(String)->Unit,settings:()->Unit,export:(Book)->Unit={}){
    val p=lib.prefs
    var section by rememberSaveable{mutableIntStateOf(0)}
    var folder by rememberSaveable{mutableStateOf<String?>(null)}
    var query by rememberSaveable{mutableStateOf("")}
    var dialog by rememberSaveable{mutableIntStateOf(0)}
    var target by rememberSaveable{mutableStateOf<String?>(null)}
    val book=lib.books.find{it.id==target}
    val sections=listOf(R.string.workspace,R.string.recent,R.string.stars,R.string.trash)
    val last=lib.books.filter{!it.trashed&&it.opened>0}.maxByOrNull{it.opened}
    val home=section==0&&folder==null
    val selectedFolder=lib.folders.find{it.id==folder}
    val books=lib.books.filter{it.trashed==(section==3)&&it.name.contains(query.trim(),true)&&(section!=2||it.favorite)&&(folder==null||it.folder==folder)}
        .let{if(p.byName&&section!=1)it.sortedBy{b->b.name.lowercase()} else it.sortedByDescending{b->if(section==1)maxOf(b.opened,b.changed) else b.changed}}
        .let{if(section==1)it.take(12) else it}
    val dark=colors.background.luminance()<.5f
    BoxWithConstraints(Modifier.fillMaxSize().background(if(dark)Brush.linearGradient(listOf(colors.background,colors.surfaceContainer)) else Brush.linearGradient(listOf(Color(0xffe5e9f6),Color(0xfffafafe),Color(0xffe9eaf6))))){
        val showFolders=maxWidth in 1200.dp..1490.dp&&home&&query.isBlank()&&!p.list&&lib.folders.isNotEmpty()&&books.size>=4
        val compact=maxWidth<740.dp
        val slim=maxWidth<960.dp
        var side by remember(compact){mutableStateOf(!compact)}
        fun navigate(i:Int,f:String?=null){section=i;folder=f;query="";if(compact)side=false}
        @Composable fun Sidebar(){
            Column(Modifier.width(if(slim)206.dp else 246.dp).fillMaxHeight().background(colors.surface.copy(if(compact).99f else .38f),RoundedCornerShape(topEnd=20.dp,bottomEnd=20.dp)).padding(14.dp)){
                Row(Modifier.padding(10.dp,18.dp),verticalAlignment=Alignment.CenterVertically){
                    Brand();Spacer(Modifier.weight(1f));Action(Glyph.Panel,R.string.menu){side=false}
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())){
                    sections.forEachIndexed{i,id-> Navigation(s(id),listOf(Glyph.Home,Glyph.Clock,Glyph.Star,Glyph.Trash)[i],section==i&&folder==null){navigate(i)}}
                    HorizontalDivider(Modifier.padding(vertical=16.dp),color=colors.outlineVariant)
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text(s(R.string.folders),Modifier.weight(1f).padding(start=12.dp),style=meta,color=colors.onSurfaceVariant)
                        Action(Glyph.Plus,R.string.folder){dialog=R.string.folder}
                    }
                    lib.folders.forEachIndexed{i,f->Navigation(f.name,Glyph.Folder,folder==f.id,i){navigate(0,f.id)}}
                }
                Navigation(s(R.string.settings),Glyph.Settings,click=settings)
            }
        }
        Row {
            androidx.compose.animation.AnimatedVisibility(side&&!compact){Sidebar()}
            Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal=if(slim)20.dp else 36.dp)){
                Row(Modifier.padding(top=Space.inset),verticalAlignment=Alignment.CenterVertically){
                    if(!side)Action(Glyph.Panel,R.string.menu){side=true}
                    Text(selectedFolder?.name?:s(sections[section]),Modifier.weight(1f),
                        style=if(slim)title.copy(fontSize=26.sp) else display,maxLines=2,overflow=TextOverflow.Ellipsis)
                    if(section!=3)Pill("+  "+s(R.string.new_label),true){dialog=R.string.create}
                }
                if(home)Text(s(R.string.tagline),style=bodyText,color=colors.onSurfaceVariant)
                Row(Modifier.padding(vertical=16.dp),Arrangement.spacedBy(12.dp),Alignment.CenterVertically){
                    Row(Modifier.weight(1f).glass(CircleShape).padding(horizontal=14.dp),
                        verticalAlignment=Alignment.CenterVertically){
                        IconLine(Glyph.Search,colors.onSurfaceVariant)
                        Box(Modifier.weight(1f)){Field(query,s(R.string.search),Color.Transparent){query=it}}
                    }
                    Row(Modifier.glass(CircleShape).padding(3.dp)){
                        Action(Glyph.Grid,R.string.grid_view,!p.list){vm.preferences(p.copy(list=false))}
                        Action(Glyph.ListRows,R.string.list_view,p.list){vm.preferences(p.copy(list=true))}
                    }
                }
                LazyVerticalGrid(if(showFolders)GridCells.Fixed(5) else if(p.list)GridCells.Fixed(1) else GridCells.Adaptive(if(slim)144.dp else 164.dp),
                    horizontalArrangement=Arrangement.spacedBy(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp),
                    contentPadding=PaddingValues(bottom=32.dp)){
                    if(home&&query.isBlank()&&last!=null)item(span={GridItemSpan(maxLineSpan)}){
                        ContinueCard(last){open(last.id)}
                    }
                    item(span={GridItemSpan(maxLineSpan)}){
                        Row(verticalAlignment=Alignment.CenterVertically){
                            Text(s(R.string.books),Modifier.weight(1f),style=heading)
                            if(section!=1)Box{
                                Row(Modifier.clip(round).clickable{dialog=R.string.sort},verticalAlignment=Alignment.CenterVertically){
                                    Text(s(if(p.byName)R.string.name else R.string.date),style=meta,color=colors.onSurfaceVariant)
                                    Action(Glyph.Sort,R.string.sort){dialog=R.string.sort}
                                }
                                if(dialog==R.string.sort)Popover({dialog=0},236.dp){
                                    Navigation(s(R.string.date),Glyph.Clock,!p.byName){vm.preferences(p.copy(byName=false));dialog=0}
                                    Navigation(s(R.string.name),Glyph.ListRows,p.byName){vm.preferences(p.copy(byName=true));dialog=0}
                                }
                            }
                        }
                    }
                    if(books.isEmpty())item(span={GridItemSpan(maxLineSpan)}){
                        EmptyWorkspace(when{
                            query.isNotBlank()->R.string.empty_search
                            section==3->R.string.empty_trash
                            section==2->R.string.empty_stars
                            folder!=null->R.string.empty_folder
                            else->R.string.empty
                        })
                    }
                    val grid:List<Book?> = if(showFolders)books.take(4)+listOf(null)+books.drop(4) else books
                    items(grid,key={it?.id?:"folder_summary"}){b->
                        if(b==null){
                            Column(Modifier.padding(top=6.dp).glass(cardShape).padding(10.dp)){
                                Text(s(R.string.folders),Modifier.padding(6.dp),style=label)
                                lib.folders.take(4).forEachIndexed{i,f->
                                    val count=lib.books.count{!it.trashed&&it.folder==f.id}
                                    Row(Modifier.fillMaxWidth().heightIn(min=50.dp).clip(smallShape).clickable{navigate(0,f.id)}.padding(4.dp),
                                        Arrangement.spacedBy(7.dp),Alignment.CenterVertically){
                                        FolderIcon(i)
                                        Column(Modifier.weight(1f)){
                                            Text(f.name,style=toolbarLabel,maxLines=1,overflow=TextOverflow.Ellipsis)
                                            Text(count.toString(),style=meta,color=colors.onSurfaceVariant)
                                        }
                                        IconLine(Glyph.Next,size=14)
                                    }
                                    if(i<minOf(3,lib.folders.lastIndex))HorizontalDivider(color=colors.outlineVariant)
                                }
                            }
                            return@items
                        }
                        NotebookCard(b,p.list,{open(b.id)}){action->
                            target=b.id
                            when(action){
                                R.string.restore,R.string.remove->vm.trash(b)
                                R.string.star->vm.put(b.copy(favorite=!b.favorite))
                                R.string.copy->vm.duplicate(b)
                                R.string.backup_export_book->export(b)
                                else->dialog=action
                            }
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
        R.string.folder,R.string.rename->Sheet(s(dialog),::close){
            var name by rememberSaveable{mutableStateOf(if(dialog==R.string.folder)"" else book!!.name)}
            Field(name,s(R.string.name)){name=it}
            Pill(s(R.string.save),true,valid(name)){if(dialog==R.string.folder)vm.folder(name)else vm.put(book!!.copy(name=name.trim()));close()}
        }
        R.string.move->Sheet(s(dialog),::close){Folders(lib,book!!.folder){vm.put(book.copy(folder=it));close()}}
        R.string.forever->Confirm(::close){vm.delete(book!!);close()}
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
    var landscape by rememberSaveable{mutableStateOf(lib.prefs.defaultLandscape)}
    var paper by rememberSaveable{mutableIntStateOf(lib.prefs.paper)}
    val b=Book(if(valid(name))name.trim() else "Folio",folder,cover,format,landscape,listOf(Page(paper)))
    androidx.compose.ui.window.Dialog(close,properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false)){
        BoxWithConstraints(Modifier.imePadding().padding(16.dp).widthIn(max=788.dp).fillMaxWidth().glass().background(colors.surface)){
            GentleDim()
            val wide=maxWidth>=724.dp
            val focus=androidx.compose.ui.platform.LocalFocusManager.current
            Row(Modifier.height(IntrinsicSize.Min)){
                if(wide)Column(Modifier.width(252.dp).fillMaxHeight().background(colors.surfaceContainer)
                    .verticalScroll(rememberScrollState()).padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,
                    verticalArrangement=Arrangement.spacedBy(18.dp)){
                    Cover(b,168.dp)
                    Text(b.name,style=heading,maxLines=2)
                    PreviewPage(b,b.pages.first(),Modifier.width(if(landscape)186.dp else 134.dp))
                    Text(listOf("A4","A5","Letter")[format]+" · "+s(papers[paper]),style=meta)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(22.dp),
                    verticalArrangement=Arrangement.spacedBy(12.dp)){
                    Text(s(R.string.create),style=title.copy(fontSize=24.sp))
                    Field(name,s(R.string.name)){name=it}
                    if(!wide)Row(Modifier.fillMaxWidth(),Arrangement.SpaceEvenly,Alignment.CenterVertically){
                        Cover(b,78.dp)
                        PreviewPage(b,b.pages.first(),Modifier.width(if(landscape)144.dp else 78.dp))
                    }
                    Text(s(R.string.cover),style=toolbarLabel)
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        val desc=s(R.string.color)
                        covers.indices.forEach{i->
                            Box(Modifier.clip(smallShape).semantics{contentDescription="$desc ${i+1}"}
                                .selectableRow(cover==i){focus.clearFocus();cover=i}
                                .border(2.dp,if(i==cover)brand else Color.Transparent,smallShape).padding(5.dp)){
                                Cover(b.copy(cover=i),42.dp)
                                if(cover==i)Box(Modifier.align(Alignment.BottomEnd).background(actionBlue,CircleShape)){
                                    IconLine(Glyph.Check,Color.White,16)
                                }
                            }
                        }
                    }
                    if(lib.folders.isNotEmpty())Folders(lib,folder){folder=it}
                    Text(s(R.string.format),style=toolbarLabel)
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        Segments(listOf("A4","A5","Letter"),format){focus.clearFocus();format=it}
                        Segments(listOf(s(R.string.portrait),s(R.string.landscape)),if(landscape)1 else 0){landscape=it==1}
                    }
                    PaperChoices(paper){focus.clearFocus();paper=it}
                    Row(Modifier.fillMaxWidth(),Arrangement.spacedBy(gap,Alignment.End)){
                        Pill(s(R.string.cancel),click=close);Pill(s(R.string.start),true,valid(name)){save(b)}
                    }
                }
            }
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
