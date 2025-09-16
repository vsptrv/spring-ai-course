package ru.raiff

import com.github.pemistahl.lingua.api.Language
import com.github.pemistahl.lingua.api.LanguageDetector
import com.github.pemistahl.lingua.api.LanguageDetectorBuilder
import org.apache.lucene.analysis.Analyzer
import org.apache.lucene.analysis.TokenStream
import org.apache.lucene.analysis.en.EnglishAnalyzer
import org.apache.lucene.analysis.ru.RussianAnalyzer
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute
import org.springframework.ai.document.Document
import java.io.IOException
import kotlin.math.ln

class BM25RerankEngine(
    private val K: Double = 1.2,
    private val B: Double = 0.75
) {

    fun rerank(corpus: List<Document>?, query: String, limit: Int): List<Document> {
        if (corpus.isNullOrEmpty()) return emptyList()

        val stats = computeCorpusStats(corpus)
        val queryTerms = tokenize(query)

        return corpus.sortedByDescending { score(queryTerms, it, stats) }
            .take(limit)
    }

    private fun computeCorpusStats(corpus: List<Document>): CorpusStats {
        val docFreq = mutableMapOf<String, Int>()
        val tokenizedDocs = mutableMapOf<Document, List<String>>()
        var totalLength = 0

        for (doc in corpus) {
            val tokens = tokenize(doc.text)
            tokenizedDocs[doc] = tokens
            totalLength += tokens.size

            tokens.toSet().forEach { term ->
                docFreq[term] = docFreq.getOrDefault(term, 0) + 1
            }
        }

        val avgDocLength = totalLength.toDouble() / corpus.size
        return CorpusStats(docFreq, tokenizedDocs, avgDocLength, corpus.size)
    }

    private fun score(queryTerms: List<String>, doc: Document, stats: CorpusStats): Double {
        val tokens = stats.tokenizedDocs[doc] ?: return 0.0
        val tfMap = tokens.groupingBy { it }.eachCount()
        val docLength = tokens.size

        return queryTerms.sumOf { term ->
            val tf = tfMap[term] ?: 0
            val df = stats.docFreq[term] ?: 1

            val idf = ln(1 + (stats.totalDocs - df + 0.5) / (df + 0.5))

            val numerator = tf * (K + 1)
            val denominator = tf + K * (1 - B + B * docLength / stats.avgDocLength)

            idf * (numerator / denominator)
        }
    }

    private fun tokenize(text: String): List<String> {
        val tokens = mutableListOf<String>()
        val analyzer = detectLanguageAnalyzer(text)
        try {
            analyzer.tokenStream(null, text).use { stream: TokenStream ->
                stream.reset()
                while (stream.incrementToken()) {
                    tokens.add(stream.getAttribute(CharTermAttribute::class.java).toString())
                }
                stream.end()
            }
        } catch (e: IOException) {
            throw RuntimeException("Tokenization failed", e)
        }
        return tokens
    }

    private fun detectLanguageAnalyzer(text: String): Analyzer {
        val lang = languageDetector.detectLanguageOf(text)
        return when (lang) {
            Language.ENGLISH -> EnglishAnalyzer()
            Language.RUSSIAN -> RussianAnalyzer()
            else -> EnglishAnalyzer() // fallback
        }
    }

    data class CorpusStats(
        val docFreq: Map<String, Int>,
        val tokenizedDocs: Map<Document, List<String>>,
        val avgDocLength: Double,
        val totalDocs: Int
    )

    companion object {
        private val languageDetector: LanguageDetector = LanguageDetectorBuilder
            .fromLanguages(Language.ENGLISH, Language.RUSSIAN)
            .build()

        fun builder(): Builder = Builder()
    }

    class Builder {
        private var K: Double = 1.2
        private var B: Double = 0.75

        fun K(K: Double) = apply { this.K = K }
        fun B(B: Double) = apply { this.B = B }

        fun build() = BM25RerankEngine(K, B)
    }
}