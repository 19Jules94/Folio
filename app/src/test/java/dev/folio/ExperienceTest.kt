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
    @Test fun independentStyles(){
        val p=Prefs().paint(45).copy(tool=Tool.Pen).paint(9)
        assertEquals(45,p.color)
        assertEquals(9,p.current)
        assertEquals(p,codec.decodeFromString<Prefs>(codec.encodeToString(p)))
    }
}
