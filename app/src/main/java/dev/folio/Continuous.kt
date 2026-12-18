package dev.folio

import kotlin.math.*

// Screen-space page stride avoids a document-sized bitmap and keeps local coordinates small.
class PageStrip(val height:Float,val gap:Float,val last:Int){
    val stride=height+gap
    fun pageAt(index:Int,top:Float,y:Float)=(index+floor((y-top+gap/2)/stride).toInt()).coerceIn(0,last)
    fun topAt(index:Int,top:Float,target:Int)=top+(target-index)*stride
    fun visible(index:Int,top:Float,viewport:Int)=pageAt(index,top,0f)..pageAt(index,top,viewport.toFloat())
}

class PullPage(private val density:Float){
    private var distance=0f
    val ready get()=distance>=104*density
    val showing get()=distance>=18*density
    fun step(dy:Float,atEnd:Boolean){
        distance=if(atEnd)(distance+dy).coerceIn(0f,160*density) else 0f
    }
    fun clear(){distance=0f}
    fun release():Boolean=ready.also{clear()}
}

// Subdivide only hit segments so a fast swipe can cut even sparsely sampled ink.
fun Line.cut(a:Sample,b:Sample,radius:Float):List<Line>{
    if(!hit(a,b,radius))return listOf(this)
    val chunks=mutableListOf<Line>()
    val run=mutableListOf<Sample>()
    fun finish(){
        if(run.isNotEmpty())chunks+=copy(id=if(chunks.isEmpty())id else uid(),points=run.toList())
        run.clear()
    }
    fun check(p:Sample){
        if(near(p,a,b,radius+thickness(tool,width,p.p)/2))finish() else run+=p
    }
    check(points.first())
    for(i in 1 until points.size){
        val u=points[i-1]
        val v=points[i]
        val steps=ceil(u.distance(v)/max(1f,radius*.45f)).toInt().coerceIn(1,2048)
        for(j in 1 until steps){
            val t=j.toFloat()/steps
            check(Sample(u.x+(v.x-u.x)*t,u.y+(v.y-u.y)*t,u.p+(v.p-u.p)*t,
                u.time+((v.time-u.time)*t).toLong(),u.tilt+(v.tilt-u.tilt)*t))
        }
        check(v)
    }
    finish()
    return chunks
}
