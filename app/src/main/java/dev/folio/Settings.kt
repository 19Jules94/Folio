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

import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState

@Composable private fun Group(id:Int,content:@Composable ColumnScope.()->Unit){
    Text(s(id),Modifier.padding(start=12.dp,top=14.dp),style=toolbarLabel,color=colors.onSurfaceVariant)
    Column(Modifier.fillMaxWidth().background(colors.surface,cardShape).padding(horizontal=16.dp),content=content)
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

@Composable fun Settings(p:Prefs,save:(Prefs)->Unit,back:()->Unit){
    var menu by rememberSaveable{mutableIntStateOf(0)}
    fun close(){menu=0}
    val prefsTool=p.defaultTool?:Tool.Ball
    val current=p.copy(tool=prefsTool)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Column(Modifier.widthIn(max=680.dp).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Action(Glyph.Back,R.string.back,click=back)
                Text(s(R.string.settings),style=title)
            }
            Group(R.string.theme){
                Row(Modifier.fillMaxWidth().padding(vertical=10.dp),horizontalArrangement=Arrangement.Center){
                    Segments(listOf(s(R.string.system),s(R.string.light),s(R.string.dark)),p.theme){save(p.copy(theme=it))}
                }
            }
            Group(R.string.writing){
                ToggleRow(R.string.smart,Glyph.Scan,p.smart){save(p.copy(smart=it))}
                DividerLine()
                ToggleRow(R.string.finger,Glyph.Pencil,p.finger){save(p.copy(finger=it))}
                DividerLine()
                ToggleRow(R.string.pressure,Glyph.Pen,p.pressure){save(p.copy(pressure=it))}
            }
            Group(R.string.customize){
                SettingRow(R.string.paper,Glyph.ListRows,s(papers[p.paper])){menu=R.string.paper}
                DividerLine()
                SettingRow(R.string.default_tool,Glyph.Ball,p.defaultTool?.let{s(toolNames[it.ordinal])}?:s(R.string.prev_tool)){menu=R.string.default_tool}
                DividerLine()
                SettingRow(R.string.details,Glyph.Settings,s(toolNames[prefsTool.ordinal])){menu=R.string.details}
                DividerLine()
                SettingRow(R.string.swatch,Glyph.Bucket,p.favorites.size.toString()){menu=R.string.swatch}
                DividerLine()
                ToggleRow(R.string.dock_top,Glyph.Panel,p.dockTop){save(p.copy(dockTop=it))}
            }
            Group(R.string.general){
                SettingRow(R.string.about,Glyph.Books,"0.2.1"){menu=R.string.about}
                DividerLine()
                SettingRow(R.string.licenses,Glyph.ListRows,""){menu=R.string.licenses}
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
        R.string.about->Sheet(s(menu),::close){Brand();Text(s(R.string.tagline));Text("Folio  ·  0.2.1",style=meta)}
        R.string.licenses->Sheet(s(menu),::close){
            Text("AndroidX · Android Open Source Project\nKotlin · JetBrains\nApache License 2.0",style=label)
            val context=androidx.compose.ui.platform.LocalContext.current
            val license by produceState(""){
                value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){
                    context.assets.open("Apache-2.0.txt").bufferedReader().use{it.readText()}
                }
            }
            Text(license,style=meta)
        }
    }
}
@androidx.compose.ui.tooling.preview.Preview(widthDp=900,heightDp=760)
@Composable fun SettingsPreview()=Theme(true){Settings(Prefs(),{},{})}


