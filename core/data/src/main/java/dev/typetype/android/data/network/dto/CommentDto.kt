package dev.typetype.android.data.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class CommentItem(
    val id: String,
    val text: String,
    val author: String,
    val authorUrl: String,
    val authorAvatarUrl: String,
    val likeCount: Long,
    val textualLikeCount: String,
    val publishedTime: String,
    val publishedAt: Long? = null,
    val isHeartedByUploader: Boolean,
    val isPinned: Boolean,
    val uploaderVerified: Boolean,
    val replyCount: Int,
    val repliesPage: String? = null,
    val image: CommentImageDto? = null,
    val voiceReply: CommentVoiceReplyDto? = null,
)

@Serializable
data class CommentImageDto(
    val url: String? = null,
    val animated: Boolean = false,
    val unavailableText: String? = null,
)

@Serializable
data class CommentVoiceReplyDto(
    val url: String = "",
    val durationMs: Long = 0,
    val transcript: String = "",
    val playable: Boolean = false,
    val unavailableText: String? = null,
)

@Serializable
data class CommentsPageResponse(
    val comments: List<CommentItem> = emptyList(),
    val nextpage: String? = null,
    val commentsDisabled: Boolean = false,
)

@Serializable
data class CommentSearchResponse(
    val comments: List<CommentItem> = emptyList(),
    val nextpage: String? = null,
    val scannedPages: Int = 0,
    val commentsDisabled: Boolean = false,
)

@Serializable
data class CommentTranslationRequest(val text: String, val language: String)

@Serializable
data class CommentTranslationResponse(val text: String)
