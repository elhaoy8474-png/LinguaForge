package com.linguaforge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.linguaforge.core.content.EarDrill
import com.linguaforge.core.content.EarPair
import com.linguaforge.core.content.frequency.FrequencyContent
import com.linguaforge.core.learning.PronunciationBand
import com.linguaforge.core.learning.PronunciationCoach
import com.linguaforge.core.speech.SpeechInputState
import com.linguaforge.core.speech.AssessmentFeedback
import com.linguaforge.core.speech.AssessmentResult
import com.linguaforge.core.speech.SpeechRecognitionController
import com.linguaforge.core.speech.VoiceRecorder
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

/**
 * Stage 1 — listen and speak.
 *
 * The learner hears a high-frequency phrase, sees only its Arabic meaning and the Arabic
 * pronunciation hint, and says it. The target script is not on screen: the point of this
 * stage is the sound-to-meaning link, and a letter the learner has never met would only
 * give the eye something to do. Every phrase carries audio for the phrase itself, the
 * Arabic hint and the example sentence.
 */
private data class SpeakItem(
    val id: String,
    val script: String,
    val arabicMeaning: String,
    val arabicPronunciation: String,
    val exampleScript: String,
    val exampleArabicMeaning: String,
    val exampleArabicPronunciation: String
)

private const val SPEAK_GROUP = 10

