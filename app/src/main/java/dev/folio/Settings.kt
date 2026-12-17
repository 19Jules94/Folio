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


@Composable fun Settings(p:Prefs,save:(Prefs)->Unit,back:()->Unit){
    var licenses by rememberSaveable{mutableStateOf(false)}
    val pen=p.copy(tool=Tool.Ball)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Column(Modifier.widthIn(max=640.dp).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(gap)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Action(Glyph.Back,R.string.back,click=back)
                Text(s(R.string.settings),style=title)
            }
            Column(Modifier.fillMaxWidth().background(colors.surface,round).padding(18.dp),verticalArrangement=Arrangement.spacedBy(gap)){
                Text(s(R.string.theme),style=heading)
                Choices(listOf(s(R.string.system),s(R.string.light),s(R.string.dark)),p.theme){save(p.copy(theme=it))}
                @Composable fun Toggle(id:Int,value:Boolean,toggle:(Boolean)->Unit){
                    Row(Modifier.fillMaxWidth().clip(round).clickable{toggle(!value)},verticalAlignment=Alignment.CenterVertically){
                        Text(s(id),Modifier.weight(1f),style=label)
                        Switch(value,toggle,colors=SwitchDefaults.colors(checkedThumbColor=Color.White))
                    }
                }
                Text("Smart Ink",style=heading)
                Toggle(R.string.smart,p.smart){save(p.copy(smart=it))}
                Toggle(R.string.finger,p.finger){save(p.copy(finger=it))}
                Toggle(R.string.pressure,p.pressure){save(p.copy(pressure=it))}
                Text(s(R.string.paper),style=heading)
                PaperChoices(p.paper){save(p.copy(paper=it))}
            }
            Column(Modifier.fillMaxWidth().background(colors.surface,round).padding(18.dp),verticalArrangement=Arrangement.spacedBy(gap)){
                Text(s(R.string.defaults),style=heading)
                ColorPicker(pen){save(it.copy(tool=p.tool))}
                Text(s(R.string.width),style=label)
                WeightPicker(pen){save(it.copy(tool=p.tool))}
            }
            Text("Folio  ·  0.2.0",style=heading)
            Text(s(R.string.empty),style=meta)
            Pill(s(R.string.licenses)){licenses=true}
        }
    }
    if(licenses)Sheet(s(R.string.licenses),{licenses=false}){
        Text("AndroidX · Android Open Source Project\nKotlin · JetBrains\nApache License 2.0",style=label)
        val context=androidx.compose.ui.platform.LocalContext.current
        Text(remember{context.assets.open("Apache-2.0.txt").bufferedReader().use{it.readText()}},style=meta)
    }
}
@androidx.compose.ui.tooling.preview.Preview(widthDp=900,heightDp=760)
@Composable fun SettingsPreview()=Theme(true){Settings(Prefs(),{},{})}


