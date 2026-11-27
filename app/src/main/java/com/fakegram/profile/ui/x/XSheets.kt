package com.fakegram.profile.ui.x

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fakegram.profile.data.XPostEntity
import com.fakegram.profile.data.XProfileEntity
import com.fakegram.profile.data.imageList
import com.fakegram.profile.ui.components.PictureTile
import com.fakegram.profile.ui.components.SheetField
import com.fakegram.profile.ui.components.SheetToggle

private val Blue = Color(0xFF1D9BF0)

/** Pick which account something is from: a row of faces. */
@Composable
fun AccountChips(profiles: List<XProfileEntity>, selectedId: Long, onPick: (Long) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        profiles.forEach { p ->
            val on = p.id == selectedId
            Row(
                Modifier.clip(RoundedCornerShape(50)).border(if (on) 2.dp else 1.dp, if (on) Blue else Color(0x55888888), RoundedCornerShape(50))
                    .clickable { onPick(p.id) }.padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                XAvatar(p, 34.dp)
                Spacer(Modifier.width(8.dp))
                Text("@${p.handle}", fontSize = 14.sp, maxLines = 1)
            }
        }
    }
}

/** "Which account am I?" like the real app's account list. */
@Composable
fun XSwitcherSheet(
    profiles: List<XProfileEntity>, activeId: Long, onPick: (Long) -> Unit,
    onNew: () -> Unit, onEditActive: () -> Unit, onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 20.dp)) {
            Text("Accounts", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            profiles.forEach { p ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(p.id); onDismiss() }.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    XAvatar(p, 44.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.displayName.ifBlank { p.handle }, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                            Spacer(Modifier.width(2.dp))
                            VerifiedBadge(p.verified, 16.dp)
                        }
                        Text("@${p.handle}", fontSize = 14.sp, color = Color(0xFF71767B), maxLines = 1)
                    }
                    if (p.id == activeId) Icon(Icons.Filled.Check, "Current", tint = Blue)
                }
            }
            Row(Modifier.fillMaxWidth().clickable { onNew() }.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Add, null, tint = Blue, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(14.dp))
                Text("Create a new account", color = Blue, fontSize = 16.sp)
            }
            if (profiles.isNotEmpty()) {
                TextButton(onClick = { onDismiss(); onEditActive() }, modifier = Modifier.padding(horizontal = 12.dp)) { Text("Edit the current account") }
            }
        }
    }
}

@Composable
fun NewAccountDialog(onCreate: (name: String, handle: String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("@handle (optional)") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { onCreate(name, handle) }, enabled = name.isNotBlank() || handle.isNotBlank()) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** Write a post or a reply as one of your accounts. In Edit mode it also lets you decide how old the post looks. */
@Composable
fun XComposeSheet(
    profiles: List<XProfileEntity>, startAs: Long, replyTo: Long, edit: Boolean,
    onPost: (authorId: Long, text: String, images: List<String>, timeText: String) -> Unit, onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var author by remember { mutableStateOf(startAs) }
    var text by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("now") }
    var images by remember { mutableStateOf<List<String>>(emptyList()) }
    val pick = rememberPhotosPicker(4) { added -> images = (images + added).take(4) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(horizontal = 18.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (replyTo != 0L) "Reply" else "New post", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Post as", fontSize = 13.sp, color = Color(0xFF71767B))
            AccountChips(profiles, author) { author = it }
            OutlinedTextField(
                value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(if (replyTo != 0L) "Post your reply" else "What is happening?!") }, minLines = 3
            )
            if (images.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    images.forEachIndexed { i, path ->
                        Box(Modifier.size(84.dp).clip(RoundedCornerShape(12.dp))) {
                            AsyncImage(path, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            Icon(
                                Icons.Filled.Close, "Remove", tint = Color.White,
                                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp).clip(CircleShape).background(Color(0x99000000))
                                    .clickable { images = images.filterIndexed { j, _ -> j != i } }.padding(3.dp)
                            )
                        }
                    }
                }
            }
            if (edit) SheetField("How old does it look? (like 52m)", 0L, time) { time = it }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = pick, enabled = images.size < 4) { Text("Add pictures") }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { onPost(author, text, images, time.ifBlank { "now" }); onDismiss() },
                    enabled = text.isNotBlank() || images.isNotEmpty()
                ) { Text(if (replyTo != 0L) "Reply" else "Post") }
            }
        }
    }
}

