package jp.newbie.data.dto

data class ChatHistoryResponse(
    val messages: List<OutboundMessage>,
    val total: Long
)
