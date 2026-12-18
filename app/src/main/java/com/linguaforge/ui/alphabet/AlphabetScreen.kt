package com.linguaforge.ui.alphabet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.linguaforge.ui.theme.TargetFontFamily
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.linguaforge.R
import com.linguaforge.core.content.AlphabetEntry
import com.linguaforge.core.content.frequency.FrequencyContent
import com.linguaforge.core.content.frequency.FrequencyPhrase
import com.linguaforge.core.content.LanguageContent

/**
 * The alphabet as its own learnable set: every letter with its sound, an example
 * word and a play button that speaks the example in the target language.
 */
@Composable
fun AlphabetScreen(
    language: LanguageContent,
    ttsReady: Boolean,
    speak: (String) -> Boolean,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(Modifier.padding(top = 16.dp, bottom = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(R.drawable.ic_back),
                        contentDescription = "رجوع",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp).clip(CircleShape).clickable { onBack() }
                    )
                    Spacer(Modifier.size(10.dp))
                    Text("حروف ${language.displayNameArabic} وأصواتها", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "لكل حرف صوته التقريبي بالعربية ومثال مسموع. اضغط زر التشغيل لتسمع المثال.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!ttsReady) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "محرك النطق غير متاح لهذه اللغة على الجهاز، فزر التشغيل معطّل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        items(language.alphabet) { entry ->
            AlphabetRow(entry = entry, ttsReady = ttsReady, speak = speak)
        }
        val numbers = FrequencyContent.byLanguage(language.languageCode)
            ?.categories?.filter { it.titleArabic.contains("الأرقام") }
            ?.flatMap { category ->
                FrequencyContent.phrasesFor(language.languageCode, category.id)
            }
            .orEmpty()
        if (numbers.isNotEmpty()) {
            item {
                Column(Modifier.padding(top = 18.dp)) {
                    Text("الأرقام", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "كل رقم مكتوب بلغة المسار مع نطقه بالعربية. اضغط 🔊 لتسمعه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(numbers) { phrase ->
                NumberRow(phrase = phrase, ttsReady = ttsReady, speak = speak)
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun NumberRow(phrase: FrequencyPhrase, ttsReady: Boolean, speak: (String) -> Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(phrase.arabicMeaning, style = MaterialTheme.typography.bodyMedium)
            Text(phrase.arabicPronunciation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .clickable(enabled = ttsReady) { speak(phrase.script) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_speaker),
                contentDescription = "تشغيل",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.size(10.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(phrase.script, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = TargetFontFamily))
        }
    }
}

@Composable
private fun AlphabetRow(entry: AlphabetEntry, ttsReady: Boolean, speak: (String) -> Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(entry.sound, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(entry.exampleWord, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.size(10.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    if (ttsReady) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surfaceVariant
                )
                .clickable(enabled = ttsReady) {
                    val word = entry.exampleWord.substringBefore(" — ").trim()
                    speak(word.ifBlank { entry.character })
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_speaker),
                contentDescription = "تشغيل",
                tint = if (ttsReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.size(10.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                entry.character,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = TargetFontFamily),
                textAlign = TextAlign.Center
            )
        }
    }
}
