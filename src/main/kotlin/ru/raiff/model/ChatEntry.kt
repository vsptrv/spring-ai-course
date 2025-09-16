package ru.raiff.model

import jakarta.persistence.*
import org.hibernate.annotations.CreationTimestamp
import org.springframework.ai.chat.messages.Message
import java.time.LocalDateTime

@Entity
data class ChatEntry(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    val content: String? = null,

    @Enumerated(EnumType.STRING)
    val role: Role? = null,

    @CreationTimestamp
    val createdAt: LocalDateTime? = null
) {
    fun toMessage(): Message = role!!.toMessage(content!!)

    companion object {
        fun fromMessage(message: Message): ChatEntry =
            ChatEntry(
                role = Role.fromRoleName(message.messageType.value),
                content = message.text
            )
    }
}