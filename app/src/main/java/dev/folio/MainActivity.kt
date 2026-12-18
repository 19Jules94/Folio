package dev.folio

import android.os.Bundle
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.*
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : androidx.activity.ComponentActivity(){
    override fun onStop(){
        // The IO writer outlives the activity. Wake a blocked retry without waiting on the UI.
        val store=Store.get(applicationContext)
        if(store.failed.value)store.retrySave()
        super.onStop()
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent{
            val vm=viewModel { Desk(Store.get(applicationContext)) }
            val transfer=viewModel { BackupTransfer(application,vm.store) }
            val importBackup=backupPicker(transfer)
            val lib by vm.store.state.collectAsState()
            val error by vm.store.failed.collectAsState()
            val readError by vm.store.readError.collectAsState()
            var id by rememberSaveable{mutableStateOf<String?>(null)}
            var settings by rememberSaveable{mutableStateOf(false)}
            val b=lib?.books?.find{it.id==id}
            BackHandler(settings||b!=null){if(settings)settings=false else id=null}
            val dark=when(lib?.prefs?.theme){1->false;2->true;else->isSystemInDarkTheme()}
            LaunchedEffect(dark){
                androidx.core.view.WindowCompat.getInsetsController(window,window.decorView).apply{
                    isAppearanceLightStatusBars=!dark
                    isAppearanceLightNavigationBars=!dark
                }
            }
            Theme(dark){
                Column(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()){
                    if((error||readError)&&b==null) Text(s(if(lib==null)R.string.loaderror else R.string.error),Modifier.padding(12.dp))
                    lib?.let{data->
                        val enter=remember(id){Animatable(.65f)}
                        LaunchedEffect(id){enter.animateTo(1f,tween(220))}
                        Box(Modifier.weight(1f).fillMaxWidth().graphicsLayer{alpha=enter.value}){
                        if(b!=null) Editor(b,data.prefs,vm){id=null}
                        else LibraryScreen(data,vm,{key->
                            data.prefs.defaultTool?.let{vm.preferences(data.prefs.copy(tool=it,mode=Mode.Ink))}
                            id=key
                        },{settings=true},transfer::prepare)
                        }
                        if(settings)Settings(data.prefs,vm::preferences,{settings=false},
                            exportBackup={transfer.prepare(null)},importBackup=importBackup)
                    }
                }
                BackupDialog(transfer)
            }
        }
    }
}
