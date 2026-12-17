package dev.folio

import kotlin.math.*

fun Sample.distance(b:Sample)=hypot(x-b.x,y-b.y)
fun Sample.angleTo(b:Sample)=atan2(b.y-y,b.x-x)
fun Sample.rotate(origin:Sample,angle:Float):Sample{
    val u=x-origin.x
    val v=y-origin.y
    return copy(x=origin.x+u*cos(angle)-v*sin(angle),y=origin.y+u*sin(angle)+v*cos(angle))
}
data class Bounds(val left:Float,val top:Float,val right:Float,val bottom:Float){
    val center get()=Sample((left+right)/2,(top+bottom)/2)
    val width get()=right-left
    val height get()=bottom-top
    fun pad(r:Float)=Bounds(left-r,top-r,right+r,bottom+r)
    fun corners()=listOf(Sample(left,top),Sample(right,top),Sample(right,bottom),Sample(left,bottom))
    fun contains(q:Sample)=q.x in left..right && q.y in top..bottom
    fun overlaps(b:Bounds)=left<=b.right && right>=b.left && top<=b.bottom && bottom>=b.top
}
fun List<Sample>.bounds()=Bounds(minOf{it.x},minOf{it.y},maxOf{it.x},maxOf{it.y})
fun Element.outline():List<Sample>{
    if(this is Line)return points
    this as Figure
    val x=center.x
    val y=center.y
    val a=w/2
    val b=h/2
    val vertices=when(kind){
        Kind.Segment->listOf(Sample(x-a,y),Sample(x+a,y))
        Kind.Arrow->{
            val tip=Sample(x+a,y)
            val head=minOf(w*.28f,maxOf(w*.12f,width*4))
            listOf(Sample(x-a,y),tip,Sample(x+a-head,y-head*.65f),tip,Sample(x+a-head,y+head*.65f))
        }
        Kind.Diamond->listOf(Sample(x,y-b),Sample(x+a,y),Sample(x,y+b),Sample(x-a,y))
        Kind.Hexagon->List(6){i->
            val t=(PI*i/3).toFloat()
            Sample(x+a*cos(t),y+b*sin(t)/.8660254f)
        }
        Kind.Rounded->{
            val radius=min(a,b)*.32f
            List(36){i->
                val angle=(PI/2*(i/9+(i%9)/8f)).toFloat()
                val cx=x+(if(i/9==0||i/9==3)a-radius else radius-a)
                val cy=y+(if(i/9<2)b-radius else radius-b)
                Sample(cx+radius*cos(angle),cy+radius*sin(angle))
            }
        }
        Kind.Rectangle,Kind.Square->Bounds(x-a,y-b,x+a,y+b).corners()
        Kind.Triangle->listOf(Sample(x-a+w*apex,y-b),Sample(x+a,y+b),Sample(x-a,y+b))
        Kind.Circle,Kind.Ellipse->List(96){i->
            val t=(2*PI*i/96).toFloat()
            Sample(x+a*cos(t),y+b*sin(t))
        }
    }.map{it.rotate(center,angle)}
    return if(!kind.closed)vertices else vertices+vertices.first()
}
fun Figure.degrees()=Math.toDegrees(angle.toDouble()).toFloat()

data class Motion(val pivot:Sample,val dx:Float=0f,val dy:Float=0f,val scale:Float=1f,val angle:Float=0f){
    fun map(p:Sample):Sample{
        val q=p.rotate(pivot,angle)
        return p.copy(x=pivot.x+(q.x-pivot.x)*scale+dx,y=pivot.y+(q.y-pivot.y)*scale+dy)
    }
    fun apply(item:Element):Element=when(item){
        is Line->item.copy(points=item.points.map(::map),width=item.width*scale)
        is Figure->item.copy(center=map(item.center),angle=item.angle+angle,w=item.w*scale,h=item.h*scale,width=item.width*scale)
    }
}
fun List<Element>.transform(ids:Set<String>,motion:Motion)=map{if(it.id in ids)motion.apply(it) else it}
fun Element.hit(a:Sample,b:Sample,radius:Float):Boolean=when(this){
    is Line->hit(a,b,radius)
    is Figure->Line(Tool.Ball,color,width,alpha,outline(),id).hit(a,b,radius)
}
