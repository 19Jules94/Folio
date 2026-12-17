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

fun drawPaper(c:NativeCanvas,w:Float,h:Float,paper:Int){
    val p=Paint(Paint.ANTI_ALIAS_FLAG)
    p.color=if(paper==1)0xfffff8e6.toInt() else android.graphics.Color.WHITE
    c.drawRect(0f,0f,w,h,p)
    p.color=if(paper==4)0xffaebdcc.toInt() else 0xffdbe5ed.toInt()
    p.strokeWidth=1f
    if(paper<2)return
    val step=if(paper==2)36 else 24
    for(y in step until h.toInt() step step){
        if(paper==4)for(x in step until w.toInt() step step)c.drawCircle(x.toFloat(),y.toFloat(),1.45f,p)
        else c.drawLine(0f,y.toFloat(),w,y.toFloat(),p)
    }
    if(paper==3)for(x in step until w.toInt() step step)c.drawLine(x.toFloat(),0f,x.toFloat(),h,p)
}
@Composable fun PreviewPage(b:Book,page:Page,modifier:Modifier){
    Box(modifier.aspectRatio(b.width/b.height).shadow(3.dp).drawWithCache{
        val picture=android.graphics.Picture()
        val canvas=picture.beginRecording(b.width.toInt(),b.height.toInt())
        drawPaper(canvas,b.width,b.height,page.paper)
        page.lines.forEach{it.render().draw(canvas)}
        picture.endRecording()
        onDrawBehind{
            drawIntoCanvas{it.nativeCanvas.drawPicture(picture,android.graphics.RectF(0f,0f,size.width,size.height))}
        }
    })
}



