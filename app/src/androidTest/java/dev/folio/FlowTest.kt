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
        val items=listOf(book.copy(lastPage=book.pages[1].id,opened=1L),
            Book("Botánica",cover=1),Book("Historia",cover=2),Book("Ideas",cover=5))
        ui.runOnIdle{store.update{Library(items,listOf(Folder("Studio"),Folder("Universidad"),Folder("Proyectos")))}}
        text(R.string.resume).assertExists()
        capture("workspace")
        ui.onAllNodesWithContentDescription(inst.targetContext.getString(R.string.more)).onFirst().performClick()
        capture("menu")
        text(R.string.remove).performClick()
        text(R.string.trash).performClick()
        button(R.string.more).performClick()
        text(R.string.restore).performClick()
        text(R.string.workspace).performClick()
        ui.onNodeWithText(inst.targetContext.getString(R.string.page)+" 2 / 3").performClick()
        ui.onNodeWithText("2 / 3").assertExists()
        button(R.string.back).performClick()
        assertTrue(store.state.value!!.books.first().favorite)
        assertFalse(store.state.value!!.books.first().trashed)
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
        text(R.string.paper).performClick()
        capture("templates")
        text(R.string.cornell).performScrollTo().performClick()
        text(R.string.dark).performClick()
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
}
