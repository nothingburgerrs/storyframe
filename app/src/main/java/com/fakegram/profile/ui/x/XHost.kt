package com.fakegram.profile.ui.x

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.fakegram.profile.ui.phone.LocalEditMode

/** Which sheet is open on an X screen. */
class XSheetState {
    /** null = closed, 0 = a new post, anything else = a reply to that post. */
    var composeFor by mutableStateOf<Long?>(null)
    var switcher by mutableStateOf(false)
    var newAccount by mutableStateOf(false)
    var editPostId by mutableStateOf<Long?>(null)
    var editAccountId by mutableStateOf<Long?>(null)
    var pasteFor by mutableStateOf<Long?>(null)
}

@Composable
fun rememberXSheets(): XSheetState = remember { XSheetState() }

/** Draws whichever sheet [s] says is open: write a post, switch account, edit a post or an account. */
@Composable
fun XSheetsHost(vm: XViewModel, s: XSheetState, onOpenPost: ((Long) -> Unit)?) {
    val profiles by vm.profiles.collectAsStateCompat()
    val posts by vm.posts.collectAsStateCompat()
    val active by vm.active.collectAsStateCompat()
    val edit = LocalEditMode.current

    s.composeFor?.let { replyTo ->
        if (profiles.isEmpty()) {
            // Nobody to post as yet: ask for an account first.
            androidx.compose.runtime.LaunchedEffect(replyTo) {
                s.composeFor = null
                s.newAccount = true
            }
        } else {
            XComposeSheet(
                profiles = profiles, startAs = active?.id ?: profiles.first().id, replyTo = replyTo, edit = edit,
                onPost = { author, text, images, time -> vm.createPost(author, text, images, replyTo, time) },
                onDismiss = { s.composeFor = null }
            )
        }
    }
    if (s.switcher) {
        XSwitcherSheet(
            profiles = profiles, activeId = active?.id ?: -1L, onPick = { vm.switchTo(it) },
            onNew = { s.switcher = false; s.newAccount = true },
            onEditActive = { s.editAccountId = active?.id },
            onDismiss = { s.switcher = false }
        )
    }
    if (s.newAccount) {
        NewAccountDialog(
            onCreate = { name, handle -> vm.createProfile(name, handle) { id -> vm.switchTo(id) }; s.newAccount = false },
            onDismiss = { s.newAccount = false }
        )
    }
    s.editPostId?.let { id ->
        posts.firstOrNull { it.id == id }?.let { post ->
            XPostEditSheet(
                post = post, profiles = profiles, update = { t -> vm.updatePost(id, t) },
                onOpen = onOpenPost?.let { open -> { open(id) } },
                onDelete = { vm.deletePost(id); s.editPostId = null },
                onDismiss = { s.editPostId = null }
            )
        }
    }
    s.editAccountId?.let { id ->
        profiles.firstOrNull { it.id == id }?.let { profile ->
            XProfileEditSheet(
                profile = profile, update = { t -> vm.updateProfile(id, t) },
                onDelete = { vm.deleteProfile(id); s.editAccountId = null },
                onDismiss = { s.editAccountId = null }
            )
        }
    }
    s.pasteFor?.let { id ->
        PasteRepliesDialog(onAdd = { text -> vm.addRepliesFromText(id, text) }, onDismiss = { s.pasteFor = null })
    }
}

@Composable
private fun <T> StateFlow<T>.collectAsStateCompat(): State<T> = collectAsState()
