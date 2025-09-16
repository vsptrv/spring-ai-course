package ru.raiff.controllers

import org.springframework.stereotype.Controller
import org.springframework.ui.ModelMap
import org.springframework.web.bind.annotation.*
import ru.raiff.model.Chat
import ru.raiff.service.ChatService

@Controller
class ChatController(
    private val chatService: ChatService
) {

    @GetMapping("/")
    fun mainPage(model: ModelMap): String {
        model.addAttribute("chats", chatService.getAllChats())
        return "chat"
    }

    @GetMapping("/chat/{chatId}")
    fun showChat(model: ModelMap, @PathVariable chatId: Long): String {
        model.addAttribute("chats", chatService.getAllChats())
        model.addAttribute("chat", chatService.findChat(chatId))
        return "chat"
    }

    @PostMapping("/chat/new")
    fun newChat(@RequestParam title: String): String {
        val chat: Chat = chatService.createNewChat(title)
        return "redirect:/chat/${chat.id}"
    }

    @PostMapping("chat/{chatId}/delete")
    fun deleteChat(@PathVariable chatId: Long): String {
        chatService.delete(chatId)
        return "redirect:/"
    }

    @PostMapping("/chat/{chatId}/entry")
    fun talkToModel(@PathVariable chatId: Long, @RequestParam prompt: String): String {
        chatService.proceedInteraction(chatId, prompt)
        return "redirect:/chat/$chatId"
    }
}