package ru.raiff

import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.ai.chat.messages.Message
import org.springframework.stereotype.Component
import ru.raiff.model.ChatEntry
import ru.raiff.repo.ChatRepo

@Component
class PostgresChatMemory(
    private val chatMemoryRepository: ChatRepo,
    private val maxMessages: Int = 4
) : ChatMemory {

    override fun add(conversationId: String, messages: List<Message>) {
        val chatId = conversationId.toLong()
        val chat = chatMemoryRepository.findById(chatId).orElseThrow()
        messages.map { ChatEntry.fromMessage(it) }.forEach { chat.addEntry(it) }
        chatMemoryRepository.save(chat)
    }

    override fun get(conversationId: String): List<Message> {
        val chatId = conversationId.toLong()
        val chat = chatMemoryRepository.findById(chatId).orElseThrow()
        val messagesToSkip = maxOf(0, chat.history.size - maxMessages)
        return chat.history
            .map { it.toMessage() }
            .drop(messagesToSkip)
    }

    override fun clear(conversationId: String) {}
}
