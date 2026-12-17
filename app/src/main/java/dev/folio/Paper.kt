package dev.folio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*

import android.graphics.Canvas as NativeCanvas
import android.graphics.Paint

fun drawPaper(c:NativeCanvas,w:Float,h:Float,paper:Int,preview:Boolean=false){
    val p=Paint(Paint.ANTI_ALIAS_FLAG)
    p.color=if(paper==1)0xfffff8e6.toInt() else android.graphics.Color.WHITE
    c.drawRect(0f,0f,w,h,p)
    p.color=if(paper==4)0xffaebdcc.toInt() else 0xffdbe5ed.toInt()
    p.strokeWidth=1f
    if(paper<2)return
    if(paper==5){
        p.color=0xffcad8e6.toInt()
        c.drawLine(24f,90f,w-24f,90f,p)
        c.drawLine(w*.27f,90f,w*.27f,h*.8f,p)
        c.drawLine(24f,h*.8f,w-24f,h*.8f,p)
        p.color=0xffe1e9ef.toInt()
        var y=122f
        while(y<h*.8f-8){c.drawLine(w*.27f,y,w-24f,y,p);y+=32f}
        return
    }
    if(paper==6){
        for(x in 32 until w.toInt() step 32)for(y in 32 until h.toInt() step 32){
            val a=x.toFloat()
            val b=y.toFloat()
            c.drawLine(a-3,b,a+3,b,p)
            c.drawLine(a,b-3,a,b+3,p)
        }
        return
    }
    if(paper==7){
        fun rule(index:Int){
            p.strokeWidth=if(index%40==0).85f else .42f
            p.color=if(index%40==0)0xffa4c4de.toInt() else 0xffd9e8f4.toInt()
        }
        for(y in 4 until h.toInt() step 4){rule(y);c.drawLine(0f,y.toFloat(),w,y.toFloat(),p)}
        for(x in 4 until w.toInt() step 4){rule(x);c.drawLine(x.toFloat(),0f,x.toFloat(),h,p)}
        return
    }
    if(preview){
        p.color=0xffadbccd.toInt()
        p.strokeWidth=2.4f
    }
    val step=if(paper==2)36 else 24
    for(y in step until h.toInt() step step){
        if(paper==4)for(x in step until w.toInt() step step)c.drawCircle(x.toFloat(),y.toFloat(),if(preview)3.5f else 1.45f,p)
        else c.drawLine(0f,y.toFloat(),w,y.toFloat(),p)
    }
    if(paper==3)for(x in step until w.toInt() step step)c.drawLine(x.toFloat(),0f,x.toFloat(),h,p)
}
@Composable fun PreviewPage(b:Book,page:Page,modifier:Modifier,preview:Boolean=false){
    Box(modifier.aspectRatio(b.width/b.height).shadow(3.dp).drawWithCache{
        val picture=android.graphics.Picture()
        val canvas=picture.beginRecording(b.width.toInt(),b.height.toInt())
        if(preview){
            canvas.scale(3f,3f)
            drawPaper(canvas,b.width/3,b.height/3,page.paper,true)
        }else drawPaper(canvas,b.width,b.height,page.paper)
        page.lines.forEach{it.render().draw(canvas)}
        picture.endRecording()
        onDrawBehind{
            drawIntoCanvas{it.nativeCanvas.drawPicture(picture,android.graphics.RectF(0f,0f,size.width,size.height))}
        }
    })
}




