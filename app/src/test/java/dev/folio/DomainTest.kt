package dev.folio

import org.junit.Assert.*
import org.junit.Test
import kotlinx.serialization.json.Json

class DomainTest{
    val a=Sample(0f,0f)
    val z=Sample(10f,10f)
    val line=Line(Tool.Pen,0,2f,255,listOf(a,z))
    @Test fun create(){val b=Book("A");assertEquals(1,b.pages.size);assertTrue(b.pages.single().lines.isEmpty())}
    @Test fun pages(){val p=Page(3,lines=listOf(line));val copy=p.duplicate()
        assertNotEquals(p.id,copy.id);assertNotEquals(line.id,copy.lines.first().id);assertEquals(3,copy.paper)}
    @Test(expected=IllegalArgumentException::class) fun blank(){Book("  ")}
    @Test fun limit(){assertFalse(valid("a".repeat(101)));assertTrue(valid("Árbol"))}
    @Test fun coordinates(){val t=Transform(2f,-20f,10f);assertEquals(20f,t.x(20f));assertEquals(5f,t.y(20f))}
    @Test fun pressure(){assertTrue(thickness(Tool.Pen,2f,.2f)<thickness(Tool.Pen,2f,.9f));assertEquals(2f,thickness(Tool.Ball,2f,.1f))}
    @Test fun interpolation(){assertEquals(5f,smooth(1f,9f))}
    @Test fun intersection(){assertTrue(line.hit(Sample(0f,10f),Sample(10f,0f),.1f));assertFalse(line.hit(Sample(20f,20f),Sample(30f,30f),1f))}
    @Test fun point(){assertTrue(line.copy(points=listOf(z)).hit(z,z,0f))}
    @Test fun undoRedo(){
        val h=History()
        val added=h.edit(emptyList(),line,emptySet())
        val removed=h.edit(added,null,setOf(line.id))
        assertTrue(removed.isEmpty())
        assertEquals(added,h.undo(removed))
        assertEquals(removed,h.redo(added))
        h.edit(h.undo(removed),line.copy(id=uid()),emptySet())
        assertFalse(h.canRedo)
    }
    @Test fun undoAddition(){val h=History();assertTrue(h.undo(h.edit(emptyList(),line,emptySet())).isEmpty())}
    @Test fun serialization(){
        val b=Book("Test",pages=listOf(Page(lines=listOf(line))))
        val json=Json{encodeDefaults=true}
        assertEquals(b,json.decodeFromString<Book>(json.encodeToString(b)))
    }
}
