package com.linguaforge.ui.frequency

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.linguaforge.core.content.frequency.FrequencyContent
import com.linguaforge.core.content.frequency.FrequencyPack
import com.linguaforge.core.content.frequency.FrequencyPhrase

/**
 * Browse the high-frequency phrase packs.
 *
 * [speak] receives the language code and the text so the caller can route it to
 * the conversation speaker, which owns its own TextToSpeech engine and can
 * change language per phrase without disturbing the lesson voice.
 */
@Composable
fun FrequencyPhrasebookScreen(speak: (languageCode: String, text: String) -> Unit) {
    var selectedLanguage by rememberSaveable { mutableStateOf("ko") }
    val pack: FrequencyPack? = remember(selectedLanguage) {
        FrequencyContent.byLanguage(selectedLanguage)
    }
    var selectedCategory by remember(selectedLanguage) {
        mutableStateOf(pack?.categories?.firstOrNull()?.id.orEmpty())
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text("العبارات الأكثر استخداماً", style = MaterialTheme.typography.headlineSmall)
        Text(
            "كلمات وجُمل تُقال فعلاً في الحياة اليومية، مرتبة بالموقف.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FrequencyContent.packs.forEach { candidate ->
                FilterChip(
                    selected = candidate.languageCode == selectedLanguage,
                    onClick = {
                        selectedLanguage = candidate.languageCode
                        selectedCategory = candidate.categories.firstOrNull()?.id.orEmpty()
                    },
                    label = { Text(candidate.displayNameArabic) }
                )
            }
        }

        if (pack == null) {
            Text("لا يوجد محتوى لهذه اللغة بعد.")
            return
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            pack.categories.sortedBy { it.order }.forEach { category ->
                FilterChip(
                    selected = category.id == selectedCategory,
                    onClick = { selectedCategory = category.id },
                    label = { Text(category.titleArabic) }
                )
            }
        }

        val phrases = pack.phrases.filter { it.categoryId == selectedCategory }
        Text(
            "${phrases.size} عبارة في ${pack.displayNameArabic}",
            style = MaterialTheme.typography.labelMedium
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(phrases, key = { phrase -> phrase.id }) { phrase ->
                PhraseCard(
                    phrase = phrase,
                    onSpeak = { speak(pack.languageCode, phrase.script) },
                    onSpeakArabic = { speak("ar", phrase.arabicPronunciation) },
                    onSpeakExample = {
                        speak(
                            pack.languageCode,
                            phrase.exampleScript.ifBlank { phrase.script }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun PhraseCard(
    phrase: FrequencyPhrase,
    onSpeak: () -> Unit,
    onSpeakArabic: () -> Unit,
    onSpeakExample: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
            ForeignLine(phrase.script, MaterialTheme.typography.headlineSmall)
            Text("النطق اللاتيني: ${phrase.romanization}", style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("بالعربي: ${phrase.arabicPronunciation}", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.width(6.dp))
                TextButton(onClick = onSpeakArabic) { Text("🔊") }
            }
            Text("المعنى: ${phrase.arabicMeaning}", style = MaterialTheme.typography.bodyMedium)
            if (phrase.exampleScript.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                ForeignLine(phrase.exampleScript, MaterialTheme.typography.titleSmall)
                Text("المثال: ${phrase.exampleArabicMeaning}", style = MaterialTheme.typography.bodySmall)
                if (phrase.exampleArabicPronunciation.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "نطق المثال: ${phrase.exampleArabicPronunciation}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.width(6.dp))
                        TextButton(onClick = onSpeakArabic) { Text("🔊") }
                    }
                }
                TextButton(onClick = onSpeakExample) { Text("🔊 استمع للمثال") }
            }
            if (phrase.usageNoteArabic.isNotBlank()) {
                Text(phrase.usageNoteArabic, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onSpeak) { Text("🔊 استمع") }
        }
    }
}

@Composable
private fun ForeignLine(value: String, style: TextStyle) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            value,
            style = style,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start
        )
    }
}
