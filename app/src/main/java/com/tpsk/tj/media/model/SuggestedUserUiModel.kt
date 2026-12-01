package com.tpsk.tj.media.model

data class SuggestedUserUiModel(
    val userId: String,
    val displayName: String,
    val username: String,
    val avatarUrl: String? = null,
    val mutualConnectionsText: String = "Suggested for you",
    val isFollowed: Boolean = false,
    val isRequested: Boolean = false,
    val isPrivate: Boolean = false,
    val isFollowInFlight: Boolean = false
)
