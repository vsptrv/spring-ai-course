package ru.raiff.model

import jakarta.persistence.CascadeType
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import org.hibernate.annotations.CreationTimestamp
import java.time.LocalDateTime

@Entity
data class Chat(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    var title: String? = null,

    @CreationTimestamp
    val createdAt: LocalDateTime? = null,

    @OneToMany(cascade = [CascadeType.ALL], fetch = FetchType.EAGER, orphanRemoval = true)
    @JoinColumn(name = "chat_id")
    @OrderBy("createdAt ASC")
    val history: MutableList<ChatEntry> = mutableListOf()
) {
    fun addEntry(prompt: String, role: Role) {
        history.add(ChatEntry(content = prompt, role = role))
    }

    fun addEntry(chatEntry: ChatEntry) {
        history.add(chatEntry)
    }
}