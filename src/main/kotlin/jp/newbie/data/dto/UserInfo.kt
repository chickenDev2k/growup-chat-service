package jp.newbie.data.dto

import java.util.UUID

data class UserInfo(
    val userId: UUID,
    val username: String,
    val avatarUrl: String
)
