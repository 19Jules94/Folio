package dev.folio

// Positions in paper coordinates, jitter radius in density independent screen units.
class Hold {
    private var anchor:Sample?=null
    var count=0
        private set
    fun restart(point:Sample,size:Int,unit:Float):Boolean{
        val moved=anchor?.distance(point)?.let{it>6f*unit}?:true
        if(!moved && (count>=4 || size<4))return false
        anchor=point
        count=size
        return true
    }
    fun clear(){anchor=null;count=0}
}

// Remove the stationary tail only from the copy submitted to recognition.
fun List<Sample>.forRecognition(end:Int=size):List<Sample>{
    if(end<4)return emptyList()
    val path=take(end)
    val box=path.bounds()
    val radius=maxOf(box.width,box.height)*.008f
    val reduced=ArrayList<Sample>()
    for(point in path)if(reduced.isEmpty()||reduced.last().distance(point)>radius)reduced+=point
    return if(reduced.size<4)path else reduced
}

fun Line.asFigure():Figure?=Recognizer.recognize(points.forRecognition())?.figure?.copy(
    id=id,color=color,width=width,alpha=alpha
)
