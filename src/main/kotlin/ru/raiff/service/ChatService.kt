package ru.raiff.service

import org.springframework.context.ApplicationContext
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.model.ChatResponse
import ru.raiff.repo.ChatRepo
import ru.raiff.model.Chat
import ru.raiff.model.Role

@Service
class ChatService(
    private val chatRepo: ChatRepo,
    private val chatClient: ChatClient,
    private val applicationContext: ApplicationContext
) {
    private val self: ChatService
        get() = applicationContext.getBean(ChatService::class.java)

    fun getAllChats(): List<Chat> = chatRepo.findAll(Sort.by(Sort.Direction.ASC, "id"))

    fun findChat(chatId: Long): Chat = chatRepo.findById(chatId).orElseThrow()

    fun createNewChat(title: String): Chat = chatRepo.save(Chat(title = title))

    fun delete(chatId: Long) {
        chatRepo.deleteById(chatId)
    }

    fun proceedInteraction(chatId: Long, prompt: String) {
        self.addChatEntry(chatId, prompt, Role.USER)
        val answer = chatClient.prompt().user(prompt).advisors().call().content()
        self.addChatEntry(chatId, answer, Role.ASSISTANT)
    }

    @Transactional
    fun addChatEntry(chatId: Long, prompt: String, role: Role) {
        val chat = chatRepo.findById(chatId).orElseThrow()
        chat.addEntry(prompt, role)
    }

    fun proceedInteractionWithStreaming(chatId: Long, userPrompt: String): SseEmitter {
        val emitter = SseEmitter(0L)

        val disposable = chatClient.prompt()
            .advisors { advisorSpec -> advisorSpec.param(org.springframework.ai.chat.memory.ChatMemory.CONVERSATION_ID, chatId) }
            .user(userPrompt)
            .stream()
            .chatResponse()
            .subscribe(
                { response -> processToken(response, emitter) },
                { err -> emitter.completeWithError(err) },
                { emitter.complete() }
            )

        return emitter
    }

    private fun processToken(response: ChatResponse, emitter: SseEmitter) {
        try {
            emitter.send(response.result.output)
        } catch (ex: Exception) {
            try {
                emitter.completeWithError(ex)
            } catch (_: Exception) {
            }
        }
    }
}