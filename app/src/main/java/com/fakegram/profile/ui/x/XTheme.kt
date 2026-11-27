package com.fakegram.profile.ui.x

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fakegram.profile.data.XProfileEntity
import com.fakegram.profile.media.MediaStorage
import com.fakegram.profile.ui.theme.LocalAppFontFamily
import com.fakegram.profile.ui.theme.inAppFont
import com.fakegram.profile.ui.util.formatCount
import com.fakegram.profile.ui.theme.LocalStoryframeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The colours of the X app, in its dark ("lights out") and light looks. */
class XColors(val bg: Color, val text: Color, val sub: Color, val line: Color, val blue: Color, val card: Color)

@Composable
fun xColors(): XColors =
    if (LocalStoryframeColors.current.isDark) {
        XColors(Color(0xFF000000), Color(0xFFE7E9EA), Color(0xFF71767B), Color(0xFF2F3336), Color(0xFF1D9BF0), Color(0xFF16181C))
    } else {
        XColors(Color(0xFFFFFFFF), Color(0xFF0F1419), Color(0xFF536471), Color(0xFFEFF3F4), Color(0xFF1D9BF0), Color(0xFFF7F9F9))
    }

/** "12" + 3 real likes -> "15"; "11K" stays "11K"; blank + nothing -> "". */
fun shownCount(base: String, real: Int): String {
    val plain = base.trim().toLongOrNull()
    return when {
        plain != null -> formatCount((plain + real).toString()).takeIf { plain + real > 0 } ?: ""
        base.isBlank() -> if (real > 0) real.toString() else ""
        else -> formatCount(base)
    }
}

fun verifiedColor(kind: Int): Color? = when (kind) {
    1 -> Color(0xFF1D9BF0)
    2 -> Color(0xFFE2B719)
    3 -> Color(0xFF829AAB)
    else -> null
}

@Composable
fun VerifiedBadge(kind: Int, size: Dp = 18.dp) {
    val color = verifiedColor(kind) ?: return
    Icon(Icons.Filled.Verified, "Verified", tint = color, modifier = Modifier.size(size))
}

@Composable
fun XAvatar(profile: XProfileEntity?, size: Dp, modifier: Modifier = Modifier) {
    val seed = (profile?.handle ?: "?").hashCode()
    val tint = Color.hsv(((seed % 360) + 360) % 360f, 0.35f, 0.55f)
    Box(modifier.size(size).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
        if (profile?.avatarUri != null) AsyncImage(profile.avatarUri, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Text(
            (profile?.displayName?.ifBlank { profile.handle } ?: "?").take(1).uppercase(),
            color = Color.White, fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.SemiBold
        )
    }
}

/** Hashtags, @mentions and links in blue, like X. */
fun linkedText(text: String, blue: Color): AnnotatedString = buildAnnotatedString {
    val pattern = Regex("([#@][\\p{L}\\p{N}_]+|https?://\\S+)")
    var last = 0
    for (m in pattern.findAll(text)) {
        append(text.substring(last, m.range.first))
        withStyle(SpanStyle(color = blue)) { append(m.value) }
        last = m.range.last + 1
    }
    append(text.substring(last))
}

/** Picks pictures and copies them into the app, without any crop step. */
@Composable
fun rememberPhotosPicker(max: Int, onPicked: (List<String>) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(max)) { uris: List<Uri> ->
        if (uris.isNotEmpty()) scope.launch { onPicked(copyAll(context, uris)) }
    }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

@Composable
fun rememberPhotoPicker(onPicked: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch { copyAll(context, listOf(uri)).firstOrNull()?.let(onPicked) }
    }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

private suspend fun copyAll(context: Context, uris: List<Uri>): List<String> = withContext(Dispatchers.IO) {
    uris.mapNotNull { MediaStorage.copyToInternal(context, it) }
}
