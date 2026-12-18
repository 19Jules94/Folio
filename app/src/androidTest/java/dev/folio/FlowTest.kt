package dev.folio

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.room.Room
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.*
import org.junit.Assert.*
import java.io.File

class FlowTest{
    val ui=createAndroidComposeRule<MainActivity>()
    private val isolation=object:org.junit.rules.ExternalResource(){
        private lateinit var db:FolioDb
        override fun before(){
            db=Room.inMemoryDatabaseBuilder(inst.targetContext,FolioDb::class.java).build()
            Store.useForTest(Store(Archive(db.blocks())))
        }
        override fun after(){
            Store.useForTest(null)
            db.close()
        }
    }
    @get:Rule val rules:org.junit.rules.RuleChain=org.junit.rules.RuleChain.outerRule(isolation).around(ui)
    private val inst get()=InstrumentationRegistry.getInstrumentation()
    private fun text(id:Int)=ui.onNodeWithText(inst.targetContext.getString(id))
    private fun button(id:Int)=ui.onNodeWithContentDescription(inst.targetContext.getString(id))
    private fun capture(name:String){
        ui.waitForIdle()
        Thread.sleep(700)
        File(inst.targetContext.getExternalFilesDir(null),"$name.png").outputStream().use{
            inst.uiAutomation.takeScreenshot().compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)
        }
    }
    @Test fun workspace(){
        val store=Store.get(inst.targetContext)
        ui.waitUntil(15000){store.state.value!=null}
        val book=Book("Estudio",pages=listOf(Page(3),Page(4),Page(1)),favorite=true)
        val folders=listOf(Folder("Studio"),Folder("Universidad"),Folder("Proyectos"))
        val items=listOf(book.copy(folder=folders[0].id,lastPage=book.pages[1].id,opened=1L),
            Book("Botánica",folders[1].id,cover=1),Book("Historia",folders[1].id,cover=2),Book("Ideas",folders[2].id,cover=5))
        ui.runOnIdle{store.update{Library(items,folders)}}
        text(R.string.resume).assertExists()
        capture("workspace")
        ui.onAllNodesWithContentDescription(inst.targetContext.getString(R.string.more)).onFirst().performClick()
        capture("menu")
        text(R.string.remove).performClick()
        text(R.string.trash).performClick()
        button(R.string.more).performClick()
        text(R.string.restore).performClick()
        ui.onAllNodesWithText(inst.targetContext.getString(R.string.workspace)).onFirst().performClick()
        ui.onNodeWithText(inst.targetContext.getString(R.string.page)+" 2 / 3").performClick()
        ui.onNodeWithText("2 / 3").assertExists()
        button(R.string.back).performClick()
        assertTrue(store.state.value!!.books.first().favorite)
        assertFalse(store.state.value!!.books.first().trashed)
    }
    @Test fun backupThroughLocalDocumentPicker(){
        val store=Store.get(inst.targetContext)
        ui.waitUntil(15000){store.state.value!=null}
        val name="folio-saf-"+uid().take(12)
        val book=Book(name,pages=listOf(Page(4,lines=listOf(Figure(Kind.Circle,Sample(30f,40f),14f,14f)))))
        val filename="$name.folio"
        val automation=inst.uiAutomation
        val documents="com.google.android.documentsui"
        val originalFlags=automation.serviceInfo.flags
        automation.serviceInfo=automation.serviceInfo.apply{
            flags=flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        }
        fun windowLabels(node:android.view.accessibility.AccessibilityNodeInfo):List<String> =
            listOfNotNull(node.text?.toString(),node.contentDescription?.toString())+
                (0 until node.childCount).mapNotNull{node.getChild(it)}.flatMap(::windowLabels)
        fun picker(find:(android.view.accessibility.AccessibilityNodeInfo)->android.view.accessibility.AccessibilityNodeInfo?):
            android.view.accessibility.AccessibilityNodeInfo {
            val until=android.os.SystemClock.elapsedRealtime()+8000
            while(android.os.SystemClock.elapsedRealtime()<until){
                ui.mainClock.advanceTimeByFrame()
                val root=automation.rootInActiveWindow
                if(root!=null&&root.packageName.toString()==documents){
                    find(root)?.takeIf{it.isEnabled&&it.isVisibleToUser}?.let{return it}
                }
                Thread.sleep(100)
            }
            val root=automation.rootInActiveWindow
            error("DocumentsUI control was not found in ${root?.packageName}. ${root?.let(::windowLabels)}")
        }
        fun click(node:android.view.accessibility.AccessibilityNodeInfo){
            var target=node
            while(!target.isClickable)target=checkNotNull(target.parent)
            repeat(10){
                if(target.refresh()&&target.isEnabled&&target.performAction(
                    android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK
                ))return
                Thread.sleep(100)
            }
            error("Could not click ${target.viewIdResourceName} in DocumentsUI")
        }
        fun downloads(){
            val toolbar=picker{it.findAccessibilityNodeInfosByViewId("$documents:id/toolbar").firstOrNull()}
            if(toolbar.findAccessibilityNodeInfosByText("Downloads").any{it.text=="Downloads"})return
            val navigation=(0 until toolbar.childCount).mapNotNull{toolbar.getChild(it)}
                .first{it.className=="android.widget.ImageButton"&&it.isClickable}
            click(navigation)
            click(picker{root->root.findAccessibilityNodeInfosByViewId("$documents:id/roots_list").firstOrNull()
                ?.findAccessibilityNodeInfosByText("Downloads")?.firstOrNull{it.text=="Downloads"}})
        }
        fun await(id:Int){
            val label=inst.targetContext.getString(id)
            try{
                ui.waitUntil(15000){ui.onAllNodesWithText(label)
                    .fetchSemanticsNodes(atLeastOneRootRequired=false).isNotEmpty()}
            }catch(e:ComposeTimeoutException){
                val root=automation.rootInActiveWindow
                throw AssertionError("Expected $label in ${root?.packageName}. ${root?.let(::windowLabels)}",e)
            }
        }
        fun selectBackup(){
            text(R.string.backup_import).performScrollTo().performClick()
            downloads()
            // DocumentsUI exposes a separate preview icon whose description includes the filename.
            click(picker{root->root.findAccessibilityNodeInfosByText(filename).firstOrNull{it.text?.toString()==filename}})
            await(R.string.backup_conflicts)
        }
        try {
            ui.runOnIdle{store.update{Library(listOf(book))}}
            button(R.string.more).performClick()
            text(R.string.backup_export_book).performClick()
            downloads()
            assertEquals(filename,picker{it.findAccessibilityNodeInfosByViewId("android:id/title").firstOrNull{node->
                node.className=="android.widget.EditText"
            }}.text.toString())
            click(picker{it.findAccessibilityNodeInfosByViewId("android:id/button1").firstOrNull()})
            await(R.string.backup_exported)
            text(R.string.back).performClick()
            text(R.string.settings).performClick()
            selectBackup()
            text(R.string.cancel).performClick()
            assertEquals(book.id,store.state.value!!.books.single().id)
            selectBackup()
            text(R.string.backup_import_copy).performClick()
            await(R.string.backup_imported)
            val restored=store.state.value!!.books.last()
            assertNotEquals(book.id,restored.id)
            val page=runBlocking{store.resolve(restored.pages.single())}
            assertEquals(book.pages.single().copy(id=page.id),page)
        } finally {
            automation.executeShellCommand("rm -f /sdcard/Download/$filename").close()
            automation.serviceInfo=automation.serviceInfo.apply{flags=originalFlags}
        }
    }
    @Test fun notebook(){
        ui.waitUntil(20000){ui.onAllNodesWithText(inst.targetContext.getString(R.string.books)).fetchSemanticsNodes().isNotEmpty()}
        capture("empty")
        button(R.string.folder).performClick()
        button(R.string.name).performTextInput("Studio")
        text(R.string.save).performClick()
        text(R.string.root).assertDoesNotExist()
        ui.onNodeWithText("Studio").performClick()
        ui.onNodeWithText("+  "+inst.targetContext.getString(R.string.new_label)).performClick()
        button(R.string.name).performTextInput("Field notes")
        ui.onNodeWithContentDescription(inst.targetContext.getString(R.string.color)+" 2").performScrollTo().performClick()
        text(R.string.dots).performScrollTo().performClick()
        capture("create")
        text(R.string.start).performScrollTo().performClick()
        button(R.string.pen).performClick().assertIsSelected()
        button(R.string.color).performClick()
        ui.onNodeWithContentDescription(inst.targetContext.getString(R.string.color)+" 3").performClick()
        button(R.string.more).performClick()
        text(R.string.finger).performClick()
        button(R.string.ink).performTouchInput { swipe(androidx.compose.ui.geometry.Offset(width*.24f,height*.45f),androidx.compose.ui.geometry.Offset(width*.7f,height*.6f),500) }
        button(R.string.undo).assertIsEnabled().performClick()
        button(R.string.redo).assertIsEnabled().performClick()
        button(R.string.eraser).performClick()
        button(R.string.ink).performTouchInput { swipe(center.copy(y=height*.25f),center.copy(y=height*.8f),300) }
        button(R.string.undo).performClick()
        button(R.string.pen).performClick()
        button(R.string.pages).performClick()
        button(R.string.add).performClick()
        ui.onNodeWithText("2 / 2").assertExists()
        ui.onNodeWithText("1").performClick()
        capture("editor")
        button(R.string.back).performClick()
        capture("library")
        text(R.string.settings).performClick()
        capture("settings")
        text(R.string.paper).performScrollTo().performClick()
        capture("templates")
        text(R.string.cornell).performScrollTo().performClick()
        ui.onAllNodesWithText(inst.targetContext.getString(R.string.theme)).onFirst().performClick()
        ui.waitForIdle()
        text(R.string.dark).assertIsDisplayed().performClick()
        ui.waitUntil(5000){Store.get(inst.targetContext).state.value?.prefs?.theme==2}
        text(R.string.dark).assertIsSelected()
        capture("dark")
        button(R.string.back).performClick()
        capture("dark-library")
    }
    @Test fun holdOnCanvas(){
        val store=Store.get(inst.targetContext)
        ui.waitUntil(15000){store.state.value!=null}
        ui.runOnIdle{store.update{Library(books=listOf(Book("Hold")),prefs=Prefs(finger=true))}}
        ui.onAllNodesWithText("Hold").onFirst().performClick()
        val canvas=button(R.string.ink)
        val size=canvas.fetchSemanticsNode().size
        fun last()=store.state.value!!.books.single().pages.single().lines.last()
        fun draw(kind:Kind,index:Int,resume:Boolean=false){
            val r=minOf(size.width/9f,size.height/6f)
            val center=Sample(size.width*((index%3)*.29f+.2f),size.height*(if(index<3).27f else .68f))
            val square=kind==Kind.Square||kind==Kind.Circle
            val figure=Figure(kind,center,2*r,if(square)2*r else 1.22f*r,if(kind==Kind.Segment)-.38f else .12f)
            val outline=figure.outline()
            val path=if(kind==Kind.Segment)List(10){i->
                val a=outline.first()
                val b=outline.last()
                Sample(a.x+(b.x-a.x)*i/9,a.y+(b.y-a.y)*i/9)
            }else outline
            canvas.performTouchInput{
                down(androidx.compose.ui.geometry.Offset(path.first().x,path.first().y))
                path.drop(1).forEach{moveTo(androidx.compose.ui.geometry.Offset(it.x,it.y),12)}
            }
            Thread.sleep(950)
            canvas.performTouchInput{
                if(resume)moveTo(androidx.compose.ui.geometry.Offset(center.x,center.y+r),35)
                up()
            }
            ui.waitForIdle()
        }
        Kind.entries.take(6).forEachIndexed{i,kind->
            draw(kind,i)
            assertEquals(kind,(last() as Figure).kind)
        }
        capture("six")
        draw(Kind.Rectangle,0,true)
        assertTrue(last() is Line)
        ui.runOnIdle{store.update{it.copy(prefs=it.prefs.copy(smart=false))}}
        ui.waitForIdle()
        draw(Kind.Triangle,1)
        assertTrue(last() is Line)
    }
    @Test fun manualAndCancel(){
        val store=Store.get(inst.targetContext)
        ui.waitUntil(15000){store.state.value!=null}
        ui.runOnIdle{store.update{Library(books=listOf(Book("Manual")),prefs=Prefs(finger=true))}}
        ui.onAllNodesWithText("Manual").onFirst().performClick()
        val canvas=button(R.string.ink)
        fun elements()=store.state.value!!.books.single().pages.first().lines
        canvas.performTouchInput{down(centerLeft.copy(x=width*.25f));moveTo(center);cancel()}
        ui.waitForIdle()
        assertTrue(elements().isEmpty())
        button(R.string.zoom_in).performClick()
        canvas.performTouchInput{swipe(center.copy(x=width*.25f),center.copy(x=width*.75f),280)}
        button(R.string.lasso).performClick()
        canvas.performTouchInput{click(center)}
        button(R.string.convert).performClick()
        ui.waitUntil(5000){elements().single() is Figure}
        button(R.string.undo).performClick()
        ui.waitForIdle()
        assertTrue(elements().single() is Line)
        button(R.string.redo).performClick()
        button(R.string.ball).performClick()
        button(R.string.ball).performClick()
        ui.onNodeWithText(inst.targetContext.getString(R.string.opacity),substring=true).assertExists()
        capture("tools")
        button(R.string.close).performClick()
        canvas.performTouchInput{
            down(center)
            moveTo(center.copy(x=width*.58f))
            moveTo(center.copy(x=width*.62f))
            moveTo(center.copy(x=width*.7f))
        }
        ui.runOnIdle{store.update{it.copy(prefs=it.prefs.copy(tool=Tool.Pen))}}
        ui.waitForIdle()
        Thread.sleep(800)
        canvas.performTouchInput{up()}
        ui.waitForIdle()
        assertEquals(1,elements().size)
    }
    @Test fun smartEditor(){
        val store=Store.get(inst.targetContext)
        ui.waitUntil(15000){store.state.value!=null}
        ui.runOnIdle{store.update{Library(books=listOf(Book("Geometry",pages=listOf(Page(4)))),prefs=Prefs(finger=true))}}
        fun elements()=store.state.value!!.books.single().pages.first().lines
        ui.onAllNodesWithText("Geometry").onFirst().performClick()
        val canvas=button(R.string.ink)
        fun point(x:Float,y:Float):androidx.compose.ui.geometry.Offset{
            val size=canvas.fetchSemanticsNode().size
            return androidx.compose.ui.geometry.Offset(size.width*x,size.height*y)
        }
        val a=point(.18f,.31f)
        val b=point(.42f,.31f)
        val c=point(.42f,.66f)
        val d=point(.18f,.66f)
        canvas.performTouchInput{
            down(a)
            for(q in listOf(b,c,d,a))moveTo(q,70)
        }
        Thread.sleep(950)
        text(R.string.found_rectangle).assertExists()
        capture("detected")
        canvas.performTouchInput{up()}
        ui.waitForIdle()
        assertEquals(Kind.Rectangle,(elements().single() as Figure).kind)
        button(R.string.undo).performClick()
        ui.waitForIdle()
        assertTrue(elements().single() is Line)
        button(R.string.redo).performClick()
        button(R.string.shapes).performClick()
        capture("shapes")
        text(R.string.circle).performScrollTo().performClick()
        val left=point(.57f,.24f)
        val right=point(.74f,.60f)
        canvas.performTouchInput{swipe(left,right,300)}
        ui.waitForIdle()
        assertEquals(Kind.Circle,(elements().last() as Figure).kind)
        button(R.string.fill).performClick()
        ui.onAllNodesWithContentDescription(inst.targetContext.getString(R.string.color)+" 2").onFirst().performClick()
        ui.waitForIdle()
        assertNotNull((elements().last() as Figure).fill)
        capture("selection")
        button(R.string.deselect).performClick()
        button(R.string.pencil).performClick()
        val end=point(.8f,.78f)
        canvas.performTouchInput{swipe(a,end,300)}
        button(R.string.lasso).performClick()
        val loop=listOf(point(.09f,.12f),point(.88f,.12f),point(.88f,.85f),point(.09f,.85f))
        canvas.performTouchInput{
            down(loop.first())
            loop.drop(1).forEach{moveTo(it,60)}
            moveTo(loop.first(),60)
            up()
        }
        button(R.string.deselect).assertExists()
        val old=elements()
        val start=point(.4f,.42f)
        val finish=point(.48f,.46f)
        canvas.performTouchInput{swipe(start,finish,250)}
        ui.waitForIdle()
        assertTrue(old.zip(elements()).all{it.first!=it.second})
        button(R.string.undo).performClick()
        ui.waitForIdle()
        assertEquals(old,elements())
        button(R.string.zoom_in).performClick()
        ui.onNodeWithText("125%").assertExists()
        button(R.string.reset).performClick()
        ui.onNodeWithText("100%").assertExists()
        capture("mixed")
        button(R.string.pages).performClick()
        button(R.string.add).performClick()
        ui.onNodeWithText("1").performClick()
        ui.waitForIdle()
        assertEquals(old,elements())
        ui.runOnIdle{store.update{it.copy(prefs=it.prefs.copy(theme=2))}}
        capture("night")
    }
    @Test fun upgradeExistingDatabase(){
        val context=inst.targetContext
        val name="legacy-"+uid()
        fun open()=Room.databaseBuilder(context,FolioDb::class.java,name).build()
        val index="""{"books":[{"id":"book","name":"Atlas","cover":3,"folder":"folder","favorite":true,"created":42,"changed":65,"format":1,"landscape":true,"pages":[{"id":"page","paper":4,"lines":[]}]}],"folders":[{"id":"folder","name":"Studio"}],"prefs":{"finger":true,"tool":"Pen","theme":2,"widths":[2.4,4,2,22,32],"recent":[-21]}}"""
        val page="""{"id":"page","paper":4,"lines":[{"id":"stroke","tool":"Pen","color":-21,"width":4,"alpha":255,"points":[{"x":8,"y":12,"time":123,"p":0.55,"tilt":0.1}]}]}"""
        val initial=open()
        initial.blocks().commit(mapOf("index" to index.encodeToByteArray(),"page" to page.encodeToByteArray()),emptySet())
        initial.close()
        val database=open()
        val archive=Archive(database.blocks())
        val old=archive.load()
        val line=Line(Tool.Pen,-21,4f,255,listOf(Sample(8f,12f,.55f,123,.1f)),"stroke")
        val expected=Book("Atlas","folder",3,1,true,listOf(Page(4,"page",listOf(line))),true,"book",42,65)
        assertEquals(Library(listOf(expected),listOf(Folder("Studio","folder")),Prefs(theme=2,finger=true,tool=Tool.Pen,recent=listOf(-21))),old)
        val shape=Figure(Kind.Ellipse,Sample(45f,65f),75f,40f,angle=.2f,fill=-243,alpha=180)
        val mixed=expected.pages.single().copy(lines=listOf(line,shape))
        val next=old.copy(books=listOf(expected.copy(pages=listOf(mixed))),prefs=old.prefs.copy(smart=false))
        archive.save(next)
        database.close()
        val upgraded=open()
        assertEquals(next,Archive(upgraded.blocks()).load())
        upgraded.close()
        context.deleteDatabase(name)
    }
    @Test fun recovery()=runBlocking{
        val ctx=inst.targetContext
        val filename="test-"+uid()
        fun open()=Room.databaseBuilder(ctx,FolioDb::class.java,filename).build()
        val db=open()
        val store=Store(Archive(db.blocks()))
        withTimeout(10000){store.state.filterNotNull().first()}
        val line=Line(Tool.Ball,1,2f,255,listOf(Sample(2f,3f)))
        val b=Book("Test",pages=listOf(Page(),Page(2,lines=listOf(line))))
        val state=Library(listOf(b,b.duplicate()),listOf(Folder("Tests")),Prefs(theme=2))
        store.update{state}
        withTimeout(10000){while(db.blocks().read().size<5)delay(20)}
        db.close()
        val reopened=open()
        val archive=Archive(reopened.blocks())
        assertEquals(state,archive.load())
        archive.save(state.copy(books=emptyList()))
        assertTrue(archive.load().books.isEmpty())
        reopened.close()
        ctx.deleteDatabase(filename)
        Unit
    }

    @Test fun continuousAndRestore(){
        val store=Store.get(inst.targetContext)
        ui.waitUntil(15000){store.state.value!=null}
        val book=Book("Scroll",landscape=true,pages=listOf(Page(4),Page(2)))
        ui.runOnIdle{store.update{Library(listOf(book))}}
        ui.onAllNodesWithText("Scroll").onFirst().performClick()
        fun current()=store.state.value!!.books.single()
        val canvas=button(R.string.ink)
        fun pan()=canvas.performTouchInput{swipe(center.copy(y=height*.78f),center.copy(y=height*.14f),480)}
        pan()
        capture("continuous")
        assertTrue(current().pages.all{it.lines.isEmpty()})
        pan()
        ui.waitForIdle()
        assertEquals(2,current().pages.size)
        ui.onNodeWithText("2 / 2").assertExists()
        // Reach the bottom first, then pull deliberately with a fresh gesture.
        canvas.performTouchInput{swipe(center.copy(y=height*.73f),center.copy(y=height*.24f),380)}
        ui.waitForIdle()
        assertEquals(2,current().pages.size)
        pan()
        ui.waitForIdle()
        assertEquals(3,current().pages.size)
        assertEquals(2,current().pages.last().paper)
        text(R.string.saved).assertDoesNotExist()
        text(R.string.saving).assertDoesNotExist()
        button(R.string.zoom_in).performClick()
        ui.waitForIdle()
        val view=current().viewport!!
        button(R.string.back).performClick()
        ui.onAllNodesWithText("Scroll").onFirst().performClick()
        ui.onNodeWithText("125%").assertExists()
        ui.onNodeWithText("3 / 3").assertExists()
        assertEquals(view,current().viewport)
        button(R.string.more).performClick()
        text(R.string.earlier).performClick()
        ui.onNodeWithText("2 / 3").assertExists()
        assertEquals(view.page,current().pages[1].id)
        button(R.string.more).performClick()
        ui.onNodeWithText(inst.targetContext.getString(R.string.copy)+" · "+inst.targetContext.getString(R.string.page)).performClick()
        ui.onNodeWithText("3 / 4").assertExists()
        button(R.string.more).performClick()
        ui.onNodeWithText(inst.targetContext.getString(R.string.remove)+" · "+inst.targetContext.getString(R.string.page)).performScrollTo().performClick()
        text(R.string.remove).performClick()
        ui.waitForIdle()
        assertEquals(3,current().pages.size)
    }

    @Test fun penOnlyAndFingerNavigation(){
        val ctx=inst.targetContext
        val book=Book("Pen")
        var result:Element?=null
        val view=ui.runOnIdle{
            InkView(ctx).apply{
                bind(book,book.pages.first(),Prefs(finger=false),0,emptySet())
                layout(0,0,1200,900)
                commit={line,_,_->result=line}
            }
        }
        val start=android.os.SystemClock.uptimeMillis()
        fun event(action:Int,x:Float,y:Float,type:Int){
            val p=android.view.MotionEvent.PointerProperties().apply{id=0;toolType=type}
            val c=android.view.MotionEvent.PointerCoords().also{it.x=x;it.y=y;it.pressure=.64f}
            val e=android.view.MotionEvent.obtain(start,android.os.SystemClock.uptimeMillis(),action,1,arrayOf(p),arrayOf(c),0,0,1f,1f,0,0,android.view.InputDevice.SOURCE_STYLUS,0)
            view.onTouchEvent(e)
            e.recycle()
        }
        ui.runOnIdle{
            event(0,100f,200f,1)
            event(2,450f,200f,1)
            event(1,450f,200f,1)
            assertNull(result)
            event(0,100f,200f,2)
            event(2,450f,200f,2)
            event(1,450f,200f,2)
            assertTrue(result is Line)
        }
    }

    @Test fun coldPagesStayIntact()=runBlocking{
        val db=Room.inMemoryDatabaseBuilder(inst.targetContext,FolioDb::class.java).build()
        val archive=Archive(db.blocks())
        val line=Line(Tool.Pen,1,3f,255,listOf(Sample(2f,2f),Sample(3f,3f)))
        val book=Book("Long",pages=List(70){Page(it%8,lines=listOf(line))})
        archive.save(Library(listOf(book)))
        val store=Store(Archive(db.blocks()))
        val state=withTimeout(5000){store.state.filterNotNull().first()}
        assertTrue(state.books.single().pages.all{it.cold})
        store.window(book.id,30)
        assertEquals(9,store.state.value!!.books.single().pages.count{!it.cold})
        store.update{it.copy(prefs=it.prefs.copy(theme=2))}
        withTimeout(5000){store.saving.first{!it}}
        store.window(book.id,65)
        assertTrue(store.state.value!!.books.single().pages[30].cold)
        assertEquals(book,Archive(db.blocks()).load().books.single())
        db.close()
    }

    @Test fun retryAfterWriteError()=runBlocking{
        var fail=true
        val blocks=object:Blocks(){
            override fun read()=emptyList<Block>()
            override fun parts(id:String)=emptyList<Block>()
            override fun exists(id:String)=false
            override fun remove(key:String){}
            override fun insert(block:Block){if(fail)throw java.io.IOException()}
        }
        val store=Store(Archive(blocks))
        withTimeout(5000){store.state.filterNotNull().first()}
        store.update{Library(listOf(Book("One")))}
        withTimeout(5000){store.failed.first{it}}
        repeat(30){i->store.update{it.copy(prefs=it.prefs.copy(theme=i%3))}}
        fail=false
        store.retrySave()
        withTimeout(5000){store.saving.first{!it}}
        assertFalse(store.failed.value)
        assertEquals(30L,store.committed.value)
    }

    @Test fun stylusHoldSurvivesLiftAndMultitouchCancels(){
        val store=Store.get(inst.targetContext)
        ui.waitUntil(15000){store.state.value!=null}
        ui.runOnIdle{store.update{Library(listOf(Book("Stylus")),prefs=Prefs(finger=true))}}
        ui.onAllNodesWithText("Stylus").onFirst().performClick()
        val canvas=button(R.string.ink)
        canvas.performTouchInput{
            down(0,center.copy(x=width*.32f))
            moveTo(0,center.copy(x=width*.38f))
            down(1,center.copy(x=width*.65f))
            moveTo(1,center.copy(x=width*.8f))
            up(1);up(0)
        }
        fun contents()=store.state.value!!.books.single().pages.single().lines
        ui.waitForIdle()
        assertTrue(contents().isEmpty())
        fun find(v:android.view.View):InkView?{
            if(v is InkView)return v
            if(v is android.view.ViewGroup)for(i in 0 until v.childCount)find(v.getChildAt(i))?.let{return it}
            return null
        }
        val ink=ui.runOnIdle{checkNotNull(find(ui.activity.window.decorView))}
        val start=android.os.SystemClock.uptimeMillis()
        fun send(action:Int,x:Float,y:Float){
            val p=android.view.MotionEvent.PointerProperties().apply{id=4;toolType=android.view.MotionEvent.TOOL_TYPE_STYLUS}
            val c=android.view.MotionEvent.PointerCoords().also{it.x=ink.width*x;it.y=ink.height*y;it.pressure=.6f}
            val e=android.view.MotionEvent.obtain(start,android.os.SystemClock.uptimeMillis(),action,1,arrayOf(p),arrayOf(c),0,0,1f,1f,0,0,android.view.InputDevice.SOURCE_STYLUS,0)
            ink.onTouchEvent(e)
            e.recycle()
        }
        ui.runOnIdle{
            send(0,.2f,.2f)
            send(2,.62f,.2f)
            send(2,.62f,.55f)
            send(2,.2f,.55f)
            send(2,.2f,.2f)
        }
        Thread.sleep(950)
        text(R.string.found_rectangle).assertExists()
        ui.runOnIdle{send(1,.17f,.17f)}
        ui.waitForIdle()
        assertNull((contents().single() as Figure).fill)
        Thread.sleep(500)
        text(R.string.found_rectangle).assertDoesNotExist()
        text(R.string.saved).assertDoesNotExist()
        button(R.string.undo).performClick()
        ui.waitForIdle()
        assertTrue(contents().single() is Line)
    }
}
