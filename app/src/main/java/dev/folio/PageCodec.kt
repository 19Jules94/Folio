package dev.folio

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

@Serializable private data class LegacyPage(val paper:Int,val id:String,val lines:List<Line>,val revision:Int=1)

internal val codec=Json { encodeDefaults=true; ignoreUnknownKeys=true }

internal fun decodePage(data:String):Page=decodePage(codec.parseToJsonElement(data).jsonObject)

internal fun decodePage(tree:JsonObject,json:Json=codec):Page{
    return when(tree["revision"]?.jsonPrimitive?.int ?: 1){
        1 -> json.decodeFromJsonElement<LegacyPage>(tree).let{Page(it.paper,it.id,it.lines)}
        2 -> {
            require("elements" in tree)
            json.decodeFromJsonElement<Page>(tree)
        }
        else -> error("Unsupported page revision")
    }
}
