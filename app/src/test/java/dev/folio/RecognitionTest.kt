package dev.folio

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class RecognitionTest{
    private fun input(kind:Kind,size:Float,rotation:Float,noise:Float):List<Sample>{
        val center=Sample(250f,230f)
        val f=manual(kind,Sample(10f,20f),Sample(10f+size,20f+.61f*size)).copy(center=center,angle=rotation)
        val path=f.outline()
        val random=Random(81)
        val points=mutableListOf<Sample>()
        for(i in 1 until path.size){
            val a=path[i-1]
            val b=path[i]
            val n=if(path.size>20)1 else 28
            repeat(n){
                val t=it.toFloat()/n
                points+=Sample(a.x+(b.x-a.x)*t+noise*random.nextFloat(),a.y+(b.y-a.y)*t+noise*random.nextFloat())
            }
        }
        return points+path.last()
    }
    private fun verify(kind:Kind){
        for(size in listOf(48f,240f,510f))for(angle in listOf(0f,.73f,2.1f)){
            val raw=input(kind,size,angle,size*.014f)
            for(points in listOf(raw,raw.reversed(),raw.flatMapIndexed{i,p->List(i%4+1){p}})){
                val match=Recognizer.recognize(points)
                assertEquals("$kind $angle $size",kind,match?.figure?.kind)
                assertTrue(match!!.confidence>=.72f)
            }
        }
    }
    @Test fun line()=verify(Kind.Segment)
    @Test fun circle()=verify(Kind.Circle)
    @Test fun rectangle()=verify(Kind.Rectangle)
    @Test fun ellipse()=verify(Kind.Ellipse)
    @Test fun square()=verify(Kind.Square)
    @Test fun triangle()=verify(Kind.Triangle)
    @Test fun incomplete(){assertNull(Recognizer.recognize(input(Kind.Circle,100f,0f,0f).take(74)))}
    @Test fun handwriting(){assertNull(Recognizer.recognize(List(120){Sample(it.toFloat(),25f*kotlin.math.sin(it*.2f))}))}
    @Test fun ambiguous(){assertNull(Recognizer.recognize(List(120){Sample(it.toFloat(),it%7*4f)}))}
    @Test fun lowConfidence(){assertNull(Recognizer.recognize(listOf(Sample(0f,0f),Sample(25f,22f),Sample(57f,0f),Sample(80f,20f))))}
    @Test fun tooShort(){assertNull(Recognizer.recognize(input(Kind.Segment,12f,0f,0f)))}
}
