package ru.raiff.controllers

import org.springframework.http.MediaType
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import ru.raiff.service.ChatService

@RestController
class ChatStreamingController(
    private val chatService: ChatService
) {

    @GetMapping(value = ["/chat-stream/{chatId}"], produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun chatStream(
        @PathVariable("chatId") chatId: Long,
        @RequestParam userPrompt: String
    ): SseEmitter {
        return chatService.proceedInteractionWithStreaming(chatId, userPrompt)
    }
}