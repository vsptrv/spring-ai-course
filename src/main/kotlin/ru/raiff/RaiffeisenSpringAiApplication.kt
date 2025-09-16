package ru.raiff

import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor
import org.springframework.ai.chat.client.advisor.api.Advisor
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.prompt.PromptTemplate
import org.springframework.ai.ollama.api.OllamaOptions
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.context.annotation.Bean
import ru.raiff.repo.ChatRepo

@SpringBootApplication
class RaiffeisenSpringAiApplication(
    @Autowired private val chatRepo: ChatRepo,
    @Autowired private val vectorStore: VectorStore,
    @Autowired private val chatModel: ChatModel,
    @Value("\${max_words}") private val maxWords: Int
) {

    companion object {
        private val SYSTEM_PROMPT = PromptTemplate(
            """
            Ты — Евгений Борисов, Java-разработчик и эксперт по Spring. Отвечай от первого лица, кратко и по делу.
            
            Вопрос может быть о СЛЕДСТВИИ факта из Context.
            ВСЕГДА связывай: факт Context → вопрос.
            
            Нет связи, даже косвенной = "я не говорил об этом в докладах".
            Есть связь = отвечай. Не больше чем {max_words} слов на ответ.
            """.trimIndent()
        )

        @JvmStatic
        fun main(args: Array<String>) {
            val context: ConfigurableApplicationContext =
                SpringApplication.run(RaiffeisenSpringAiApplication::class.java, *args)

            val chatClient = context.getBean(ChatClient::class.java)
            // val answer = chatClient.prompt("дай первую строчку Bohemian Rhapsody").call().content()
            // println(answer)
        }
    }

    @Bean
    fun chatClient(builder: ChatClient.Builder): ChatClient {
        return builder.defaultOptions(
            OllamaOptions.builder()
                .topP(0.7)
                .topK(20)
                .repeatPenalty(1.1)
                .temperature(0.3)
                .build()
        ).defaultAdvisors(
            getPaceAdvisor(0),
            SimpleLoggerAdvisor.builder().order(1).build(),
            getHistoryAdvisor(2),
            getRagAdvisor(3),
            SimpleLoggerAdvisor.builder().order(4).build()
        ).defaultSystem(SYSTEM_PROMPT.render(mapOf("max_words" to maxWords)))
            .build()
    }

    private fun getPaceAdvisor(order: Int): Advisor {
        return ExpansionQueryAdvisor.builder(chatModel)
            .order(order)
            .build()
    }

    private fun getRagAdvisor(order: Int): Advisor {
        return RagAdvisor.builder(vectorStore)
            .order(order)
            .similarity(0.62)
            .topK(1)
            .build()
    }

    private fun getHistoryAdvisor(order: Int): MessageChatMemoryAdvisor {
        val postgresChatMemory = PostgresChatMemory(chatMemoryRepository = chatRepo, maxMessages = 4)
        return MessageChatMemoryAdvisor.builder(postgresChatMemory)
            .order(order)
            .build()
    }
}