@Composable
internal fun ListenSpeakScreen(
    languageCode: String,
    displayNameArabic: String,
    speechLocaleTag: String,
    speak: (String, Float) -> Boolean,
    speakArabic: (String) -> Boolean,
    ttsReady: Boolean,
    controller: SpeechRecognitionController,
    recorder: VoiceRecorder? = null,
    assess: (suspend (File, String) -> AssessmentResult?)? = null
) {
    val items = remember(languageCode) {
        FrequencyContent.byLanguage(languageCode)?.phrases.orEmpty().map { phrase ->
            SpeakItem(
                id = phrase.id,
                script = phrase.script,
                arabicMeaning = phrase.arabicMeaning,
                arabicPronunciation = phrase.arabicPronunciation,
                exampleScript = phrase.exampleScript,
                exampleArabicMeaning = phrase.exampleArabicMeaning,
                exampleArabicPronunciation = phrase.exampleArabicPronunciation
            )
        }
    }

    if (items.isEmpty()) {
        Page("اسمع وتكلّم — $displayNameArabic") {
            Text("لسه مفيش عبارات للغة دي. جرّب لغة تانية من اختيار اللغة.")
        }
        return
    }

    var groupStart by rememberSaveable(languageCode) { mutableIntStateOf(0) }
    var index by rememberSaveable(languageCode) { mutableIntStateOf(0) }
    var revealed by rememberSaveable(languageCode) { mutableStateOf(false) }
    var verdictText by rememberSaveable(languageCode) { mutableStateOf("") }
    var assessment by rememberSaveable(languageCode) { mutableStateOf<AssessmentResult?>(null) }
    var assessing by remember(languageCode) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val speechState by controller.state.collectAsState()
    val (permission, requestPermission) = rememberMicPermission()
    val context = LocalContext.current

    val group = items.drop(groupStart).take(SPEAK_GROUP)
    val current = group.getOrNull(index)

    LaunchedEffect(speechState) {
        val heard = speechState as? SpeechInputState.Heard
        if (heard != null && current != null) {
            val verdict = PronunciationCoach.evaluate(current.script, heard.text)
            verdictText = when (verdict.band) {
                PronunciationBand.CLOSE -> "سمعت الكلمة صح — تقدير تقريبي."
                PronunciationBand.NEAR -> "قريب — تقدير تقريبي، جرّب تاني أهدى."
                PronunciationBand.OFF -> "مش واضحة. اسمع تاني وجرّب."
            }
        }
    }

    if (current == null) {
        Page("خلصت المجموعة") {
            Text("خلّصت ${group.size} عبارة من ${displayNameArabic}. التكرار هو اللي بيثبّت الصوت، مش المذاكرة.")
            Spacer(Modifier.height(10.dp))
            val hasMore = groupStart + SPEAK_GROUP < items.size
            if (hasMore) {
                Button(onClick = {
                    groupStart += SPEAK_GROUP
                    index = 0
                    revealed = false
                    verdictText = ""
                }) { Text("المجموعة اللي بعدها") }
            }
            OutlinedButton(onClick = {
                groupStart = 0
                index = 0
                revealed = false
                verdictText = ""
            }) { Text("أعد من الأول") }
        }
        return
    }

    Page("اسمع وتكلّم — $displayNameArabic") {
        Text("العبارة ${index + 1} من ${group.size}")
        Text("اسمع، افهم المعنى، وبعدين قولها. الحروف مش ظاهرة في المرحلة دي.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.End) {
                Text(current.arabicMeaning, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(6.dp))
                Text("النطق بالعربي: ${current.arabicPronunciation}")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { speak(current.script, 1.0f) }, enabled = ttsReady) { Text("🔊 اسمع") }
                    OutlinedButton(onClick = { speak(current.script, 0.6f) }, enabled = ttsReady) { Text("🐢 بطيء") }
                    OutlinedButton(onClick = { speakArabic(current.arabicPronunciation) }, enabled = ttsReady) { Text("🔊 النطق") }
                }

                if (current.exampleScript.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text("مثال", style = MaterialTheme.typography.titleSmall)
                    if (revealed) {
                        ForeignText(current.exampleScript, MaterialTheme.typography.titleMedium)
                    }
                    Text(current.exampleArabicMeaning)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { speak(current.exampleScript, 1.0f) }, enabled = ttsReady) {
                            Text("🔊 الجملة")
                        }
                        OutlinedButton(onClick = { speakArabic(current.exampleArabicPronunciation) }, enabled = ttsReady) {
                            Text("🔊 نطقها بالعربي")
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                when {
                    permission == MicPermissionState.BLOCKED -> {
                        Text("إذن الميكروفون مرفوض، فالتسجيل مش هيشتغل.", color = MaterialTheme.colorScheme.error)
                        Button(onClick = { openAppSettings(context) }) { Text("افتح إعدادات التطبيق") }
                    }

                    speechState is SpeechInputState.Listening -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.height(20.dp))
                            Text("  جاري الاستماع… قول العبارة")
                        }
                        OutlinedButton(onClick = { controller.stopListening() }) { Text("خلصت الكلام") }
                    }

                    else -> {
                        Button(onClick = {
                            verdictText = ""
                            controller.reset()
                            if (permission == MicPermissionState.GRANTED) {
                                controller.start(speechLocaleTag)
                            } else {
                                requestPermission()
                            }
                        }) { Text("🎙 قول العبارة") }
                    }
                }
                (speechState as? SpeechInputState.Failed)?.let { failed ->
                    Text(failureMessage(failed.reason), color = MaterialTheme.colorScheme.error)
                }
                if (verdictText.isNotBlank()) {
                    Text(verdictText, color = MaterialTheme.colorScheme.secondary)
                    Text(PronunciationCoach.LIMITS_ARABIC, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(Modifier.height(8.dp))
                if (!revealed) {
                    TextButton(onClick = { revealed = true }) { Text("أظهر المكتوب") }
                } else {
                    ForeignText(current.script, MaterialTheme.typography.headlineSmall)
                    Text("الحروف دي هتتعلمها في المرحلة الثالثة — دلوقتي كفاية إنك تعرف شكلها.")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        controller.reset()
                        verdictText = ""
                        revealed = false
                        index += 1
                    }) { Text("اللي بعدها ←") }
                    TextButton(onClick = {
                        controller.reset()
                        verdictText = ""
                        revealed = false
                        index += 1
                    }) { Text("تخطي") }
                }
            }
        }
        if (recorder != null) {
            SelfCompareCard(
                recorder = recorder,
                playReference = { speak(current.script, 1.0f) },
                ttsReady = ttsReady,
                sendsToMicrosoft = assess != null,
                onRecorded = { file ->
                    assessment = null
                    if (file != null && assess != null) {
                        assessing = true
                        scope.launch {
                            assessment = runCatching { assess.invoke(file, current.script) }.getOrNull()
                            assessing = false
                        }
                    }
                }
            )
        }
        if (assessing) Text("جاري تقييم الصوت…")
        assessment?.let { result ->
            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.End) {
                    Text("تقييم الصوت", style = MaterialTheme.typography.titleMedium)
                    Text(AssessmentFeedback.arabic(result, displayNameArabic))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "المرحلة دي كلها سماع وكلام. مفيش حروف ومفيش كتابة، ومفيش حاجة إجبارية: كل عبارة ينفع تتخطاها.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/**
 * Stage 2 — sound discrimination.
 *
 * One contrast at a time: the app plays one of two real words and the learner picks which
 * one he heard, using the Arabic hints as labels. The letters stay behind a reveal button,
 * because letters arrive in stage 3.
 */
@Composable
internal fun EarDrillScreen(
    drills: List<EarDrill>,
    displayNameArabic: String,
    speak: (String, Float) -> Boolean,
    ttsReady: Boolean
) {
    if (drills.isEmpty()) {
        Page("تمييز الأصوات") {
            Text("لسه مفيش تدريب أصوات للغة دي.")
        }
        return
    }

    data class Round(val drill: EarDrill, val pair: EarPair, val playSecond: Boolean)

    val rounds = remember(drills) {
        drills.flatMap { drill ->
            drill.pairs.mapIndexed { pairIndex, pair -> Round(drill, pair, (pairIndex % 2) == 1) }
        }
    }

    var roundIndex by rememberSaveable { mutableIntStateOf(0) }
    var answer by rememberSaveable { mutableIntStateOf(-1) } // -1 unanswered, 0 first, 1 second
    var showLetters by rememberSaveable { mutableStateOf(false) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var answeredCount by rememberSaveable { mutableIntStateOf(0) }
    var shuffleSeed by remember { mutableIntStateOf(Random.nextInt()) }

    val round = rounds.getOrNull(roundIndex)
    if (round == null) {
        Page("خلصت التدريب") {
            Text("أجبت صح على $score من $answeredCount.")
            Text("التدريب ده أهم حاجة في التطبيق: العربي اللي مش بيفرّق بين الصوتين دول كلامه بيطلع غير مفهوم حتى لو الكلمة صح.")
            Spacer(Modifier.height(10.dp))
            Button(onClick = {
                roundIndex = 0
                answer = -1
                score = 0
                answeredCount = 0
                showLetters = false
                shuffleSeed = Random.nextInt()
            }) { Text("أعد التدريب") }
        }
        return
    }

    val playedSecond = (round.playSecond xor (shuffleSeed % 2 == 0))
    val played = if (playedSecond) round.pair.second else round.pair.first
    val playedHint = if (playedSecond) round.pair.secondHint else round.pair.firstHint

    Page("تمييز الأصوات — $displayNameArabic") {
        Text(round.drill.titleArabic, style = MaterialTheme.typography.titleMedium)
        Text(round.drill.whyArabic, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.End) {
                Text("هتسمع واحدة من الكلمتين. اختار اللي سمعتها.", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { speak(played, 0.85f) }, enabled = ttsReady) { Text("🔊 اسمع تاني") }
                OutlinedButton(onClick = { speak(round.pair.first, 0.85f); }, enabled = ttsReady) { Text("🔊 الأولى") }
                OutlinedButton(onClick = { speak(round.pair.second, 0.85f) }, enabled = ttsReady) { Text("🔊 التانية") }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        0 to (round.pair.firstHint + " — " + round.pair.firstMeaning),
                        1 to (round.pair.secondHint + " — " + round.pair.secondMeaning)
                    ).forEach { (side, label) ->
                        val chosen = answer == side
                        val correct = side == if (playedSecond) 1 else 0
                        val mark = when {
                            answer < 0 -> ""
                            chosen -> if (correct) " ✓" else " ✗"
                            correct && answer >= 0 -> " ←"
                            else -> ""
                        }
                        TextButton(
                            enabled = answer < 0,
                            onClick = {
                                answer = side
                                answeredCount += 1
                                if (correct) score += 1
                            }
                        ) { Text(label + mark) }
                    }
                }

                if (answer >= 0) {
                    val correct = (answer == 1) == playedSecond
                    Text(
                        if (correct) "صح — اللي سمعته هو $playedHint." else "اللي سمعته كان $playedHint.",
                        color = if (correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    if (showLetters) {
                        Text(round.pair.firstLetter + "   |   " + round.pair.secondLetter)
                    } else {
                        TextButton(onClick = { showLetters = true }) { Text("أظهر الحروف") }
                    }
                    Button(onClick = {
                        roundIndex += 1
                        answer = -1
                        showLetters = false
                    }) { Text("اللي بعده ←") }
                    TextButton(onClick = {
                        roundIndex += 1
                        answer = -1
                        showLetters = false
                    }) { Text("تخطي") }
                }

                Spacer(Modifier.height(6.dp))
                Text(round.drill.tipArabic, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("نتيجتك: $score من $answeredCount")
    }
}
