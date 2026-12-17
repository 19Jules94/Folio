package dev.folio

import kotlin.math.*

enum class Mode { Ink, Lasso, Shapes }

fun inside(q:Sample,polygon:List<Sample>):Boolean{
    if(polygon.size<3)return false
    var prev=polygon.last()
    var odd=false
    for(p in polygon){
        if((p.y>q.y)!=(prev.y>q.y) && q.x<(prev.x-p.x)*(q.y-p.y)/(prev.y-p.y)+p.x)odd=!odd
        prev=p
    }
    return odd
}
fun intersects(a:Sample,b:Sample,c:Sample,d:Sample):Boolean{
    if(max(a.x,b.x)<min(c.x,d.x)||max(c.x,d.x)<min(a.x,b.x)||
       max(a.y,b.y)<min(c.y,d.y)||max(c.y,d.y)<min(a.y,b.y))return false
    return cross(a,b,c)*cross(a,b,d)<=0 && cross(c,d,a)*cross(c,d,b)<=0
}
fun lasso(items:List<Element>,polygon:List<Sample>):Set<String>{
    if(polygon.size<3)return emptySet()
    val bounds=polygon.bounds()
    return items.filter{item->
        val path=item.outline()
        if(path.isEmpty()||!bounds.overlaps(path.bounds()))return@filter false
        if(inside(path.first(),polygon))return@filter true
        if(item is Figure && item.fill!=null && inside(polygon.first(),path))return@filter true
        for(i in 1 until path.size){
            var prev=polygon.last()
            for(q in polygon){
                if(intersects(path[i-1],path[i],prev,q))return@filter true
                prev=q
            }
        }
        false
    }.mapTo(linkedSetOf()){it.id}
}
fun pick(items:List<Element>,q:Sample,r:Float):Set<String>{
    val hit=items.lastOrNull{it.hit(q,q,r)||(it is Figure && inside(q,it.outline()))}
    return if(hit==null) emptySet() else setOf(hit.id)
}
fun List<Element>.selectedBounds(ids:Set<String>):Bounds?{
    if(ids.isEmpty())return null
    val paths=filter{it.id in ids}.map{it.outline().bounds().pad(it.width/2)}
    return if(paths.isEmpty())null else paths.flatMap{it.corners()}.bounds()
}

enum class Handle { Move, Scale, Rotate }
data class Drag(val start:Sample,val box:Bounds,val handle:Handle){
    fun motion(q:Sample):Motion{
        val pivot=box.center
        return when(handle){
            Handle.Move->Motion(pivot,q.x-start.x,q.y-start.y)
            Handle.Scale->Motion(pivot,scale=(q.distance(pivot)/max(.01f,start.distance(pivot))).coerceIn(.08f,12f))
            Handle.Rotate->Motion(pivot,angle=pivot.angleTo(q)-pivot.angleTo(start))
        }
    }
}
