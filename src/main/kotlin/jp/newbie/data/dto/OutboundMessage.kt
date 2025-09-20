package jp.newbie.data.dto

import com.fasterxml.jackson.annotation.JsonFormat
import java.time.Instant
import java.util.UUID

data class OutboundMessage(
    val messageId: UUID,
    val senderId: UUID,
    val senderName: String,
    val avatarUrl: String,
    val content: String,
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    val timestamp: Instant
)
