package dev.folio

import android.graphics.*

fun interface Rendered { fun draw(canvas:Canvas) }

fun Element.render():Rendered=when(this){
    is Line->Rendered(trace()::draw)
    is Figure->{
        val figure=this
        val path=Path()
        val x=center.x
        val y=center.y
        if(kind==Kind.Circle||kind==Kind.Ellipse||kind==Kind.Rounded){
            val r=minOf(w,h)*.16f
            if(kind==Kind.Rounded){
                path.addRoundRect(x-w/2,y-h/2,x+w/2,y+h/2,r,r,Path.Direction.CW)
            }else{
                path.addOval(x-w/2,y-h/2,x+w/2,y+h/2,Path.Direction.CW)
            }
            path.transform(Matrix().apply{setRotate(figure.degrees(),x,y)})
        }else{
            val vertices=outline()
            path.moveTo(vertices.first().x,vertices.first().y)
            vertices.drop(1).forEach{path.lineTo(it.x,it.y)}
            if(kind.closed)path.close()
        }
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{
            strokeWidth=figure.width
            strokeJoin=Paint.Join.ROUND
            strokeCap=Paint.Cap.ROUND
        }
        Rendered{canvas->
            if(fill!=null && kind.closed){
                paint.style=Paint.Style.FILL
                paint.color=fill
                paint.alpha=figure.alpha
                canvas.drawPath(path,paint)
            }
            paint.style=Paint.Style.STROKE
            paint.color=color
            paint.alpha=figure.alpha
            canvas.drawPath(path,paint)
        }
    }
}
