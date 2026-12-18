package dev.folio

import kotlinx.serialization.Serializable
import java.util.UUID
import kotlin.math.*

fun uid() = UUID.randomUUID().toString()
fun valid(name:String) = name.trim().length in 1..100
@Serializable data class Folder(val name:String,val id:String=uid())
@Serializable data class Sample(val x:Float,val y:Float,val p:Float=1f,val time:Long=0,val tilt:Float=0f)
@Serializable enum class Tool { Ball, Pen, Pencil, Marker, Eraser }
@Serializable sealed interface Element {
    val id:String
    val color:Int
    val width:Float
    val alpha:Int
}
@Serializable @kotlinx.serialization.SerialName("ink")
data class Line(val tool:Tool,override val color:Int,override val width:Float,override val alpha:Int,
                val points:List<Sample>,override val id:String=uid(),val smoothing:Float=.55f):Element

@Serializable enum class Kind { Segment, Rectangle, Square, Circle, Ellipse, Triangle, Arrow, Diamond, Rounded, Hexagon }
val Kind.closed get()=this!=Kind.Segment&&this!=Kind.Arrow
@Serializable @kotlinx.serialization.SerialName("shape")
data class Figure(val kind:Kind,val center:Sample,val w:Float,val h:Float,val angle:Float=0f,
    override val color:Int=palette.first(),override val width:Float=2.4f,override val alpha:Int=255,
    val fill:Int?=null,override val id:String=uid(),val apex:Float=.5f):Element

fun Element.cloneElement():Element=when(this){
    is Line->copy(id=uid())
    is Figure->copy(id=uid())
}
fun Element.style(c:Int=color,weight:Float=width,opacity:Int=alpha):Element=when(this){
    is Line->copy(color=c,width=weight,alpha=opacity)
    is Figure->copy(color=c,width=weight,alpha=opacity)
}
@Serializable data class Page(val paper:Int=0,val id:String=uid(),@kotlinx.serialization.SerialName("elements") val lines:List<Element> = emptyList(),val revision:Int=2,@kotlinx.serialization.Transient val cold:Boolean=false){
    fun duplicate():Page {check(!cold);return copy(id=uid(),lines=lines.map{it.cloneElement()})}
}
@Serializable data class Book(
    val name:String,val folder:String?=null,val cover:Int=0,val format:Int=0,val landscape:Boolean=false,
    val pages:List<Page> = listOf(Page()),val favorite:Boolean=false,val id:String=uid(),
    val created:Long=System.currentTimeMillis(),val changed:Long=created,
    val lastPage:String?=null,val opened:Long=0,val trashed:Boolean=false,
    val viewport:Viewport?=null
){
    init { require(valid(name) && pages.isNotEmpty()) }
    val width get()=if(landscape) longSide else shortSide
    val height get()=if(landscape) shortSide else longSide
    private val shortSide get()=when(format){1->592f;2->864f;else->840f}
    private val longSide get()=when(format){1->840f;2->1118f;else->1188f}
    fun duplicate():Book {
        val now=System.currentTimeMillis()
        return copy(id=uid(),name=name.take(96)+" (2)",pages=pages.map(Page::duplicate),created=now,changed=now,lastPage=null,opened=0,trashed=false,viewport=null)
    }
}
val palette=listOf(0xff191d26,0xff747982,0xff155aed,0xffd43547,0xff148454,0xffffcf29,0xff7846c9).map{it.toInt()}
@Serializable data class Prefs(
    val theme:Int=0,val finger:Boolean=false,val pressure:Boolean=true,val paper:Int=0,
    val tool:Tool=Tool.Ball,val color:Int=palette.first(),val highlight:Int=palette[5],
    val widths:List<Float> = listOf(2.4f,4f,2f,22f,32f),val recent:List<Int> = emptyList(),
    val list:Boolean=false,val byName:Boolean=false,val mode:Mode=Mode.Ink,val smart:Boolean=true,val shape:Kind=Kind.Rectangle,
    val pen:Int?=null,val pencil:Int?=null,val opacity:List<Int> = listOf(255,255,150,82,255),
    val shapeFill:Int?=null,val defaultTool:Tool?=null,val dockTop:Boolean=false,val favorites:List<Int> = emptyList(),
    val partial:Boolean=false,val pull:Boolean=true,val smoothing:Float=.55f,val delayMs:Long=520L,val defaultLandscape:Boolean=false
){
    val width get()=widths[tool.ordinal]
    val current get()=when(tool){Tool.Marker->highlight;Tool.Pen->pen?:color;Tool.Pencil->pencil?:color;else->color}
    fun paint(c:Int)=copy(color=if(tool==Tool.Ball)c else color,
        pen=if(tool==Tool.Pen)c else pen?:color,pencil=if(tool==Tool.Pencil)c else pencil?:color,highlight=if(tool==Tool.Marker)c else highlight,
        recent=(listOf(c)+recent).distinct().take(6))
    fun resize(w:Float)=copy(widths=widths.mapIndexed{i,v->if(i==tool.ordinal)w else v})
}
@Serializable data class Library(val books:List<Book> = emptyList(),val folders:List<Folder> = emptyList(),val prefs:Prefs=Prefs())

@Serializable data class Viewport(val page:String,val zoom:Float,val x:Float,val y:Float)

data class Transform(val scale:Float,val left:Float,val top:Float){
    fun x(screen:Float)=(screen-left)/scale
    fun y(screen:Float)=(screen-top)/scale
}
fun smooth(a:Float,b:Float)=(a+b)*.5f
fun thickness(tool:Tool,w:Float,p:Float)=w*when(tool){
    Tool.Pen->.35f+1.4f*p.coerceIn(0f,1f)
    Tool.Pencil->.6f+.65f*p.coerceIn(0f,1f)
    else->1f
}
internal fun near(p:Sample,a:Sample,b:Sample,r:Float):Boolean{
    val x=b.x-a.x
    val y=b.y-a.y
    val t=(((p.x-a.x)*x+(p.y-a.y)*y)/max(.000001f,x*x+y*y)).coerceIn(0f,1f)
    val dx=p.x-a.x-t*x
    val dy=p.y-a.y-t*y
    return dx*dx+dy*dy<=r*r
}
fun cross(a:Sample,b:Sample,c:Sample)=(b.x-a.x)*(c.y-a.y)-(b.y-a.y)*(c.x-a.x)
fun Line.hit(a:Sample,b:Sample,radius:Float):Boolean{
    var c=points.first()
    for(d in points){
        val r=radius+thickness(tool,width,max(c.p,d.p))/2
        if(near(a,c,d,r)||near(b,c,d,r)||near(c,a,b,r)||near(d,a,b,r)||
            (cross(a,b,c)*cross(a,b,d)<0 && cross(c,d,a)*cross(c,d,b)<0)) return true
        c=d
    }
    return false
}
