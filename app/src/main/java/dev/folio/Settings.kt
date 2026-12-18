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

import androidx.compose.ui.layout.onPlaced
import kotlinx.coroutines.launch
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState

@Composable private fun Group(id:Int,content:@Composable ColumnScope.()->Unit){
    Text(s(id),Modifier.padding(start=12.dp,top=14.dp),style=toolbarLabel,color=colors.onSurfaceVariant)
    Column(Modifier.fillMaxWidth().background(colors.surface.copy(.78f),cardShape).padding(horizontal=16.dp),content=content)
}
@Composable private fun SettingRow(id:Int,g:Glyph,value:String,click:()->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=56.dp).clip(round).clickable(onClick=click),
        Arrangement.spacedBy(12.dp),Alignment.CenterVertically){
        IconLine(g,colors.primary)
        Text(s(id),Modifier.weight(1f),style=settingsLabel)
        Text(value,style=secondaryText,color=colors.onSurfaceVariant)
        IconLine(Glyph.Next,colors.onSurfaceVariant,16)
    }
}
@Composable private fun ToggleRow(id:Int,g:Glyph,on:Boolean,change:(Boolean)->Unit){
    val track by animateColorAsState(if(on)actionBlue else colors.outline)
    val x by animateDpAsState(if(on)21.dp else 3.dp)
    Row(Modifier.fillMaxWidth().heightIn(min=56.dp).clip(round).toggleable(on,role=Role.Switch,onValueChange=change),
        Arrangement.spacedBy(12.dp),Alignment.CenterVertically){
        IconLine(g,colors.primary)
        Text(s(id),Modifier.weight(1f),style=settingsLabel)
        Box(Modifier.size(48.dp,30.dp).background(track,CircleShape),Alignment.CenterStart){
            Box(Modifier.offset{IntOffset(x.roundToPx(),0)}.size(24.dp).shadow(2.dp,CircleShape).background(Color.White))
        }
    }
}
@Composable private fun DividerLine()=HorizontalDivider(Modifier.padding(start=34.dp),color=colors.outlineVariant)

