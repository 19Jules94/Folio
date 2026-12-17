package dev.folio

// Deltas keep only affected objects. Unchanged paths retain their identity.
class History {
    private data class Edit(val before:List<IndexedValue<Element>>,val after:List<IndexedValue<Element>>){
        fun apply(lines:List<Element>,forward:Boolean)=lines.toMutableList().apply {
            (if(forward) before else after).asReversed().forEach{removeAt(it.index)}
            (if(forward) after else before).forEach{add(it.index,it.value)}
        }
    }
    private val past=ArrayDeque<Edit>()
    private val future=ArrayDeque<Edit>()
    val canUndo get()=past.isNotEmpty()
    val canRedo get()=future.isNotEmpty()

    fun record(old:List<Element>,next:List<Element>):List<Element>{
        if(old==next)return old
        val before=old.withIndex().filter{it.value!==next.getOrNull(it.index)}
        val after=next.withIndex().filter{it.value!==old.getOrNull(it.index)}
        future.clear()
        if(past.size>=100)past.removeFirst()
        past.addLast(Edit(before,after))
        return next
    }
    fun edit(lines:List<Element>,line:Element?,removed:Set<String>)=
        record(lines,if(line!=null)lines+line else lines.filterNot{it.id in removed})
    fun convert(lines:List<Element>,original:Line,figure:Figure):List<Element>{
        val raw=edit(lines,original,emptySet())
        return record(raw,lines+figure)
    }
    fun undo(lines:List<Element>)=past.removeLast().also(future::addLast).apply(lines,false)
    fun redo(lines:List<Element>)=future.removeLast().also(past::addLast).apply(lines,true)
}
