package dev.folio

import org.junit.Assert.*
import org.junit.Test

class MigrationTest {
    @Test fun legacy(){
        val old="""{"paper":4,"id":"page","lines":[{"tool":"Pen","color":-1,"width":2.4,"alpha":210,"id":"ink01","points":[{"x":3,"y":4,"p":0.2,"time":15,"tilt":0.1}]}]}"""
        val expected=Page(4,"page",listOf(Line(Tool.Pen,-1,2.4f,210,listOf(Sample(3f,4f,.2f,15,.1f)),"ink01")))
        assertEquals(expected,decodePage(old))
        assertEquals(expected,decodePage(codec.encodeToString(decodePage(old))))
    }
    @Test fun mixed(){
        val figure=Figure(Kind.Rectangle,Sample(30f,40f),120f,75f,.6f,fill=-221)
        val p=Page(lines=listOf(Line(Tool.Pen,0,1f,255,listOf(figure.center)),figure))
        assertEquals(p,decodePage(codec.encodeToString(p)))
    }
    @Test(expected=IllegalStateException::class) fun refuseUnknown(){decodePage("""{"revision":7}""")}
}
