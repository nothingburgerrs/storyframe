package com.fakegram.profile.ui.x

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fakegram.profile.data.ProfileRepository
import com.fakegram.profile.data.XFollowEntity
import com.fakegram.profile.data.XPostEntity
import com.fakegram.profile.data.XProfileEntity
import com.fakegram.profile.data.XReactionEntity
import com.fakegram.profile.settings.ThemePreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Everything the X screens share: the accounts, the posts, who liked what, who follows whom, and which account is
 * "you" right now. Every change is applied to the latest saved row, one after another.
 */
class XViewModel(
    application: Application,
    private val repository: ProfileRepository,
    private val prefs: ThemePreferences
) : AndroidViewModel(application) {

    private val dao get() = repository.x

    val profiles: StateFlow<List<XProfileEntity>> = dao.observeProfiles().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val posts: StateFlow<List<XPostEntity>> = dao.observePosts().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val reactions: StateFlow<List<XReactionEntity>> = dao.observeReactions().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val follows: StateFlow<List<XFollowEntity>> = dao.observeFollows().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** False until the accounts have been read once, so the screen does not flash "no accounts yet". */
    val loaded: StateFlow<Boolean> = dao.observeProfiles().let { flow -> combine(flow, flow) { _, _ -> true } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val activeId: StateFlow<Long> = prefs.xActive.stateIn(viewModelScope, SharingStarted.Eagerly, -1L)

    /** The account that is "you": the chosen one, or the first one when nothing is chosen yet. */
    val active: StateFlow<XProfileEntity?> = combine(profiles, activeId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val lock = Mutex()

    fun switchTo(id: Long) {
        viewModelScope.launch { prefs.setXActive(id) }
    }

    /** Makes a new account. The first one also becomes "you". */
    fun createProfile(displayName: String, handle: String, avatarUri: String? = null, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val clean = handle.trim().trimStart('@').ifBlank { displayName.trim().lowercase().replace(Regex("[^a-z0-9_]"), "").ifBlank { "user" } }
            val id = dao.insertProfile(XProfileEntity(handle = clean, displayName = displayName.trim().ifBlank { clean }, avatarUri = avatarUri))
            if (profiles.value.isEmpty() || activeId.value < 0) prefs.setXActive(id)
            onCreated(id)
        }
    }

    fun updateProfile(id: Long, transform: (XProfileEntity) -> XProfileEntity) {
        viewModelScope.launch { lock.withLock { dao.getProfile(id)?.let { dao.updateProfile(transform(it)) } } }
    }

    fun deleteProfile(id: Long) {
        viewModelScope.launch {
            lock.withLock {
                dao.deletePostsOf(id)
                dao.deleteProfile(id)
            }
            if (activeId.value == id) prefs.setXActive(-1L)
        }
    }

    fun createPost(authorId: Long, text: String, images: List<String> = emptyList(), replyToId: Long = 0, timeText: String = "now", onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = dao.insertPost(
                XPostEntity(authorId = authorId, text = text.trim(), images = images.joinToString("|"), replyToId = replyToId, timeText = timeText)
            )
            onCreated(id)
        }
    }

    fun updatePost(id: Long, transform: (XPostEntity) -> XPostEntity) {
        viewModelScope.launch { lock.withLock { dao.getPost(id)?.let { dao.updatePost(transform(it)) } } }
    }

    fun deletePost(id: Long) {
        viewModelScope.launch {
            lock.withLock {
                dao.deleteRepliesOf(id)
                dao.deletePost(id)
            }
        }
    }

    /** Likes, reposts or bookmarks a post as the active account; doing it again takes it back. */
    fun toggleReaction(postId: Long, kind: Int) {
        val me = active.value ?: return
        viewModelScope.launch {
            lock.withLock {
                if (dao.reactionCount(postId, me.id, kind) > 0) dao.deleteReaction(postId, me.id, kind)
                else dao.insertReaction(XReactionEntity(postId = postId, profileId = me.id, kind = kind))
            }
        }
    }

    /** Makes [followerId] follow (or stop following) [followeeId], whoever they are: backstage control for the story. */
    fun setFollow(followerId: Long, followeeId: Long, on: Boolean) {
        if (followerId == followeeId) return
        viewModelScope.launch {
            lock.withLock {
                val exists = dao.followCount(followerId, followeeId) > 0
                if (on && !exists) dao.insertFollow(XFollowEntity(followerId = followerId, followeeId = followeeId))
                if (!on && exists) dao.deleteFollow(followerId, followeeId)
            }
        }
    }

    /** The active account follows (or stops following) [targetId]. */
    fun toggleFollow(targetId: Long) {
        val me = active.value ?: return
        if (me.id == targetId) return
        viewModelScope.launch {
            lock.withLock {
                if (dao.followCount(me.id, targetId) > 0) dao.deleteFollow(me.id, targetId)
                else dao.insertFollow(XFollowEntity(followerId = me.id, followeeId = targetId))
            }
        }
    }

    /**
     * Turns pasted lines like `britbradley: Used to be the best couple btw.` into replies. A name that matches an
     * account (by handle or by name) uses it; a new name makes a plain account that can get its picture later.
     */
    fun addRepliesFromText(postId: Long, raw: String, timeText: String = "now") {
        viewModelScope.launch {
            lock.withLock {
                val known = profiles.value.toMutableList()
                raw.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
                    val cut = line.indexOf(':')
                    if (cut <= 0) return@forEach
                    val who = line.substring(0, cut).trim().trimStart('@')
                    val text = line.substring(cut + 1).trim()
                    if (who.isEmpty() || text.isEmpty()) return@forEach
                    val match = known.firstOrNull { it.handle.equals(who, ignoreCase = true) || it.displayName.equals(who, ignoreCase = true) }
                    val authorId = match?.id ?: run {
                        val handle = who.lowercase().replace(Regex("[^a-z0-9_]"), "").ifBlank { "user" }
                        val id = dao.insertProfile(XProfileEntity(handle = handle, displayName = who))
                        known.add(XProfileEntity(id = id, handle = handle, displayName = who))
                        id
                    }
                    dao.insertPost(XPostEntity(authorId = authorId, text = text, replyToId = postId, timeText = timeText))
                }
            }
        }
    }

    companion object {
        fun factory(application: Application, repository: ProfileRepository, prefs: ThemePreferences): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = XViewModel(application, repository, prefs) as T
            }
    }
}
