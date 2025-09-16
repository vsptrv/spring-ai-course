package ru.raiff.service

import org.springframework.ai.document.Document
import org.springframework.ai.reader.TextReader
import org.springframework.ai.transformer.splitter.TokenTextSplitter
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.boot.CommandLineRunner
import org.springframework.core.io.Resource
import org.springframework.core.io.support.ResourcePatternResolver
import org.springframework.stereotype.Service
import org.springframework.util.DigestUtils
import ru.raiff.model.LoadedDocument
import ru.raiff.repo.LoadedDocumentRepo

@Service
class DocumentLoaderService(
    private val documentRepo: LoadedDocumentRepo,
    private val resolver: ResourcePatternResolver,
    private val vectorStore: VectorStore
) : CommandLineRunner {

    fun loadDocuments() {
        val resources: List<Resource> = resolver.getResources("classpath:/knowledgebase/**/*.txt").toList()

        resources
            .filter { resource ->
                !documentRepo.existsByFilenameAndContentHash(
                    resource.filename ?: "unknown",
                    calcContentHash(resource)
                )
            }
            .forEach { resource ->
                val documents: List<Document> = TextReader(resource).get()
                val textSplitter = TokenTextSplitter.builder().withChunkSize(200).build()
                val chunks: List<Document> = textSplitter.apply(documents)

                vectorStore.accept(chunks)

                val loadedDocument = LoadedDocument(
                    filename = resource.filename ?: "unknown",
                    contentHash = calcContentHash(resource),
                    documentType = "txt",
                    chunkCount = chunks.size
                )
                documentRepo.save(loadedDocument)
            }
    }

    private fun calcContentHash(resource: Resource): String =
        DigestUtils.md5DigestAsHex(resource.inputStream)

    override fun run(vararg args: String?) {
        loadDocuments()
    }
}