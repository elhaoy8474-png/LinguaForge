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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.linguaforge.core.speech.VoiceRecorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * His own voice next to the native audio, which is the comparison that needs no model and
 * no account: record, then hear the reference and his recording back to back and judge it
 * himself. The two are always labelled, so there is no doubt which one is which.
 */
@Composable
internal fun SelfCompareCard(
    recorder: VoiceRecorder,
    playReference: () -> Boolean,
    ttsReady: Boolean,
    sendsToMicrosoft: Boolean = false,
    onRecorded: (File?) -> Unit = {}
) {
    var recorded by remember { mutableStateOf<File?>(null) }
    var recording by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val (permission, requestPermission) = rememberMicPermission()
    val context = LocalContext.current

    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.End) {
            Text("قارن نطقك بالنطق الأصلي", style = MaterialTheme.typography.titleMedium)
            Text(
                "سجّل صوتك، وبعدها اسمع النطق الأصلي وتسجيلك ورا بعض. المقارنة بأذنك إنت، مفيش درجة ومفيش إنترنت.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))

            when {
                permission == MicPermissionState.BLOCKED -> {
                    Text("إذن الميكروفون مرفوض، فالتسجيل مش هيشتغل.", color = MaterialTheme.colorScheme.error)
                    Button(onClick = { openAppSettings(context) }) { Text("افتح إعدادات التطبيق") }
                }

                recording -> {
                    Text("جاري التسجيل… قول العبارة", color = MaterialTheme.colorScheme.secondary)
                    Button(onClick = {
                        recording = false
                        val file = recorder.stop()
                        recorded = file
                        onRecorded(file)
                        note = if (file == null) "مفيش صوت اتسجل. جرّب تاني." else "تم التسجيل."
                    }) { Text("⏹ خلصت") }
                }

                else -> {
                    Button(onClick = {
                        if (permission != MicPermissionState.GRANTED) {
                            requestPermission()
                            return@Button
                        }
                        note = ""
                        recorded = null
                        onRecorded(null)
                        if (recorder.start()) {
                            recording = true
                        } else {
                            note = "الميكروفون مشغول. اقفل التسجيل أو التعرف على الكلام وجرّب تاني."
                        }
                    }) { Text("🎙 سجّل صوتك") }
                }
            }

            recorded?.let { file ->
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { playReference() }, enabled = ttsReady) {
                        Text("▶️ النطق الأصلي")
                    }
                    OutlinedButton(onClick = { recorder.play(file) }) {
                        Text("▶️ تسجيلك")
                    }
                }
                Button(onClick = {
                    scope.launch {
                        recorder.stopPlayback()
                        playReference()
                        delay(1400)
                        recorder.play(file)
                    }
                }, enabled = ttsReady) { Text("🔁 بالتبادل: الأصلي ثم تسجيلك") }
                TextButton(onClick = {
                    recorder.stopPlayback()
                    file.delete()
                    recorded = null
                    onRecorded(null)
                    note = ""
                }) { Text("امسح التسجيل") }
            }

            if (note.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(note, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                if (sendsToMicrosoft) {
                    "التسجيل بيتحفظ مؤقتاً على الجهاز. وبما إن فيه مفتاح Azure محفوظ، تسجيل العبارة دي " +
                        "ونص العبارة بيتبعتوا لخدمة Microsoft عشان التقييم، وبيتمسحوا من الجهاز بعد كده. " +
                        "لو مسحت المفتاح من الإعدادات، مفيش حاجة بتتبعت."
                } else {
                    "التسجيل بيتحفظ مؤقتاً على الجهاز وبيتمسح لوحده بعد فترة، ومفيش مفتاح محفوظ " +
                        "فالتطبيق مش بيبعت التسجيل لأي مكان."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
