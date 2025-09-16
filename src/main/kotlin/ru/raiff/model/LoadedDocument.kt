package ru.raiff.model

import jakarta.persistence.*
import org.hibernate.annotations.CreationTimestamp
import java.time.LocalDateTime

@Entity
data class LoadedDocument(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(nullable = false, length = 255)
    val filename: String,

    @Column(name = "content_hash", nullable = false, length = 64)
    val contentHash: String,

    @Column(name = "document_type", nullable = false, length = 10)
    val documentType: String,

    @Column(name = "chunk_count")
    val chunkCount: Int? = null,

    @Column(name = "loaded_at", nullable = false, updatable = false)
    @CreationTimestamp
    val loadedAt: LocalDateTime? = null
)