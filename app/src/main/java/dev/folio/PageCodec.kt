package dev.folio

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

@Serializable private data class LegacyPage(val paper:Int,val id:String,val lines:List<Line>)

internal val codec=Json { encodeDefaults=true; ignoreUnknownKeys=true }

internal fun decodePage(data:String):Page{
    val tree=codec.parseToJsonElement(data).jsonObject
    return when(tree["revision"]?.jsonPrimitive?.int ?: 1){
        1 -> codec.decodeFromJsonElement<LegacyPage>(tree).let{Page(it.paper,it.id,it.lines)}
        2 -> {
            require("elements" in tree)
            codec.decodeFromJsonElement<Page>(tree)
        }
        else -> error("Unsupported page revision")
    }
}
