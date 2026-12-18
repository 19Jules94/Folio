package dev.folio

import org.junit.Assert.*
import org.junit.Test

class CraftTest{
    @Test fun windowIsIndependentOfLength(){
        val pages=PageStrip(900f,18f,9999)
        assertEquals(4499..4500,pages.visible(4500,320f,900))
        assertEquals(320f,pages.topAt(4499,-598f,4500),.001f)
        assertEquals(0,pages.pageAt(0,80f,0f))
        assertEquals(9999,pages.pageAt(9999,-890f,1000f))
    }
    @Test fun pullRequiresDeliberateRelease(){
        val pull=PullPage(2f)
        pull.step(500f,false)
        assertFalse(pull.release())
        pull.step(130f,true)
        assertTrue(pull.showing)
        assertFalse(pull.release())
        pull.step(220f,true)
        pull.step(-100f,true)
        assertFalse(pull.release())
        pull.step(211f,true)
        assertTrue(pull.release())
        assertFalse(pull.release())
    }
    @Test fun partialEraserMaintainsStyleAndHistory(){
        val line=Line(Tool.Pen,34,2f,140,listOf(Sample(0f,0f,.3f,1),Sample(200f,0f,.6f,99)))
        val parts=line.cut(Sample(100f,-5f),Sample(100f,5f),10f)
        assertEquals(2,parts.size)
        assertTrue(parts.first().points.last().x<92f)
        assertTrue(parts.last().points.first().x>108f)
        assertEquals(2,parts.map{it.id}.distinct().size)
        val history=History()
        assertEquals(listOf(line),history.undo(history.record(listOf(line),parts)))
        assertEquals(parts,history.redo(listOf(line)))
    }
    @Test fun sparseSegmentAndOverlap(){
        assertEquals(Kind.Segment,Recognizer.recognize(listOf(Sample(3f,10f),Sample(140f,16f)))?.figure?.kind)
        val shape=Figure(Kind.Circle,Sample(200f,200f),180f,180f)
        val loop=shape.outline()
        val result=Recognizer.recognize((loop+loop.drop(1).take(3)).forRecognition())
        assertEquals(Kind.Circle,result?.figure?.kind)
        assertNull(result?.figure?.fill)
    }
    @Test fun viewportRoundTrip(){
        val b=Book("Test")
        val key=b.pages.single().id
        val copy=b.copy(lastPage=key,viewport=Viewport(key,1.3f,500f,390f))
        assertEquals(copy,readIndex(codec.encodeToString(Library(listOf(copy)))).books.single())
        assertNull(copy.duplicate().viewport)
    }
    @Test fun hiddenWithoutContent(){
        repeat(30){assertEquals(IslandState.Hidden,islandState(false,null,false))}
        assertEquals(IslandState.Warning,islandState(false,null,true))
        assertEquals(IslandState.Success,islandState(false,null,false,success=true))
        assertEquals(IslandState.Hidden,islandState(false,null,false))
    }
}
