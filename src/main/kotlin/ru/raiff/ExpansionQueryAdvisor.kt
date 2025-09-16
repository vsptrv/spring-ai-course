package ru.raiff

import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.ChatClientRequest
import org.springframework.ai.chat.client.ChatClientResponse
import org.springframework.ai.chat.client.advisor.api.AdvisorChain
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.prompt.PromptTemplate
import org.springframework.ai.ollama.api.OllamaOptions

class ExpansionQueryAdvisor(
    private val orderValue: Int,
    private val chatClient: ChatClient
) : BaseAdvisor {

    companion object {
        const val EXPANSION_QUERY = "EXPANSION_QUERY"
        const val ORIGINAL_QUERY = "ORIGINAL_QUERY"

        private val TEMPLATE: PromptTemplate = PromptTemplate.builder()
            .template(
                """
                Instruction: Расширь поисковый запрос, добавив наиболее релевантные термины.
                
                СПЕЦИАЛИЗАЦИЯ ПО SPRING FRAMEWORK:
                - Жизненный цикл Spring бинов: конструктор → BeanPostProcessor → PostConstruct → прокси → ContextListener
                - Технологии: Dynamic Proxy, CGLib, reflection, аннотации, XML конфигурация
                - Компоненты: BeanFactory, ApplicationContext, BeanDefinition, MBean, JMX
                - Паттерны: dependency injection, AOP, профилирование, перехват методов
                
                ПРАВИЛА:
                1. Сохрани ВСЕ слова из исходного вопроса
                2. Добавь МАКСИМУМ ПЯТЬ наиболее важных термина
                3. Выбирай самые специфичные и релевантные слова
                4. Результат — простой список слов через пробел
                
                СТРАТЕГИЯ ВЫБОРА:
                - Приоритет: специализированные термины
                - Избегай общих слов
                - Фокусируйся на ключевых понятиях
                
                ПРИМЕРЫ:
                "что такое спринг" → "что такое спринг фреймворк Java"
                "как создать файл" → "как создать файл документ программа"
                
                Question: {question}
                Expanded query:
                """.trimIndent()
            )
            .build()

        fun builder(chatModel: ChatModel): Builder {
            val defaultClient = ChatClient.builder(chatModel)
                .defaultOptions(
                    OllamaOptions.builder()
                        .temperature(0.0)
                        .repeatPenalty(1.0)
                        .topP(0.1)
                        .topK(1)
                        .build()
                )
                .build()
            return Builder(chatClient = defaultClient)
        }
    }

    data class Builder(
        private var order: Int = 0,
        private var chatClient: ChatClient? = null
    ) {
        fun order(order: Int) = apply { this.order = order }
        fun chatClient(chatClient: ChatClient) = apply { this.chatClient = chatClient }
        fun build(): ExpansionQueryAdvisor {
            requireNotNull(chatClient) { "ChatClient must be provided" }
            return ExpansionQueryAdvisor(order, chatClient!!)
        }
    }

    override fun getOrder(): Int = orderValue

    override fun before(
        chatClientRequest: ChatClientRequest,
        advisorChain: AdvisorChain
    ): ChatClientRequest {
        val originalUserPrompt = chatClientRequest.prompt().userMessage.text

        val expansionQuery = chatClient.prompt()
            .user(TEMPLATE.render(mapOf("question" to originalUserPrompt)))
            .call()
            .content()

        // TODO: добавить в контекст "во сколько раз expansionQuery длиннее originalUserPrompt"
        chatClientRequest.context()[ORIGINAL_QUERY] = originalUserPrompt
        chatClientRequest.context()[EXPANSION_QUERY] = expansionQuery

        return chatClientRequest.mutate()
            .context(chatClientRequest.context())
            .build()
    }

    override fun after(
        chatClientResponse: ChatClientResponse,
        advisorChain: AdvisorChain
    ): ChatClientResponse {
        return chatClientResponse
    }
}