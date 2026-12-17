package com.linguaforge.data.repository

import com.linguaforge.core.content.LanguageCatalog
import com.linguaforge.core.content.WordEntry
import com.linguaforge.data.local.LinguaForgeDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ContentRepository(
    private val dao: LinguaForgeDao
) {
    /**
     * Safe to call whenever the app starts or the learner switches language: this
     * only upserts content rows. Learner progress lives in a separate table and is
     * never overwritten. An unknown code is ignored so a stale stored value cannot
     * leave the vocabulary empty.
     */
    suspend fun syncLanguageContent(languageCode: String) {
        val content = LanguageCatalog.byCode(languageCode) ?: return
        dao.replaceLanguageContent(
            languageCode = content.languageCode,
            items = content.words.map(WordContentMapper::toEntity)
        )
    }
    fun observeWords(languageCode: String): Flow<List<WordEntry>> =
        dao.observeWords(languageCode).map { rows -> rows.map(WordContentMapper::fromEntity) }

    suspend fun addCustomWord(word: WordEntry) {
        require(LanguageCatalog.isSupported(word.languageCode)) {
            "Unsupported language: ${word.languageCode}"
        }
        require(word.examples.size == 2) { "Custom words must include two example sentences" }
        require(word.original.isNotBlank() && word.primaryMeaning.isNotBlank())
        dao.upsertWordContent(listOf(WordContentMapper.toEntity(word)))
    }
}
