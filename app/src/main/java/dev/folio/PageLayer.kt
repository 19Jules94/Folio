package dev.folio

import android.graphics.Canvas
import android.graphics.Picture
import android.graphics.RenderNode
import androidx.annotation.RequiresApi

// Keep the paper and committed paths in a display list. Never rasterize at one zoom level.
@RequiresApi(29)
internal class PageLayer {
    private val node=RenderNode("Folio page")
    fun draw(canvas:Canvas,frame:Picture,dirty:Boolean){
        if(dirty||!node.hasDisplayList()){
            node.setPosition(0,0,frame.width,frame.height)
            val recording=node.beginRecording()
            try { recording.drawPicture(frame) } finally { node.endRecording() }
        }
        canvas.drawRenderNode(node)
    }
}
