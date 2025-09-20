package jp.newbie.service

import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import jakarta.transaction.Transactional
import jp.newbie.data.dto.ChatHistoryResponse
import jp.newbie.data.dto.OutboundMessage
import jp.newbie.data.entity.MessageEntity
import jp.newbie.data.repository.ChatMessageRepository
import java.time.Instant
import java.util.UUID

@ApplicationScoped
class ChatService {

    @Inject
    lateinit var chatMessageRepository: ChatMessageRepository

    @Transactional
    fun saveNewMessage(senderId: UUID, senderName: String, avatarUrl: String?, content: String): MessageEntity {
        val newMessage = MessageEntity(
            senderId = senderId,
            senderName = senderName,
            avatarUrl = avatarUrl ?: "",
            content = content
        )
        chatMessageRepository.persist(newMessage)
        return newMessage
    }

    fun findChatHistory(userId: UUID, limit: Int, offset: Int): ChatHistoryResponse {
        val messages = chatMessageRepository.findHistory(limit, offset)
        val total = chatMessageRepository.count()

        val outboundMessages = messages.map {
            OutboundMessage(
                messageId = it.id!!,
                senderId = it.senderId,
                senderName = it.senderName,
                avatarUrl = it.avatarUrl ?: "",
                content = it.content,
                timestamp = it.createdAt
            )
        }
        return ChatHistoryResponse(outboundMessages, total)
    }
}