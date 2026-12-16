package com.linguaforge.data.repository

import com.linguaforge.core.content.WordEntry
import com.linguaforge.core.content.ru.RussianA0Content
import com.linguaforge.data.local.LinguaForgeDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ContentRepository(
    private val dao: LinguaForgeDao
) {
    /**
     * Safe to call whenever the app starts: this only upserts content rows.
     * Learner progress lives in a separate table and is never overwritten.
     */
    suspend fun syncRussianA0() {
        dao.replaceLanguageContent(
            languageCode = "ru",
            items = RussianA0Content.words.map(WordContentMapper::toEntity)
        )
    }
    fun observeWords(languageCode: String): Flow<List<WordEntry>> =
        dao.observeWords(languageCode).map { rows -> rows.map(WordContentMapper::fromEntity) }

    suspend fun addCustomWord(word: WordEntry) {
        require(word.languageCode in setOf("ru", "ko", "it"))
        require(word.examples.size == 2) { "Custom words must include two example sentences" }
        require(word.original.isNotBlank() && word.primaryMeaning.isNotBlank())
        dao.upsertWordContent(listOf(WordContentMapper.toEntity(word)))
    }
}
