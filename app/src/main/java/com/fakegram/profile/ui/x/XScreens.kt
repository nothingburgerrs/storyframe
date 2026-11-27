package com.fakegram.profile.ui.x

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.fakegram.profile.R
import com.fakegram.profile.StoryframeApp
import com.fakegram.profile.data.XPostEntity
import com.fakegram.profile.data.XReaction
import com.fakegram.profile.data.imageList
import com.fakegram.profile.ui.phone.LocalEditMode

@Composable
private fun rememberXViewModel(): XViewModel {
    val app = LocalContext.current.applicationContext as StoryframeApp
    return viewModel(key = "x", factory = XViewModel.factory(app, app.repository, app.themePreferences))
}

/** Same rule as everywhere: in Edit mode tapping a post edits it, otherwise it opens. */
private fun bodyTap(edit: Boolean, s: XSheetState, id: Long, open: (Long) -> Unit): () -> Unit = { if (edit) s.editPostId = id else open(id) }

// ------------------------------------------------------------------------------------------------
// Home
// ------------------------------------------------------------------------------------------------

/** The timeline: For you shows everything, Following only the accounts the current account follows. */
@Composable
fun XHomeScreen(onOpenPost: (Long) -> Unit, onOpenProfile: (Long) -> Unit) {
    val vm = rememberXViewModel()
    val profiles by vm.profiles.collectAsState()
    val posts by vm.posts.collectAsState()
    val reactions by vm.reactions.collectAsState()
    val follows by vm.follows.collectAsState()
    val active by vm.active.collectAsState()
    val loaded by vm.loaded.collectAsState()
    val c = xColors()
    val edit = LocalEditMode.current
    val sheets = rememberXSheets()
    var tab by rememberSaveable { mutableStateOf(0) }
    val world = XWorld(profiles, posts, reactions, active?.id ?: -1L)

    val everything = posts.filter { it.replyToId == 0L }
    val followed = follows.filter { it.followerId == active?.id }.map { it.followeeId }.toSet() + (active?.id ?: -1L)
    val feed = if (tab == 0) everything else everything.filter { it.authorId in followed }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                XAvatar(active, 34.dp, Modifier.clickable { sheets.switcher = true })
                Spacer(Modifier.weight(1f))
                Icon(painterResource(R.drawable.ic_twitter_bird), "Twitter", tint = c.blue, modifier = Modifier.size(width = 30.dp, height = 25.dp))
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.size(34.dp))
            }
            Row(Modifier.fillMaxWidth()) {
                listOf("For you", "Following").forEachIndexed { i, label ->
                    Column(Modifier.weight(1f).clickable { tab = i }.padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, color = if (tab == i) c.text else c.sub, fontSize = 15.sp, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Medium)
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.width(56.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (tab == i) c.blue else Color.Transparent))
                    }
                }
            }
            HorizontalDivider(color = c.line)

            if (loaded && profiles.isEmpty()) {
                Column(Modifier.weight(1f).fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("Welcome", color = c.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Make your first account to start posting.", color = c.sub, fontSize = 15.sp)
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { sheets.newAccount = true }) { Text("Create an account") }
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    if (feed.isEmpty()) item {
                        Text(
                            if (tab == 1) "Follow accounts to see their posts here." else if (edit) "No posts yet. Tap + to write one." else "No posts yet.",
                            color = c.sub, fontSize = 15.sp, modifier = Modifier.padding(24.dp)
                        )
                    }
                    items(feed, key = { it.id }) { post ->
                        Column {
                            XPostCard(
                                post = post, world = world, c = c,
                                onBody = bodyTap(edit, sheets, post.id, onOpenPost), onAuthor = onOpenProfile,
                                onReply = { sheets.composeFor = post.id },
                                onLike = { vm.toggleReaction(post.id, XReaction.LIKE) },
                                onRepost = { vm.toggleReaction(post.id, XReaction.REPOST) },
                                onBookmark = { vm.toggleReaction(post.id, XReaction.BOOKMARK) }
                            )
                            HorizontalDivider(color = c.line)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().background(c.bg).navigationBarsPadding().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Icon(Icons.Filled.Home, null, tint = c.text, modifier = Modifier.size(28.dp))
                Icon(Icons.Outlined.Search, null, tint = c.text, modifier = Modifier.size(28.dp))
                Icon(Icons.Outlined.NotificationsNone, null, tint = c.text, modifier = Modifier.size(28.dp))
                Icon(Icons.Outlined.MailOutline, null, tint = c.text, modifier = Modifier.size(28.dp))
            }
        }
        Box(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 18.dp, bottom = 70.dp).size(58.dp).clip(CircleShape).background(c.blue)
                .clickable { sheets.composeFor = 0L },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Add, "New post", tint = Color.White, modifier = Modifier.size(30.dp)) }
    }
    XSheetsHost(vm, sheets, onOpenPost)
}

// ------------------------------------------------------------------------------------------------
// One post and its replies
// ------------------------------------------------------------------------------------------------

