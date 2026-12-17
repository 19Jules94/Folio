package dev.folio

import org.junit.Assert.*
import org.junit.Test

class SelectionTest{
    val box=Bounds(10f,10f,20f,20f).corners()
    val ink=Line(Tool.Ball,0,2f,255,listOf(Sample(0f,15f),Sample(30f,15f)))
    val shape=Figure(Kind.Circle,Sample(15f,15f),6f,6f)
    val items=listOf(ink,shape)
    @Test fun polygon(){assertTrue(inside(shape.center,box));assertFalse(inside(ink.points.first(),box))}
    @Test fun crossing(){assertTrue(intersects(box[0],box[2],box[1],box[3]));assertFalse(intersects(box[0],box[1],box[2],box[3]))}
    @Test fun mixed(){
        assertEquals(setOf(ink.id,shape.id),lasso(items,box))
        assertEquals(emptySet<String>(),lasso(listOf(shape.copy(w=40f,h=40f)),box))
    }
    @Test fun transform(){
        val m=Motion(shape.center,5f,7f,2f,(Math.PI/2).toFloat())
        val result=items.transform(setOf(ink.id,shape.id),m)
        assertEquals(12f,(result.last() as Figure).w)
        val point=(result.first() as Line).points.first()
        assertEquals(20f,point.x,.001f)
        assertEquals(-8f,point.y,.001f)
        assertEquals(result,decodePage(codec.encodeToString(Page(lines=result))).lines)
    }
    @Test fun grouped(){
        val h=History()
        val a=h.edit(emptyList(),shape,emptySet())
        val b=h.record(a,items)
        val c=h.record(b,b.map{it.style(42)})
        assertEquals(b,h.undo(c))
        assertEquals(a,h.undo(b))
        assertEquals(emptyList<Element>(),h.undo(a))
        assertEquals(a,h.redo(emptyList()))
        h.record(a,emptyList())
        assertFalse(h.canRedo)
    }
    @Test fun conversion(){
        val h=History()
        val result=h.convert(emptyList(),ink,shape)
        assertEquals(listOf(ink),h.undo(result))
        assertEquals(result,h.redo(listOf(ink)))
    }
}
