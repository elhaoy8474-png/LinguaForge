package com.linguaforge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.linguaforge.core.learning.AutoAnswerVerdict
import com.linguaforge.core.learning.ReviewCard
import com.linguaforge.core.learning.ReviewDirection
import com.linguaforge.core.learning.ReviewGrade
import com.linguaforge.core.learning.ReviewSession
import com.linguaforge.core.learning.ReviewSessionEngine

private fun intervalLabel(days: Int): String =
    if (days == 1) "بعد يوم" else "بعد $days يوم"

@Composable
internal fun ReviewSessionScreen(
    session: ReviewSession?,
    dueCount: Int,
    newCount: Int,
    onStart: () -> Unit,
    onReveal: () -> Unit,
    onTypedChange: (String) -> Unit,
    onCheckTyped: () -> Unit,
    onGrade: (ReviewGrade) -> Unit,
    onExit: () -> Unit,
    onOpenWord: (String) -> Unit,
    ttsReady: Boolean,
    speak: (String, Float) -> Boolean
) {
    Page("جلسة المراجعة") {
        when {
            session == null -> ReviewIntro(dueCount, newCount, onStart)
            session.finished -> ReviewSummary(session, onStart, onExit)
            else -> ReviewCardBody(
                session = session,
                onReveal = onReveal,
                onTypedChange = onTypedChange,
                onCheckTyped = onCheckTyped,
                onGrade = onGrade,
                onOpenWord = onOpenWord,
                ttsReady = ttsReady,
                speak = speak
            )
        }
    }
}

@Composable
private fun ReviewIntro(dueCount: Int, newCount: Int, onStart: () -> Unit) {
    Text("الكلمات المستحقة اليوم: $dueCount", style = MaterialTheme.typography.titleMedium)
    Text("كلمات جديدة متاحة: $newCount")
    Spacer(Modifier.height(10.dp))
    Text(
        "الجلسة دي بتسألك قبل ما تشوف الإجابة، وبعدها بتقيّم نفسك: " +
            "لم أتذكر / صعب / جيد / سهل. التقييم هو اللي بيحدد إمتى الكلمة ترجعلك تاني، " +
            "فالكلمة اللي بتنساها بترجع بسرعة واللي عرفتها بتبعد."
    )
    Spacer(Modifier.height(10.dp))
    Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
        Text("ابدأ جلسة مراجعة")
    }
    Text(
        "لو مفيش كلمات مستحقة، الجلسة هتبدأ بكلمات جديدة عشان تفضل ماشي.",
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun ReviewCardBody(
    session: ReviewSession,
    onReveal: () -> Unit,
    onTypedChange: (String) -> Unit,
    onCheckTyped: () -> Unit,
    onGrade: (ReviewGrade) -> Unit,
    onOpenWord: (String) -> Unit,
    ttsReady: Boolean,
    speak: (String, Float) -> Boolean
) {
    val card: ReviewCard = requireNotNull(session.current)
    val preview = ReviewSessionEngine.previewIntervals(card)

    Text("بطاقة ${session.position} من ${session.total}")
    Text(
        when (card.direction) {
            ReviewDirection.FOREIGN_TO_ARABIC -> "اتذكر معنى الكلمة"
            ReviewDirection.ARABIC_TO_FOREIGN -> "اكتب الكلمة باللغة اللي بتتعلمها"
        },
        style = MaterialTheme.typography.labelLarge
    )
    Spacer(Modifier.height(10.dp))

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.End) {
            if (card.direction == ReviewDirection.FOREIGN_TO_ARABIC) {
                ForeignText(card.prompt, MaterialTheme.typography.headlineMedium)
                Button(onClick = { speak(card.original, 1.0f) }, enabled = ttsReady) { Text("🔊 اسمع") }
            } else {
                Text(card.prompt, style = MaterialTheme.typography.headlineSmall)
            }

            Spacer(Modifier.height(10.dp))

            when {
                !session.revealed && card.direction == ReviewDirection.ARABIC_TO_FOREIGN -> {
                    BasicTextField(
                        value = session.typedAnswer,
                        onValueChange = onTypedChange,
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        singleLine = true,
                        decorationBox = { inner ->
                            if (session.typedAnswer.isEmpty()) Text("اكتب الكلمة هنا…")
                            inner()
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onCheckTyped, enabled = session.typedAnswer.isNotBlank()) {
                            Text("تحقق")
                        }
                        OutlinedButton(onClick = onReveal) { Text("ورّيني الإجابة") }
                    }
                }

                !session.revealed -> {
                    Button(onClick = onReveal, modifier = Modifier.fillMaxWidth()) {
                        Text("ورّيني الإجابة")
                    }
                }

                else -> {
                    Text("الإجابة: ${card.answer}", style = MaterialTheme.typography.titleLarge)
                    Text("النطق بالعربي: ${card.arabicPronunciation}")
                    Text("IPA: ${card.ipa}")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { speak(card.original, 1.0f) }, enabled = ttsReady) { Text("🔊 عادي") }
                        OutlinedButton(onClick = { speak(card.original, 0.6f) }, enabled = ttsReady) {
                            Text("🐢 بطيء")
                        }
                    }
                    session.autoVerdict?.let { verdict ->
                        Text(
                            when (verdict) {
                                AutoAnswerVerdict.CORRECT -> "إجابتك مطابقة."
                                AutoAnswerVerdict.NEAR -> "إجابتك قريبة، فيها فرق بسيط."
                                AutoAnswerVerdict.WRONG -> "إجابتك مختلفة عن الكلمة المطلوبة."
                            },
                            color = when (verdict) {
                                AutoAnswerVerdict.CORRECT -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.error
                            }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("قيّم نفسك بصراحة، والتقييم بيحدد موعد الرجوع:", style = MaterialTheme.typography.titleSmall)
                    ReviewGrade.entries.forEach { grade ->
                        OutlinedButton(
                            onClick = { onGrade(grade) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                        ) {
                            Text("${grade.labelArabic} — ${intervalLabel(preview.getValue(grade))}")
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            TextButton(onClick = { onOpenWord(card.wordId) }) { Text("تفاصيل الكلمة") }
        }
    }
}

@Composable
private fun ReviewSummary(session: ReviewSession, onStart: () -> Unit, onExit: () -> Unit) {
    Text("خلصت الجلسة", style = MaterialTheme.typography.headlineSmall)
    Text("بطاقات راجعتها: ${session.graded.size}")
    Text("عرفتها: ${session.rememberedCount}")
    Text("محتاجة مراجعة قريبة: ${session.graded.size - session.rememberedCount}")
    Spacer(Modifier.height(10.dp))
    Text(
        "الكلمات اللي قلتها \"لم أتذكر\" رجعت لبكرة، واللي قلتها \"سهل\" بعدت أكتر. " +
            "ده اللي بيخلي المراجعة تثبت الكلمة بدل ما تعرضها.",
        style = MaterialTheme.typography.bodyMedium
    )
    Spacer(Modifier.height(10.dp))
    Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text("جلسة تانية") }
    TextButton(onClick = onExit) { Text("رجوع للرئيسية") }
}