@Composable
fun XPostScreen(postId: Long, onBack: () -> Unit, onOpenProfile: (Long) -> Unit, onOpenPost: (Long) -> Unit) {
    val vm = rememberXViewModel()
    val profiles by vm.profiles.collectAsState()
    val posts by vm.posts.collectAsState()
    val reactions by vm.reactions.collectAsState()
    val active by vm.active.collectAsState()
    val c = xColors()
    val edit = LocalEditMode.current
    val sheets = rememberXSheets()
    val world = XWorld(profiles, posts, reactions, active?.id ?: -1L)
    val post = posts.firstOrNull { it.id == postId }
    val replies = world.repliesTo(postId)

    // People who wrote a reply but have no picture yet; Edit mode offers to fill them in.
    val missing = replies.mapNotNull { r -> world.author(r) }.filter { it.avatarUri == null }.distinctBy { it.id }
    val assign = rememberPhotosPicker(30) { paths ->
        missing.zip(paths).forEach { (person, path) -> vm.updateProfile(person.id) { it.copy(avatarUri = path) } }
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = c.text, modifier = Modifier.size(44.dp).clickable(onClick = onBack).padding(10.dp))
                Text("Post", color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = c.line)
            if (post == null) {
                Text("This post is gone.", color = c.sub, modifier = Modifier.padding(24.dp))
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    item {
                        XPostCard(
                            post = post, world = world, c = c, big = true,
                            onBody = { if (edit) sheets.editPostId = post.id }, onAuthor = onOpenProfile,
                            onReply = { sheets.composeFor = post.id },
                            onLike = { vm.toggleReaction(post.id, XReaction.LIKE) },
                            onRepost = { vm.toggleReaction(post.id, XReaction.REPOST) },
                            onBookmark = { vm.toggleReaction(post.id, XReaction.BOOKMARK) }
                        )
                        HorizontalDivider(color = c.line)
                    }
                    if (edit) item {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { sheets.pasteFor = post.id }, modifier = Modifier.fillMaxWidth()) { Text("Paste replies") }
                            if (missing.isNotEmpty()) {
                                Text("${missing.size} ${if (missing.size == 1) "person has" else "people have"} no picture yet", color = c.sub, fontSize = 13.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    missing.take(8).forEach { XAvatar(it, 34.dp, Modifier.clickable { sheets.editAccountId = it.id }) }
                                    Spacer(Modifier.weight(1f))
                                    OutlinedButton(onClick = assign) { Text("Pick photos in order") }
                                }
                            }
                        }
                        HorizontalDivider(color = c.line)
                    }
                    if (replies.isEmpty()) item { Text("No replies yet.", color = c.sub, fontSize = 15.sp, modifier = Modifier.padding(24.dp)) }
                    items(replies, key = { it.id }) { reply ->
                        Column {
                            XPostCard(
                                post = reply, world = world, c = c,
                                onBody = bodyTap(edit, sheets, reply.id, onOpenPost), onAuthor = onOpenProfile,
                                onReply = { sheets.composeFor = reply.id },
                                onLike = { vm.toggleReaction(reply.id, XReaction.LIKE) },
                                onRepost = { vm.toggleReaction(reply.id, XReaction.REPOST) },
                                onBookmark = { vm.toggleReaction(reply.id, XReaction.BOOKMARK) }
                            )
                            HorizontalDivider(color = c.line)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clickable { sheets.composeFor = post.id }.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    XAvatar(active, 32.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Post your reply", color = c.sub, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Text("Reply", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(50)).background(c.blue).padding(horizontal = 16.dp, vertical = 7.dp))
                }
            }
        }
    }
    XSheetsHost(vm, sheets, null)
}

// ------------------------------------------------------------------------------------------------
// A profile
// ------------------------------------------------------------------------------------------------

