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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fakegram.profile.data.XPostEntity
import com.fakegram.profile.data.XProfileEntity
import com.fakegram.profile.data.XReaction
import com.fakegram.profile.data.XReactionEntity
import com.fakegram.profile.data.imageList

private val RepostGreen = Color(0xFF00BA7C)
private val LikePink = Color(0xFFF91880)

/** The state of the world one post card needs. */
class XWorld(
    val profiles: List<XProfileEntity>,
    val posts: List<XPostEntity>,
    val reactions: List<XReactionEntity>,
    val meId: Long
) {
    fun author(post: XPostEntity): XProfileEntity? = profiles.firstOrNull { it.id == post.authorId }
    fun repliesTo(id: Long): List<XPostEntity> = posts.filter { it.replyToId == id }.sortedWith(compareBy({ it.createdAt }, { it.id }))
    fun reacted(postId: Long, kind: Int): Boolean = reactions.any { it.postId == postId && it.profileId == meId && it.kind == kind }
    fun reactionCount(postId: Long, kind: Int): Int = reactions.count { it.postId == postId && it.kind == kind }
}

/**
 * One post, laid out like X: avatar, name and handle, optional label, the text, pictures, a quoted post and the
 * action row. [onBody] is what tapping the post does (open it, or edit it in Edit mode).
 */
@Composable
fun XPostCard(
    post: XPostEntity, world: XWorld, c: XColors,
    onBody: () -> Unit, onAuthor: (Long) -> Unit, onReply: () -> Unit,
    onLike: () -> Unit, onRepost: () -> Unit, onBookmark: () -> Unit,
    big: Boolean = false
) {
    val author = world.author(post)
    val liked = world.reacted(post.id, XReaction.LIKE)
    val reposted = world.reacted(post.id, XReaction.REPOST)
    val saved = world.reacted(post.id, XReaction.BOOKMARK)
    val quoted = if (post.quoteId != 0L) world.posts.firstOrNull { it.id == post.quoteId } else null

    Column(Modifier.fillMaxWidth().clickable(onClick = onBody)) {
        if (post.pinned) {
            Row(Modifier.padding(start = 52.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.PushPin, null, tint = c.sub, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pinned", color = c.sub, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            XAvatar(author, 40.dp, Modifier.clickable { onAuthor(post.authorId) })
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        author?.displayName?.ifBlank { author.handle } ?: "Unknown", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).clickable { onAuthor(post.authorId) }
                    )
                    if (author != null) {
                        Spacer(Modifier.width(2.dp))
                        VerifiedBadge(author.verified)
                    }
                    Text(
                        " @${author?.handle.orEmpty()} · ${post.timeText}", color = c.sub, fontSize = 15.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.weight(0.0001f))
                    if (post.isAd) Text("Ad", color = c.sub, fontSize = 15.sp, modifier = Modifier.padding(end = 6.dp))
                    Icon(Icons.Filled.MoreVert, null, tint = c.sub, modifier = Modifier.size(18.dp))
                }
                if (!author?.label.isNullOrBlank()) {
                    Text(author?.label.orEmpty(), color = c.sub, fontSize = 14.sp, maxLines = 1)
                }
                if (post.translatedFrom.isNotBlank()) {
                    Row(Modifier.padding(top = 2.dp)) {
                        Text("Translated from ${post.translatedFrom}", color = c.sub, fontSize = 14.sp)
                        Text("  Show original", color = c.blue, fontSize = 14.sp)
                    }
                }
                if (post.text.isNotBlank()) {
                    Text(
                        linkedText(post.text, c.blue), color = c.text, fontSize = if (big) 19.sp else 15.sp, lineHeight = if (big) 26.sp else 21.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                val images = post.imageList
                if (images.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    XImages(images, c)
                }
                if (quoted != null) {
                    Spacer(Modifier.height(10.dp))
                    val q = world.author(quoted)
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.dp, c.line, RoundedCornerShape(16.dp)).padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            XAvatar(q, 20.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(q?.displayName.orEmpty(), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(" @${q?.handle.orEmpty()}", color = c.sub, fontSize = 14.sp, maxLines = 1)
                        }
                        Text(quoted.text, color = c.text, fontSize = 14.sp, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    XAction(Icons.Outlined.ChatBubbleOutline, shownCount(post.replyText, world.repliesTo(post.id).size), c.sub, onReply)
                    XAction(Icons.Filled.Repeat, shownCount(post.repostText, world.reactionCount(post.id, XReaction.REPOST)), if (reposted) RepostGreen else c.sub, onRepost)
                    XAction(
                        if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        shownCount(post.likeText, world.reactionCount(post.id, XReaction.LIKE)), if (liked) LikePink else c.sub, onLike
                    )
                    XAction(Icons.Outlined.BarChart, shownCount(post.viewText, 0), c.sub, {})
                    Row {
                        Icon(
                            if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, "Bookmark", tint = if (saved) c.blue else c.sub,
                            modifier = Modifier.size(34.dp).clickable(onClick = onBookmark).padding(7.dp)
                        )
                        Icon(Icons.Outlined.Share, "Share", tint = c.sub, modifier = Modifier.size(34.dp).padding(7.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun XAction(icon: ImageVector, count: String, tint: Color, onClick: () -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(vertical = 6.dp, horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
        if (count.isNotEmpty()) Text(count, color = tint, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
    }
}

/** 1 picture wide, 2 side by side, 3 one tall and two small, 4 in a grid, all with rounded corners like X. */
@Composable
fun XImages(images: List<String>, c: XColors) {
    val shape = RoundedCornerShape(16.dp)
    val frame = Modifier.fillMaxWidth().clip(shape).border(1.dp, c.line, shape)
    fun pic(path: String, modifier: Modifier) = modifier
    when (images.size) {
        1 -> Box(frame.aspectRatio(16f / 10f)) { AsyncImage(images[0], null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        2 -> Row(frame.height(220.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            images.take(2).forEach { AsyncImage(it, null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight()) }
        }
        3 -> Row(frame.height(240.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            AsyncImage(images[0], null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight())
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AsyncImage(images[1], null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxWidth())
                AsyncImage(images[2], null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxWidth())
            }
        }
        else -> Column(frame.height(240.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            images.take(4).chunked(2).forEach { row ->
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    row.forEach { AsyncImage(it, null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxHeight()) }
                }
            }
        }
    }
}
