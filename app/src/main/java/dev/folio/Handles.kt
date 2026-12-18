package dev.folio

import android.graphics.*

class Handles(private val box:Bounds,private val unit:Float){
    private val padded=box.pad(9*unit)
    private val corners=padded.corners()
    private val rotation=Sample(box.center.x,padded.top-28*unit)
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    fun begin(q:Sample):Drag?{
        val handle=when{
            rotation.distance(q)<14*unit->Handle.Rotate
            corners.any{it.distance(q)<13*unit}->Handle.Scale
            padded.contains(q)->Handle.Move
            else->return null
        }
        return Drag(q,box,handle)
    }
    fun draw(c:Canvas){
        paint.strokeWidth=1.25f*unit
        paint.style=Paint.Style.STROKE
        paint.color=0xff007aff.toInt()
        c.drawRect(padded.left,padded.top,padded.right,padded.bottom,paint)
        c.drawLine(rotation.x,rotation.y,rotation.x,padded.top,paint)
        for(p in corners+rotation){
            val r=if(p==rotation)6*unit else 5*unit
            paint.style=Paint.Style.FILL
            paint.color=Color.WHITE
            c.drawCircle(p.x,p.y,r,paint)
            paint.style=Paint.Style.STROKE
            paint.color=0xff007aff.toInt()
            c.drawCircle(p.x,p.y,r,paint)
        }
        paint.style=Paint.Style.FILL
        c.drawCircle(rotation.x,rotation.y,3*unit,paint)
    }
}

fun Canvas.applyMotion(m:Motion){
    translate(m.dx,m.dy)
    rotate(Math.toDegrees(m.angle.toDouble()).toFloat(),m.pivot.x,m.pivot.y)
    scale(m.scale,m.scale,m.pivot.x,m.pivot.y)
}
