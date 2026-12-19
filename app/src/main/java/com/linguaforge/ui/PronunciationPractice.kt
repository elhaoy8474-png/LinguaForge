package com.linguaforge.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.linguaforge.core.content.WordEntry
import com.linguaforge.core.learning.PronunciationBand
import com.linguaforge.core.learning.PronunciationCoach
import com.linguaforge.core.learning.PronunciationVerdict
import com.linguaforge.core.speech.SpeechFailureReason
import com.linguaforge.core.speech.SpeechInputState
import com.linguaforge.core.speech.AssessmentFeedback
import com.linguaforge.core.speech.AssessmentResult
import com.linguaforge.core.speech.SpeechRecognitionController
import com.linguaforge.core.speech.VoiceRecorder
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import java.io.File

enum class MicPermissionState { GRANTED, ASKABLE, BLOCKED }

/** Microphone permission with the "don't ask again" case handled instead of silently failing. */
@Composable
fun rememberMicPermission(): Pair<MicPermissionState, () -> Unit> {
    val context = LocalContext.current
    val activity = context.findActivity()
    var state by remember {
        mutableStateOf(
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                MicPermissionState.GRANTED
            } else {
                MicPermissionState.ASKABLE
            }
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        state = when {
            granted -> MicPermissionState.GRANTED
            activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.RECORD_AUDIO
                ) -> MicPermissionState.ASKABLE

            else -> MicPermissionState.BLOCKED
        }
    }
    val request = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            state = MicPermissionState.GRANTED
        } else {
            launcher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    return state to request
}

fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

internal fun failureMessage(reason: SpeechFailureReason): String = when (reason) {
    SpeechFailureReason.NO_MICROPHONE ->
        "مفيش ميكروفون متاح أو خدمة التعرف على الكلام غير مثبتة على الجهاز."

    SpeechFailureReason.PERMISSION_DENIED ->
        "التطبيق مش مسموح له بالميكروفون. اضغط الزر واسمح بالإذن."

    SpeechFailureReason.NOTHING_HEARD ->
        "مسمعتش حاجة. قرّب الموبايل من بقك وانطق الكلمة بوضوح، وجرّب تاني."

    SpeechFailureReason.NETWORK ->
        "التعرف على الكلام محتاج إنترنت على الجهاز ده، والاتصال مش متاح. جرّب بعد ما تتصل."

    SpeechFailureReason.LANGUAGE_NOT_SUPPORTED ->
        "التعرف على الكلام على جهازك مش بيدعم اللغة دي. نزّل حزمة اللغة من إعدادات الجهاز."

    SpeechFailureReason.BUSY ->
        "محرك التعرف مشغول من محاولة سابقة. استنى لحظة وجرّب تاني."

    SpeechFailureReason.TIMEOUT ->
        "المحرك ماردّش خلال ١٥ ثانية. جرّب تاني، ولو اتكرر نزّل بيانات اللغة."

    SpeechFailureReason.UNKNOWN ->
        "حصل خطأ غير معروف في التسجيل. جرّب تاني."
}

/**
 * Pronunciation help that only claims what it can prove: hear the word at normal and
 * slow speed, the romanisation and the Arabic phonetic hint, then record and get a
 * verdict based on the text the device's recogniser heard.
 */
