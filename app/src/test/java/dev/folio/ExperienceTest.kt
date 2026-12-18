package dev.folio

import org.junit.Assert.*
import org.junit.Test

class ExperienceTest {
    @Test fun sparseTailAndZoom(){
        for(unit in listOf(.25f,1f,3f)){
            val h=Hold()
            assertTrue(h.restart(Sample(0f,0f),3,unit))
            assertTrue(h.restart(Sample(unit,0f),4,unit))
            assertFalse(h.restart(Sample(4f*unit,0f),5,unit))
            assertEquals(4,h.count)
            assertTrue(h.restart(Sample(10f*unit,0f),6,unit))
            h.clear()
            assertEquals(0,h.count)
        }
    }
    @Test fun jitterDoesNotCorruptManualConversion(){
        val points=Bounds(10f,10f,240f,150f).corners()+List(800){Sample(10f+it%2,10f)}
        val line=Line(Tool.Pen,42,3f,180,points)
        val shape=line.asFigure()!!
        assertEquals(Kind.Rectangle,shape.kind)
        assertEquals(line.id,shape.id)
        assertEquals(180,shape.alpha)
        assertEquals(42,shape.color)
        val h=History()
        assertEquals(listOf(line),h.undo(h.record(listOf(line),listOf(shape))))
    }
    @Test fun oldIndexAndPreferences(){
        val old="""{"books":[{"id":"a","name":"Old","pages":[{"id":"p","revision":2,"elements":[]}],"favorite":true,"changed":3,"created":2}],"prefs":{"color":12,"tool":"Pen","finger":true}}"""
        val lib=readIndex(old)
        assertEquals(12,lib.prefs.current)
        assertTrue(lib.prefs.finger)
        assertTrue(lib.books.first().favorite)
        assertFalse(lib.books.first().trashed)
        assertEquals(lib,readIndex(codec.encodeToString(lib)))
    }
    @Test fun recognitionAndErrorsAreIndependentOfSaving(){
        assertEquals(IslandState.Hidden,islandState(false,null,false))
        assertEquals(IslandState.Expanded,islandState(false,Kind.Circle,false))
        assertEquals(IslandState.Error,islandState(true,Kind.Circle,true))
        val gate=RecognitionGate()
        assertTrue(gate.allow(0))
        assertFalse(gate.allow(2100))
        assertTrue(gate.allow(3000))
    }
    @Test fun noShapePreservesSource(){
        val line=Line(Tool.Pencil,42,3f,180,listOf(Sample(2f,1f),Sample(3f,2f)))
        assertNull(line.asFigure())
        assertEquals(2,line.points.size)
    }
    @Test fun trashResumeAndSettings(){
        val book=Book("Test",pages=listOf(Page(5),Page(6),Page(7)),trashed=true)
        val state=Library(listOf(book.copy(lastPage=book.pages.last().id,opened=42)),
            prefs=Prefs(defaultTool=Tool.Pen,dockTop=true,favorites=listOf(1,2),smart=false))
        assertEquals(state,readIndex(codec.encodeToString(state)))
    }
    @Test fun manualShapesRoundTrip(){
        for(kind in Kind.entries){
            val original=manual(kind,Sample(5f,6f),Sample(125f,84f))
            val figure=Motion(original.center,10f,20f,1.3f,.6f).apply(original) as Figure
            val page=Page(lines=listOf(figure))
            assertEquals(page,decodePage(codec.encodeToString(page)))
            assertEquals(setOf(figure.id),lasso(page.lines,figure.outline().bounds().pad(2f).corners()))
            assertEquals(kind.closed,figure.outline().first()==figure.outline().last())
        }
    }
    @Test fun independentStyles(){
        val p=Prefs().paint(45).copy(tool=Tool.Pen).paint(9)
        assertEquals(45,p.color)
        assertEquals(9,p.current)
        assertEquals(p,codec.decodeFromString<Prefs>(codec.encodeToString(p)))
    }
}