@Composable fun Settings(
    p:Prefs,save:(Prefs)->Unit,back:()->Unit,exportBackup:()->Unit={},importBackup:()->Unit={}
){
    val context=androidx.compose.ui.platform.LocalContext.current
    val version=remember(context){context.folioVersion()}
    var menu by rememberSaveable{mutableIntStateOf(0)}
    fun close(){menu=0}
    val prefsTool=p.defaultTool?:Tool.Ball
    val current=p.copy(tool=prefsTool)
    val sections=listOf(R.string.theme,R.string.writing,R.string.instruments,R.string.customize,R.string.gestures,R.string.documents,R.string.general,R.string.about)
    val icons=listOf(Glyph.Circle,Glyph.Ball,Glyph.Pen,Glyph.Bucket,Glyph.Lasso,Glyph.Panel,Glyph.Settings,Glyph.Books)
    var selected by rememberSaveable{mutableIntStateOf(0)}
    val scroll=rememberScrollState()
    val scope=rememberCoroutineScope()
    val positions=remember{mutableMapOf<Int,Int>()}
    @Composable fun Section(id:Int,content:@Composable ColumnScope.()->Unit){
        Column(Modifier.onPlaced{positions[id]=it.parentLayoutCoordinates?.localPositionOf(it,androidx.compose.ui.geometry.Offset.Zero)?.y?.toInt()?:0}){
            Group(id,content)
        }
    }
    androidx.compose.ui.window.Dialog(back,properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false)){
    BoxWithConstraints(Modifier.padding(20.dp).widthIn(max=828.dp).heightIn(max=704.dp).fillMaxSize().glass(RoundedCornerShape(34.dp))){
        GentleDim()
        Row{
            if(this@BoxWithConstraints.maxWidth>670.dp)Column(Modifier.width(214.dp).fillMaxHeight().background(colors.surfaceVariant.copy(.55f)).verticalScroll(rememberScrollState()).padding(12.dp)){
                Action(Glyph.Close,R.string.back,click=back)
                Spacer(Modifier.height(16.dp))
                sections.forEachIndexed{i,id-> Navigation(s(id),icons[i],selected==i){
                    selected=i
                    scope.launch{scroll.animateScrollTo(if(i==0)0 else (positions[id]?:0).coerceIn(0,scroll.maxValue))}
                }}
            }
            Column(Modifier.weight(1f).padding(horizontal=20.dp)){
            Row(Modifier.height(60.dp),verticalAlignment=Alignment.CenterVertically){
                if(this@BoxWithConstraints.maxWidth<=670.dp)Action(Glyph.Close,R.string.back,click=back)
                Text(s(R.string.settings),style=title)
            }
            Column(Modifier.verticalScroll(scroll).padding(bottom=20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Section(R.string.theme){
                Row(Modifier.fillMaxWidth().padding(vertical=10.dp),horizontalArrangement=Arrangement.Center){
                    Segments(listOf(s(R.string.system),s(R.string.light),s(R.string.dark)),p.theme){save(p.copy(theme=it))}
                }
            }
            Section(R.string.writing){
                ToggleRow(R.string.smart,Glyph.Scan,p.smart){save(p.copy(smart=it))}
                DividerLine()
                Text(s(R.string.pause_time)+"   "+p.delayMs+" ms",style=label)
                FolioSlider(p.delayMs.toFloat(),{save(p.copy(delayMs=it.toLong()))},valueRange=450f..650f)
                Text(s(R.string.smoothing)+"   "+(p.smoothing*100).toInt()+"%",style=label)
                FolioSlider(p.smoothing,{save(p.copy(smoothing=it))},valueRange=0f..1f)
                DividerLine()
                ToggleRow(R.string.pressure,Glyph.Pen,p.pressure){save(p.copy(pressure=it))}
            }
            Section(R.string.instruments){
                SettingRow(R.string.default_tool,Glyph.Ball,p.defaultTool?.let{s(toolNames[it.ordinal])}?:s(R.string.prev_tool)){menu=R.string.default_tool}
                DividerLine()
                SettingRow(R.string.details,Glyph.Settings,s(toolNames[prefsTool.ordinal])){menu=R.string.details}
                DividerLine()
                SettingRow(R.string.swatch,Glyph.Bucket,p.favorites.size.toString()){menu=R.string.swatch}
                DividerLine()
            }
            Section(R.string.customize){
                ToggleRow(R.string.dock_top,Glyph.Panel,p.dockTop){save(p.copy(dockTop=it))}
            }
            Section(R.string.gestures){
                ToggleRow(R.string.finger,Glyph.Pencil,p.finger){save(p.copy(finger=it))}
                DividerLine()
                ToggleRow(R.string.pull,Glyph.Plus,p.pull){save(p.copy(pull=it))}
            }
            Section(R.string.documents){
                SettingRow(R.string.paper,Glyph.ListRows,s(papers[p.paper])){menu=R.string.paper}
                DividerLine()
                Row(Modifier.padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                    Text(s(R.string.orientation),Modifier.weight(1f),style=label)
                    Segments(listOf(s(R.string.portrait),s(R.string.landscape)),if(p.defaultLandscape)1 else 0){save(p.copy(defaultLandscape=it==1))}
                }
            }
            Section(R.string.general){
                SettingRow(R.string.backup_export_library,Glyph.Copy,"",exportBackup)
                DividerLine()
                SettingRow(R.string.backup_import,Glyph.Folder,"",importBackup)
                DividerLine()
                SettingRow(R.string.licenses,Glyph.ListRows,""){menu=R.string.licenses}
            }
            Section(R.string.about){
                SettingRow(R.string.about,Glyph.Books,version){menu=R.string.about}
            }
            }
            }
            }
        }
    }
    when(menu){
        R.string.paper->Sheet(s(menu),::close){PaperChoices(p.paper){save(p.copy(paper=it));close()}}
        R.string.default_tool->Sheet(s(menu),::close){
            Navigation(s(R.string.prev_tool),Glyph.Clock,p.defaultTool==null){save(p.copy(defaultTool=null));close()}
            Tool.entries.take(4).forEach{t->Navigation(s(toolNames[t.ordinal]),tools[t.ordinal],p.defaultTool==t){
                save(p.copy(defaultTool=t));close()
            }}
        }
        R.string.details->Sheet(s(toolNames[prefsTool.ordinal]),::close){
            ColorPicker(current){save(it.copy(tool=p.tool))}
            WeightPicker(current){save(it.copy(tool=p.tool))}
            Pill(s(R.string.save),true,click=::close)
        }
        R.string.swatch->Sheet(s(menu),::close){
            fun toggle(c:Int){
                val next=if(c in p.favorites)p.favorites-c else (listOf(c)+p.favorites).take(4)
                save(p.copy(favorites=next))
            }
            FlowRow{
                (palette+p.recent+p.favorites).distinct().forEach{c->
                    Swatches(listOf(Color(c)),if(c in p.favorites)0 else -1){toggle(c)}
                }
            }
            Pill(s(R.string.custom)){menu=R.string.custom}
            Pill(s(R.string.save),true,click=::close)
        }
        R.string.custom->Sheet(s(menu),::close){
            ColorPicker(current){choice->save(p.copy(favorites=(listOf(choice.current)+p.favorites).distinct().take(4)));menu=R.string.swatch}
        }
        R.string.about->Sheet(s(menu),::close){Brand();Text(s(R.string.tagline));Text("Folio  ·  $version",style=meta)}
        R.string.licenses->Sheet(s(menu),::close){
            Text("AndroidX · Android Open Source Project\nKotlin · JetBrains\nApache License 2.0",style=label)
            val license by produceState(""){
                value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){
                    listOf("Inter-OFL.txt","Apache-2.0.txt").joinToString("\n"){name->context.assets.open(name).bufferedReader().use{it.readText()}}
                }
            }
            Text(license,style=meta)
        }
    }
}
@androidx.compose.ui.tooling.preview.Preview(widthDp=900,heightDp=760)
@Composable fun SettingsPreview()=Theme(true){Settings(Prefs(),{},{})}