@Composable
fun XProfileScreen(profileId: Long, onBack: () -> Unit, onOpenPost: (Long) -> Unit, onOpenProfile: (Long) -> Unit) {
    val vm = rememberXViewModel()
    val profiles by vm.profiles.collectAsState()
    val posts by vm.posts.collectAsState()
    val reactions by vm.reactions.collectAsState()
    val follows by vm.follows.collectAsState()
    val active by vm.active.collectAsState()
    val c = xColors()
    val edit = LocalEditMode.current
    val sheets = rememberXSheets()
    var tab by rememberSaveable { mutableStateOf(0) }
    val world = XWorld(profiles, posts, reactions, active?.id ?: -1L)
    val profile = profiles.firstOrNull { it.id == profileId }
    val mine = profile != null && profile.id == active?.id
    val following = follows.any { it.followerId == active?.id && it.followeeId == profileId }
    val followsYou = follows.any { it.followerId == profileId && it.followeeId == active?.id }

    val mine_ = posts.filter { it.authorId == profileId }
    val shown: List<XPostEntity> = when (tab) {
        0 -> mine_.filter { it.replyToId == 0L }.sortedByDescending { it.pinned }
        1 -> mine_.filter { it.replyToId != 0L }
        else -> mine_.filter { it.imageList.isNotEmpty() }
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        if (profile == null) {
            Column(Modifier.statusBarsPadding()) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = c.text, modifier = Modifier.padding(8.dp).size(44.dp).clickable(onClick = onBack).padding(10.dp))
                Text("This account doesn't exist.", color = c.sub, modifier = Modifier.padding(24.dp))
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                item {
                    Box(Modifier.fillMaxWidth()) {
                        Box(Modifier.fillMaxWidth().aspectRatio(3f).background(Color(0xFF333639)).clickable(enabled = edit) { sheets.editAccountId = profile.id }) {
                            if (profile.bannerUri != null) AsyncImage(profile.bannerUri, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White,
                            modifier = Modifier.statusBarsPadding().padding(10.dp).size(38.dp).clip(CircleShape).background(Color(0x99000000)).clickable(onClick = onBack).padding(8.dp)
                        )
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.Top) {
                        XAvatar(profile, 78.dp, Modifier.offset(y = (-39).dp).border(4.dp, c.bg, CircleShape).clickable(enabled = edit) { sheets.editAccountId = profile.id })
                        Spacer(Modifier.weight(1f))
                        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (edit || mine) OutlinedButton(onClick = { sheets.editAccountId = profile.id }) { Text("Edit profile") }
                            if (!mine) {
                                if (following) OutlinedButton(onClick = { vm.toggleFollow(profileId) }) { Text("Following") }
                                else Button(onClick = { vm.toggleFollow(profileId) }) { Text("Follow") }
                            }
                        }
                    }
                    Column(Modifier.fillMaxWidth().offset(y = (-30).dp).padding(horizontal = 16.dp).clickable(enabled = edit) { sheets.editAccountId = profile.id }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(profile.displayName.ifBlank { profile.handle }, color = c.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            Spacer(Modifier.width(4.dp))
                            VerifiedBadge(profile.verified, 22.dp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("@${profile.handle}", color = c.sub, fontSize = 15.sp)
                            if (followsYou && !mine) {
                                Spacer(Modifier.width(8.dp))
                                Text("Follows you", color = c.sub, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(c.card).padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                        val me = active
                        if (edit && !mine && me != null) {
                            Text(
                                if (followsYou) "They follow you  (tap to undo)" else "Make them follow you",
                                color = c.blue, fontSize = 13.sp,
                                modifier = Modifier.padding(top = 6.dp).clickable { vm.setFollow(profileId, me.id, !followsYou) }
                            )
                        }
                        if (profile.label.isNotBlank()) Text(profile.label, color = c.sub, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
                        if (profile.bio.isNotBlank()) Text(linkedText(profile.bio, c.blue), color = c.text, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 10.dp))
                        val meta = listOf(profile.location, profile.link, profile.bornText.takeIf { it.isNotBlank() }?.let { "Born $it" }, profile.joinedText.takeIf { it.isNotBlank() }?.let { "Joined $it" }).filterNotNull().filter { it.isNotBlank() }
                        if (meta.isNotEmpty()) Text(meta.joinToString("   "), color = c.sub, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 10.dp))
                        Row(Modifier.padding(top = 10.dp)) {
                            Text(profile.followingText, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(" Following", color = c.sub, fontSize = 14.sp)
                            Spacer(Modifier.width(18.dp))
                            Text(profile.followersText, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(" Followers", color = c.sub, fontSize = 14.sp)
                        }
                    }
                    Row(Modifier.fillMaxWidth().offset(y = (-14).dp)) {
                        listOf("Posts", "Replies", "Media").forEachIndexed { i, label ->
                            Column(Modifier.weight(1f).clickable { tab = i }.padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, color = if (tab == i) c.text else c.sub, fontSize = 15.sp, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Medium)
                                Spacer(Modifier.height(10.dp))
                                Box(Modifier.width(56.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (tab == i) c.blue else Color.Transparent))
                            }
                        }
                    }
                    HorizontalDivider(color = c.line, modifier = Modifier.offset(y = (-14).dp))
                }
                if (shown.isEmpty()) item { Text("Nothing here yet.", color = c.sub, fontSize = 15.sp, modifier = Modifier.padding(24.dp)) }
                items(shown, key = { it.id }) { post ->
                    Column {
                        XPostCard(
                            post = post, world = world, c = c,
                            onBody = bodyTap(edit, sheets, post.id, onOpenPost), onAuthor = { if (it != profileId) onOpenProfile(it) },
                            onReply = { sheets.composeFor = post.id },
                            onLike = { vm.toggleReaction(post.id, XReaction.LIKE) },
                            onRepost = { vm.toggleReaction(post.id, XReaction.REPOST) },
                            onBookmark = { vm.toggleReaction(post.id, XReaction.BOOKMARK) }
                        )
                        HorizontalDivider(color = c.line)
                    }
                }
            }
        }
    }
    XSheetsHost(vm, sheets, onOpenPost)
}
