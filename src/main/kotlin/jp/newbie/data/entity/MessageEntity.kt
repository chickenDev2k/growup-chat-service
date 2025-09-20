package jp.newbie.data.entity

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "messages")
data class MessageEntity(
    @Id
    @GeneratedValue
    var id: UUID? = null, // ★★★ 'id' プロパティを正しく定義

    @Column(name = "sender_id", nullable = false, updatable = false)
    var senderId: UUID = UUID.randomUUID(),

    @Column(name = "sender_name", nullable = false, updatable = false)
    var senderName: String = "",

    @Column(name = "avatar_url", updatable = false)
    var avatarUrl: String? = null,

    @Column(nullable = false, updatable = false)
    var content: String = "",

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now() // ★★★ 'createdAt' プロパティを正しく定義
)

