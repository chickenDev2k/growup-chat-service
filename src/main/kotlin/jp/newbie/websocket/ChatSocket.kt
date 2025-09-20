package jp.newbie.websocket

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import io.smallrye.mutiny.Uni
import io.smallrye.mutiny.infrastructure.Infrastructure
import jakarta.enterprise.context.ApplicationScoped
import jakarta.inject.Inject
import jakarta.websocket.*
import jakarta.websocket.server.PathParam
import jakarta.websocket.server.ServerEndpoint
import jp.newbie.client.UserMicroserviceClient
import jp.newbie.data.dto.InboundMessage
import jp.newbie.data.dto.OutboundMessage
import jp.newbie.service.ChatService
import jp.newbie.service.JwtValidator
import org.eclipse.microprofile.rest.client.inject.RestClient
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@ServerEndpoint("/chat-socket/{token}")
@ApplicationScoped
class ChatSocket {

    @Inject
    lateinit var jwtValidator: JwtValidator

    @Inject
    lateinit var chatService: ChatService

    @Inject
    @RestClient
    lateinit var userMicroserviceClient: UserMicroserviceClient

    private val sessions = ConcurrentHashMap<Session, UUID>()
    private val sessionTokens = ConcurrentHashMap<Session, String>()
    
    // Java 8時間型対応のObjectMapper
    private val objectMapper: ObjectMapper = jacksonObjectMapper().apply {
        registerModule(JavaTimeModule())
        disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
    }

    @OnOpen
    fun onOpen(session: Session, @PathParam("token") token: String) {
        try {
            val userId = UUID.fromString(jwtValidator.validateAndGetUserId(token))
            sessions[session] = userId
            sessionTokens[session] = token
            println("✅ WebSocket connection opened for user: $userId")
        } catch (e: Exception) {
            System.err.println("❌ WebSocket authentication failed: ${e.message}")
            session.close(CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Authentication Failed"))
        }
    }

    @OnMessage
    fun onMessage(message: String, session: Session) {
        val senderId = sessions[session] ?: return
        val token = sessionTokens[session] ?: return

        Uni.createFrom().item {
            val inboundMessage = objectMapper.readValue(message, InboundMessage::class.java)

            try {
                // JWT認証トークンをREST Client呼び出しに転送
                println("🔍 Calling getUserProfile for senderId: $senderId")
                val userProfile = userMicroserviceClient.getUserProfile(senderId, "Bearer $token")
                println("✅ Successfully retrieved user profile: ${userProfile.getActualName()}")

                // ChatServiceに渡す
                chatService.saveNewMessage(
                    senderId = senderId,
                    senderName = userProfile.getActualName(),
                    avatarUrl = userProfile.getActualAvatarUrl(),
                    content = inboundMessage.content
                )
            } catch (e: Exception) {
                println("❌ Failed to get user profile, using fallback: ${e.message}")
                // フォールバック: ユーザー情報取得に失敗した場合はデフォルト値を使用
                chatService.saveNewMessage(
                    senderId = senderId,
                    senderName = "User $senderId",
                    avatarUrl = null,
                    content = inboundMessage.content
                )
            }

        }
            .runSubscriptionOn(Infrastructure.getDefaultWorkerPool())
            .subscribe().with(
                { savedMessage ->
                    val outboundMessage = OutboundMessage(
                        messageId = savedMessage.id!!,
                        senderId = savedMessage.senderId,
                        senderName = savedMessage.senderName,
                        avatarUrl = savedMessage.avatarUrl ?: "",
                        content = savedMessage.content,
                        timestamp = savedMessage.createdAt
                    )
                    broadcast(objectMapper.writeValueAsString(outboundMessage))
                },
                { failure ->
                    System.err.println("Error processing message: ${failure.message}")
                }
            )
    }

    @OnClose
    fun onClose(session: Session) {
        val userId = sessions.remove(session)
        sessionTokens.remove(session)
        println("🚪 WebSocket connection closed for user: $userId")
    }

    private fun broadcast(message: String) {
        sessions.keys.forEach { s ->
            if (s.isOpen) {
                s.asyncRemote.sendText(message)
            }
        }
    }
}

