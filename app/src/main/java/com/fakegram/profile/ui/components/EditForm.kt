package com.fakegram.profile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

// Small building blocks shared by every edit sheet in the app.

@Composable
fun SheetField(
    label: String, key: Long, initial: String, modifier: Modifier = Modifier, singleLine: Boolean = true, onChange: (String) -> Unit
) {
    // The box keeps its own text while you type, so what you see never jumps when the saved copy updates.
    var text by remember(key) { mutableStateOf(initial) }
    OutlinedTextField(
        value = text, onValueChange = { text = it; onChange(it) }, label = { Text(label) },
        singleLine = singleLine, modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun SheetToggle(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!on) }, verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), fontSize = 16.sp)
        Switch(checked = on, onCheckedChange = onChange)
    }
}

@Composable
fun PictureTile(label: String, uri: String?, modifier: Modifier, shape: androidx.compose.ui.graphics.Shape, onPick: () -> Unit) {
    Box(
        modifier.clip(shape).background(Color(0xFF3A3A3A)).clickable(onClick = onPick),
        contentAlignment = Alignment.Center
    ) {
        if (uri != null) AsyncImage(uri, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Person, null, tint = Color(0xFFAAAAAA), modifier = Modifier.size(20.dp))
            Text(label, color = Color(0xFFAAAAAA), fontSize = 11.sp)
        }
    }
}