/** Everything about one post in one place; each change is saved as you type. */
@Composable
fun XPostEditSheet(
    post: XPostEntity, profiles: List<XProfileEntity>,
    update: ((XPostEntity) -> XPostEntity) -> Unit, onOpen: (() -> Unit)?, onDelete: () -> Unit, onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val addPictures = rememberPhotosPicker(4) { added -> update { it.copy(images = (it.imageList + added).take(4).joinToString("|")) } }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(horizontal = 18.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Edit post", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (onOpen != null) OutlinedButton(onClick = { onDismiss(); onOpen() }, modifier = Modifier.fillMaxWidth()) { Text("Open post and replies") }
            Text("From", fontSize = 13.sp, color = Color(0xFF71767B))
            AccountChips(profiles, post.authorId) { id -> update { it.copy(authorId = id) } }
            SheetField("Post", post.id, post.text, singleLine = false) { t -> update { it.copy(text = t) } }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SheetField("Time (52m, 18h, 23 Nov 24)", post.id, post.timeText, Modifier.weight(1f)) { t -> update { it.copy(timeText = t) } }
                SheetField("Translated from", post.id, post.translatedFrom, Modifier.weight(1f)) { t -> update { it.copy(translatedFrom = t) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SheetField("Replies", post.id, post.replyText, Modifier.weight(1f)) { t -> update { it.copy(replyText = t) } }
                SheetField("Reposts", post.id, post.repostText, Modifier.weight(1f)) { t -> update { it.copy(repostText = t) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SheetField("Likes", post.id, post.likeText, Modifier.weight(1f)) { t -> update { it.copy(likeText = t) } }
                SheetField("Views", post.id, post.viewText, Modifier.weight(1f)) { t -> update { it.copy(viewText = t) } }
            }
            Text("Pictures", fontSize = 13.sp, color = Color(0xFF71767B))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                post.imageList.forEachIndexed { i, path ->
                    Box(Modifier.size(84.dp).clip(RoundedCornerShape(12.dp))) {
                        AsyncImage(path, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        Icon(
                            Icons.Filled.Close, "Remove", tint = Color.White,
                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp).clip(CircleShape).background(Color(0x99000000))
                                .clickable { update { cur -> cur.copy(images = cur.imageList.filterIndexed { j, _ -> j != i }.joinToString("|")) } }.padding(3.dp)
                        )
                    }
                }
                if (post.imageList.size < 4) {
                    Box(Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, Color(0x55888888), RoundedCornerShape(12.dp)).clickable(onClick = addPictures), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Add, "Add pictures", tint = Blue, modifier = Modifier.size(30.dp))
                    }
                }
            }
            HorizontalDivider()
            SheetToggle("Pinned", post.pinned) { on -> update { it.copy(pinned = on) } }
            SheetToggle("Shows as an ad", post.isAd) { on -> update { it.copy(isAd = on) } }
            HorizontalDivider()
            TextButton(onClick = onDelete) { Text("Delete post", color = Color(0xFFFF453A), fontSize = 16.sp) }
        }
    }
}

/** An account's whole profile: pictures, texts, counts and the check mark. */
@Composable
fun XProfileEditSheet(
    profile: XProfileEntity, update: ((XProfileEntity) -> XProfileEntity) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pickAvatar = rememberPhotoPicker { p -> update { it.copy(avatarUri = p) } }
    val pickBanner = rememberPhotoPicker { p -> update { it.copy(bannerUri = p) } }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(horizontal = 18.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Edit account", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                PictureTile("Picture", profile.avatarUri, Modifier.size(84.dp), CircleShape, pickAvatar)
                PictureTile("Banner", profile.bannerUri, Modifier.weight(1f).aspectRatio(3f), RoundedCornerShape(10.dp), pickBanner)
            }
            SheetField("Name", profile.id, profile.displayName) { t -> update { it.copy(displayName = t) } }
            SheetField("@handle", profile.id, profile.handle) { t -> update { it.copy(handle = t.trim().trimStart('@')) } }
            SheetField("Label (like Fan account)", profile.id, profile.label) { t -> update { it.copy(label = t) } }
            SheetField("Bio", profile.id, profile.bio, singleLine = false) { t -> update { it.copy(bio = t) } }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SheetField("Location", profile.id, profile.location, Modifier.weight(1f)) { t -> update { it.copy(location = t) } }
                SheetField("Link", profile.id, profile.link, Modifier.weight(1f)) { t -> update { it.copy(link = t) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SheetField("Joined", profile.id, profile.joinedText, Modifier.weight(1f)) { t -> update { it.copy(joinedText = t) } }
                SheetField("Born", profile.id, profile.bornText, Modifier.weight(1f)) { t -> update { it.copy(bornText = t) } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SheetField("Following", profile.id, profile.followingText, Modifier.weight(1f)) { t -> update { it.copy(followingText = t) } }
                SheetField("Followers", profile.id, profile.followersText, Modifier.weight(1f)) { t -> update { it.copy(followersText = t) } }
            }
            Text("Check mark", fontSize = 13.sp, color = Color(0xFF71767B))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("None" to 0, "Blue" to 1, "Gold" to 2, "Grey" to 3).forEach { (label, kind) ->
                    val on = profile.verified == kind
                    Text(
                        label, color = if (on) Color.White else Color(0xFF71767B), fontSize = 14.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (on) Blue else Color(0x22888888)).clickable { update { it.copy(verified = kind) } }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
            HorizontalDivider()
            TextButton(onClick = onDelete) { Text("Delete account and its posts", color = Color(0xFFFF453A), fontSize = 16.sp) }
        }
    }
}

/** Paste a list of replies, one per line: `handle: what they said`. */
@Composable
fun PasteRepliesDialog(onAdd: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Paste replies") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("One per line, like:\nbritbradley: Used to be the best couple btw.\nnotblairwaldrof: OH IM FEELING HIM.", fontSize = 13.sp, color = Color(0xFF71767B))
                OutlinedTextField(value = text, onValueChange = { text = it }, minLines = 5, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { onAdd(text); onDismiss() }, enabled = text.isNotBlank()) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
