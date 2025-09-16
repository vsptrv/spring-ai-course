package ru.raiff.repo

import org.springframework.data.jpa.repository.JpaRepository
import ru.raiff.model.LoadedDocument

interface LoadedDocumentRepo : JpaRepository<LoadedDocument, Long> {
    fun existsByFilenameAndContentHash(filename: String, contentHash: String): Boolean
}