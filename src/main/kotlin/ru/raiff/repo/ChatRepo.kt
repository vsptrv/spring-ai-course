package ru.raiff.repo

import org.springframework.context.annotation.Primary
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import ru.raiff.model.Chat

@Primary
@Repository
interface ChatRepo : JpaRepository<Chat, Long>