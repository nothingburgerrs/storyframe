package com.fakegram.profile.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// The Twitter / X app. Several accounts live side by side; whichever one is "active" is who likes, replies and posts.

/** One X account (its own handle, name, picture, banner and bio, whatever the same person uses elsewhere). */
@Entity(tableName = "x_profiles")
data class XProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Without the @. */
    val handle: String = "",
    val displayName: String = "",
    val avatarUri: String? = null,
    val bannerUri: String? = null,
    val bio: String = "",
    val location: String = "",
    val link: String = "",
    val joinedText: String = "",
    val bornText: String = "",
    val followingText: String = "0",
    val followersText: String = "0",
    /** 0 = none, 1 = blue check, 2 = gold, 3 = grey. */
    val verified: Int = 0,
    /** The small line under the name, like "Fan account". */
    val label: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "x_posts")
data class XPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val authorId: Long = 0,
    val text: String = "",
    /** Free text like "52m", "18h" or "23 Nov 24": you decide how old a post looks. */
    val timeText: String = "now",
    /** Picture paths separated by '|'. */
    val images: String = "",
    /** The post this one answers (0 = a normal post). */
    val replyToId: Long = 0,
    /** A post this one quotes (0 = none). */
    val quoteId: Long = 0,
    /** Shown counts. Plain numbers also grow with real likes, replies and reposts; text like "11K" is shown as typed. */
    val replyText: String = "",
    val repostText: String = "",
    val likeText: String = "",
    val viewText: String = "",
    val isAd: Boolean = false,
    val pinned: Boolean = false,
    /** "Korean" shows "Translated from Korean · Show original". */
    val translatedFrom: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

object XReaction {
    const val LIKE = 0
    const val REPOST = 1
    const val BOOKMARK = 2
}

/** One account liking, reposting or bookmarking one post. */
@Entity(tableName = "x_reactions")
data class XReactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val postId: Long = 0,
    val profileId: Long = 0,
    val kind: Int = XReaction.LIKE
)

/** [followerId] follows [followeeId]. */
@Entity(tableName = "x_follows")
data class XFollowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val followerId: Long = 0,
    val followeeId: Long = 0
)

val XPostEntity.imageList: List<String> get() = images.split('|').filter { it.isNotBlank() }

@Dao
interface XDao {
    @Query("SELECT * FROM x_profiles ORDER BY createdAt ASC, id ASC")
    fun observeProfiles(): Flow<List<XProfileEntity>>

    @Query("SELECT * FROM x_profiles WHERE id = :id")
    suspend fun getProfile(id: Long): XProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: XProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: XProfileEntity)

    @Query("DELETE FROM x_profiles WHERE id = :id")
    suspend fun deleteProfile(id: Long)

    @Query("SELECT * FROM x_posts ORDER BY createdAt DESC, id DESC")
    fun observePosts(): Flow<List<XPostEntity>>

    @Query("SELECT * FROM x_posts WHERE id = :id")
    suspend fun getPost(id: Long): XPostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: XPostEntity): Long

    @Update
    suspend fun updatePost(post: XPostEntity)

    @Query("DELETE FROM x_posts WHERE id = :id")
    suspend fun deletePost(id: Long)

    @Query("DELETE FROM x_posts WHERE replyToId = :postId")
    suspend fun deleteRepliesOf(postId: Long)

    @Query("DELETE FROM x_posts WHERE authorId = :profileId")
    suspend fun deletePostsOf(profileId: Long)

    @Query("SELECT * FROM x_reactions")
    fun observeReactions(): Flow<List<XReactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReaction(reaction: XReactionEntity): Long

    @Query("SELECT COUNT(*) FROM x_reactions WHERE postId = :postId AND profileId = :profileId AND kind = :kind")
    suspend fun reactionCount(postId: Long, profileId: Long, kind: Int): Int

    @Query("DELETE FROM x_reactions WHERE postId = :postId AND profileId = :profileId AND kind = :kind")
    suspend fun deleteReaction(postId: Long, profileId: Long, kind: Int)

    @Query("SELECT * FROM x_follows")
    fun observeFollows(): Flow<List<XFollowEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollow(follow: XFollowEntity): Long

    @Query("SELECT COUNT(*) FROM x_follows WHERE followerId = :followerId AND followeeId = :followeeId")
    suspend fun followCount(followerId: Long, followeeId: Long): Int

    @Query("DELETE FROM x_follows WHERE followerId = :followerId AND followeeId = :followeeId")
    suspend fun deleteFollow(followerId: Long, followeeId: Long)
}
