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

import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.platform.LocalContext

@Composable private fun previewDesk():Desk{
    val context=LocalContext.current
    return remember{ Desk(Store.get(context)) }
}
@Preview(widthDp=1200,heightDp=760)
@Composable fun LibraryPreview()=Theme(false){
    LibraryScreen(Library(books=listOf(Book("Studio"),Book("Field notes",cover=1))),previewDesk(),{},{})
}
@Preview(widthDp=1080,heightDp=720)
@Composable fun EditorPreview()=Theme(false){
    Editor(Book("Studio"),Prefs(),previewDesk()){}
}
