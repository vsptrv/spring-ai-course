package ru.raiff.model

import org.springframework.ai.chat.messages.*

enum class Role(val role: String) {
    USER("user") {
        override fun toMessage(prompt: String): Message = UserMessage(prompt)
    },
    SYSTEM("system") {
        override fun toMessage(prompt: String): Message = SystemMessage(prompt)
    },
    ASSISTANT("assistant") {
        override fun toMessage(prompt: String): Message = AssistantMessage(prompt)
    };

    abstract fun toMessage(prompt: String): Message

    companion object {
        fun fromRoleName(roleName: String): Role =
            entries.firstOrNull { it.role == roleName }
                ?: error("Unknown role: $roleName")
    }
}