@Composable
fun PronunciationPractice(
    word: WordEntry,
    languageTag: String,
    controller: SpeechRecognitionController,
    ttsReady: Boolean,
    speak: (String, Float) -> Boolean,
    onVerdict: (PronunciationVerdict?) -> Unit = {},
    recorder: VoiceRecorder? = null,
    assess: (suspend (File, String) -> AssessmentResult?)? = null
) {
    val speechState by controller.state.collectAsState()
    val (permission, requestPermission) = rememberMicPermission()
    val context = LocalContext.current
    var verdict by remember(word.id) { mutableStateOf<PronunciationVerdict?>(null) }
    var assessment by remember(word.id) { mutableStateOf<AssessmentResult?>(null) }
    var assessing by remember(word.id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(word.id) {
        verdict = null
        onVerdict(null)
        controller.reset()
    }
    LaunchedEffect(speechState) {
        val heard = speechState as? SpeechInputState.Heard
        if (heard != null) {
            val computed = PronunciationCoach.evaluate(word.original, heard.text)
            verdict = computed
            onVerdict(computed)
        }
    }

    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.End) {
            Text("النطق", style = MaterialTheme.typography.titleMedium)
            ForeignText(word.original, MaterialTheme.typography.headlineMedium)
            Text("IPA: ${word.ipa}")
            Text("النطق بالعربي: ${word.arabicPronunciation}")

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { speak(word.original, 1.0f) }, enabled = ttsReady) { Text("🔊 عادي") }
                OutlinedButton(onClick = { speak(word.original, 0.6f) }, enabled = ttsReady) { Text("🐢 بطيء") }
            }

            Spacer(Modifier.height(8.dp))
            when {
                permission == MicPermissionState.BLOCKED -> {
                    Text(
                        "إذن الميكروفون مرفوض نهائياً، فالتسجيل مش هيشتغل.",
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(onClick = { openAppSettings(context) }) { Text("افتح إعدادات التطبيق") }
                }

                speechState is SpeechInputState.Listening -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.height(20.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("  جاري الاستماع… انطق الكلمة")
                    }
                    OutlinedButton(onClick = { controller.stopListening() }) { Text("خلصت الكلام") }
                }

                else -> {
                    Button(onClick = {
                        verdict = null
                        onVerdict(null)
                        controller.reset()
                        if (permission == MicPermissionState.GRANTED) {
                            controller.start(languageTag)
                        } else {
                            requestPermission()
                        }
                    }) { Text("🎙 سجّل نطقك") }
                }
            }

            (speechState as? SpeechInputState.Failed)?.let { failed ->
                Text(failureMessage(failed.reason), color = MaterialTheme.colorScheme.error)
            }

            verdict?.let { result ->
                Spacer(Modifier.height(8.dp))
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        Text(
                            when (result.band) {
                                PronunciationBand.CLOSE -> "قريب جداً — ${result.score}%"
                                PronunciationBand.NEAR -> "قريب — ${result.score}%"
                                PronunciationBand.OFF -> "بعيد — ${result.score}%"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (result.isClose) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                        Text(result.messageArabic)
                        ForeignText(result.recognized, MaterialTheme.typography.titleMedium)
                        TextButton(onClick = {
                            verdict = null
                            onVerdict(null)
                            controller.reset()
                        }) { Text("جرّب تاني") }
                    }
                }
            }

            Text(
                if (assess == null) PronunciationCoach.LIMITS_ARABIC else ONLINE_HINT,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (assessing) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.height(18.dp))
                    Text("  جاري تقييم الصوت…")
                }
            }
            assessment?.let { result ->
                Spacer(Modifier.height(8.dp))
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        Text("تقييم الصوت", style = MaterialTheme.typography.titleMedium)
                        Text(AssessmentFeedback.arabic(result, languageTag))
                        TextButton(onClick = { assessment = null }) { Text("إخفاء") }
                    }
                }
            }
        }
    }

    if (recorder != null) {
        SelfCompareCard(
            recorder = recorder,
            playReference = { speak(word.original, 1.0f) },
            ttsReady = ttsReady,
            sendsToMicrosoft = assess != null,
            onRecorded = { file ->
                assessment = null
                if (file != null && assess != null) {
                    assessing = true
                    scope.launch {
                        val result = runCatching { assess.invoke(file, word.original) }.getOrNull()
                        assessment = result
                        assessing = false
                    }
                }
            }
        )
    }
}

private const val ONLINE_HINT =
    "التقييم ده من خدمة أونلاين على الصوت نفسه، بدرجة لكل صوت. لو الإنترنت قطع أو المفتاح مش متسجل، التطبيق بيرجع للتقدير التقريبي ومش بيوقف الدرس."
