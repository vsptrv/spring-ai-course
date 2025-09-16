package ru.raiff

import org.springframework.ai.chat.client.ChatClientRequest
import org.springframework.ai.chat.client.ChatClientResponse
import org.springframework.ai.chat.client.advisor.api.AdvisorChain
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor
import org.springframework.ai.chat.prompt.PromptTemplate
import org.springframework.ai.document.Document
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.VectorStore

class RagAdvisor(
    private val vectorStore: VectorStore,
    private val order: Int = 0,
    private val topK: Int = 4,
    private val similarity: Double = 0.63
) : BaseAdvisor {

    companion object {
        private val template: PromptTemplate = PromptTemplate.builder()
            .template(
                """
                CONTEXT: {context}
                Question: {question}
                """.trimIndent()
            )
            .build()

        fun builder(vectorStore: VectorStore): Builder = Builder(vectorStore)
    }

    class Builder(private val vectorStore: VectorStore) {
        private var order: Int = 0
        private var topK: Int = 4
        private var similarity: Double = 0.63

        fun order(order: Int) = apply { this.order = order }
        fun topK(topK: Int) = apply { this.topK = topK }
        fun similarity(similarity: Double) = apply { this.similarity = similarity }

        fun build(): RagAdvisor = RagAdvisor(
            vectorStore = vectorStore,
            order = order,
            topK = topK,
            similarity = similarity
        )
    }

    override fun getOrder(): Int = order

    override fun before(chatClientRequest: ChatClientRequest, advisorChain: AdvisorChain): ChatClientRequest {
        val originalUserQuery = chatClientRequest.prompt().userMessage.text
        val queryToRag = chatClientRequest.context()[ExpansionQueryAdvisor.EXPANSION_QUERY] as? String
            ?: originalUserQuery

        val searchRequest = SearchRequest.builder()
            .topK(topK * 2)
            .similarityThreshold(similarity)
            .query(queryToRag)
            .build()

        var documents: List<Document> = vectorStore.similaritySearch(searchRequest)

        val bm25RerankEngine = BM25RerankEngine.builder().build()
        documents = bm25RerankEngine.rerank(documents, queryToRag, topK)

        val llmContext = documents.joinToString(System.lineSeparator()) { it.text ?: "" }
        val finalUserPrompt = template.render(
            mapOf(
                "context" to llmContext,
                "question" to originalUserQuery
            )
        )

        return chatClientRequest.mutate()
            .prompt(chatClientRequest.prompt().augmentUserMessage(finalUserPrompt))
            .build()
    }

    override fun after(chatClientResponse: ChatClientResponse, advisorChain: AdvisorChain): ChatClientResponse =
        chatClientResponse
}