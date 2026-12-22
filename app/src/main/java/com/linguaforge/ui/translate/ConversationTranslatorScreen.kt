package com.linguaforge.ui.translate

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.linguaforge.core.translate.ConversationSide
import com.linguaforge.core.translate.ConversationTranslatorViewModel
import com.linguaforge.core.translate.ConversationTranslatorViewModelFactory
import com.linguaforge.core.translate.ConversationTurn
import com.linguaforge.core.translate.LanguageModelState
import com.linguaforge.core.translate.TranslationLanguage
import com.linguaforge.core.translate.TranslationLanguages

@Composable
fun ConversationTranslatorScreen(factory: ConversationTranslatorViewModelFactory) {
    val viewModel: ConversationTranslatorViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var pendingSide by remember { mutableStateOf<ConversationSide?>(null) }

    val microphonePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val side = pendingSide
        pendingSide = null
        if (granted && side != null) viewModel.startListening(side)
    }

    fun talk(side: ConversationSide) {
        val granted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startListening(side)
        } else {
            pendingSide = side
            microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    var showMicDetails by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text("المترجم الحواري", style = MaterialTheme.typography.headlineSmall)
        Text(
            "تختار لغتين، ثم يتحدث كل واحد بلغته والتطبيق يترجم له كتابةً ويقرأ الترجمة بصوت.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(6.dp))

        LanguagePicker(
            title = "لغتي أنا",
            selected = state.myLanguage,
            onSelect = viewModel::setMyLanguage
        )
        LanguagePicker(
            title = "لغة الطرف الآخر",
            selected = state.theirLanguage,
            onSelect = viewModel::setTheirLanguage
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = viewModel::swapLanguages) { Text("⇄ تبديل اللغتين") }
            TextButton(onClick = viewModel::retryModels) { Text("إعادة تحميل النموذج") }
            TextButton(onClick = viewModel::clearConversation) { Text("مسح المحادثة") }
        }

        MicStatusLine(
            systemAvailable = state.systemRecognitionAvailable,
            offlineCapable = state.micOfflineCapable,
            report = state.onDevice,
            expanded = showMicDetails,
            onToggle = { showMicDetails = !showMicDetails }
        )

        // Everything that can grow lives in this list, so the mic buttons below it can
        // never be pushed off the screen the way they were on his phone.
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item { ModelStatusRow(state.myLanguage, state.modelState(state.myLanguage.code)) }
            item { ModelStatusRow(state.theirLanguage, state.modelState(state.theirLanguage.code)) }

            state.statusMessage?.let { message ->
                item {
                    Text(
                        message,
                        color = if (state.statusIsError) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (state.sameLanguageSelected()) {
                item {
                    Text(
                        "اللغتان متطابقتان. اختر لغة مختلفة لأحد الطرفين.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            item {
                state.partial?.let { partial ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            Text("بتتكلم…", style = MaterialTheme.typography.labelSmall)
                            ForeignLine(partial + "…", MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                state.speaking?.let { side ->
                    Text(
                        if (side == ConversationSide.MINE) "بيقرأ الترجمة للطرف الآخر…" else "بيقرأ الترجمة بالعربي…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            item { HorizontalDivider(Modifier.padding(vertical = 4.dp)) }

            if (state.turns.isEmpty()) {
                item {
                    Text(
                        "لا توجد جُمل بعد. اضغط زر الميكروفون تحت وابدأ الكلام، أو اكتب الجملة بالأسفل.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                }
            } else {
                items(state.turns, key = { turn -> turn.id }) { turn ->
                    TurnCard(
                        turn = turn,
                        onReplay = { viewModel.replay(turn) },
                        onRetranslate = { viewModel.retranslate(turn) }
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = state.manualInput,
                    onValueChange = viewModel::updateManualInput,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("اكتب جملة لو الكلام مش واضح") },
                    maxLines = 2
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(
                        onClick = { viewModel.submitManualInput(ConversationSide.MINE) },
                        enabled = state.manualInput.isNotBlank() && state.translating == null
                    ) { Text("ترجم كلامي") }
                    TextButton(
                        onClick = { viewModel.submitManualInput(ConversationSide.THEIRS) },
                        enabled = state.manualInput.isNotBlank() && state.translating == null
                    ) { Text("ترجم كلام الطرف الآخر") }
                }
            }
        }

        // Pinned to the bottom on purpose: this is the control he opened the screen for.
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TalkButton(
                modifier = Modifier.weight(1f),
                label = if (state.listening == ConversationSide.MINE) "أستمع إليك…" else "🎙 أتحدث أنا",
                language = state.myLanguage,
                busy = state.listening == ConversationSide.MINE || state.translating == ConversationSide.MINE,
                enabled = !state.sameLanguageSelected() &&
                    (state.idle() || state.listening == ConversationSide.MINE),
                onClick = {
                    if (state.listening == ConversationSide.MINE) viewModel.stopListening()
                    else talk(ConversationSide.MINE)
                }
            )
            TalkButton(
                modifier = Modifier.weight(1f),
                label = if (state.listening == ConversationSide.THEIRS) "أستمع إليه…" else "🎙 يتحدث الطرف الآخر",
                language = state.theirLanguage,
                busy = state.listening == ConversationSide.THEIRS ||
                    state.translating == ConversationSide.THEIRS,
                enabled = !state.sameLanguageSelected() &&
                    (state.idle() || state.listening == ConversationSide.THEIRS),
                onClick = {
                    if (state.listening == ConversationSide.THEIRS) viewModel.stopListening()
                    else talk(ConversationSide.THEIRS)
                }
            )
        }
    }
}

@Composable
private fun MicStatusLine(
    systemAvailable: Boolean,
    offlineCapable: Boolean,
    report: com.linguaforge.core.speech.SpeechRecognitionController.OnDeviceReport,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val context = LocalContext.current
    val (text, ok) = when {
        !systemAvailable ->
            "الميكروفون مش هيشتغل: مفيش خدمة تعرّف على الكلام على الجهاز ده. ثبّت تطبيق «Google» " +
                "أو «خدمات الصوت من Google» من المتجر، وبعدها الميكروفون هيشتغل." to false

        offlineCapable ->
            "الميكروفون شغّال: التعرّف على الكلام بيحصل على الجهاز نفسه من غير إنترنت." to true

        else ->
            "الميكروفون شغّال: التعرّف على الكلام بيستخدم خدمة النظام، فبيحتاج إنترنت وقت الكلام. " +
                "الترجمة نفسها شغّالة بدون نت بعد تثبيت النموذج." to true
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = if (ok) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onToggle) {
                    Text(if (expanded) "إخفاء التفاصيل" else "تفاصيل")
                }
                if (!systemAvailable) {
                    TextButton(onClick = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_VOICE_INPUT_SETTINGS)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }) { Text("إعدادات التعرّف على الكلام") }
                }
            }
            if (expanded) {
                Text(
                    "التعرّف على الكلام على الجهاز: " + if (report.available) "متاح" else "غير متاح",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "خدمة التعرّف في النظام: " + if (systemAvailable) "موجودة" else "مش موجودة",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "«التعرّف على الكلام على الجهاز: غير متاح» معناها إن الجهاز ماعندهوش محرك تعرّف " +
                        "بيشتغل بدون إنترنت للغات دي. مش معناها إن الميكروفون مش شغّال: الكلام بيروح " +
                        "لخدمة النظام اللي بتحتاج إنترنت.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!report.checked) {
                    Text("جارٍ سؤال محرك الجهاز…", style = MaterialTheme.typography.labelSmall)
                }
                report.error?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                report.perLanguage.forEach { (tag, status) ->
                    Text("• $tag: $status", style = MaterialTheme.typography.labelSmall)
                }
                if (report.installed.isNotEmpty()) {
                    Text(
                        "مثبتة على الجهاز: ${report.installed.joinToString("، ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                if (report.pending.isNotEmpty()) {
                    Text(
                        "قيد التنزيل: ${report.pending.joinToString("، ")}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguagePicker(
    title: String,
    selected: TranslationLanguage,
    onSelect: (String) -> Unit
) {
    Text("$title: ${selected.displayNameArabic}", style = MaterialTheme.typography.titleSmall)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TranslationLanguages.all.forEach { language ->
            FilterChip(
                selected = language.code == selected.code,
                onClick = { onSelect(language.code) },
                label = { Text(language.nativeLabel) }
            )
        }
    }
}

@Composable
private fun ModelStatusRow(language: TranslationLanguage, state: LanguageModelState) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("نموذج ${language.displayNameArabic}: ", style = MaterialTheme.typography.bodySmall)
        when (state) {
            LanguageModelState.READY -> Text(
                "جاهز ويعمل بدون إنترنت",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
            LanguageModelState.PREPARING -> {
                Text("جارٍ التحميل (مرة واحدة، يحتاج إنترنت)…", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.width(8.dp))
                CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            }
            LanguageModelState.FAILED -> Text(
                "غير محمّل",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            LanguageModelState.IDLE -> Text("لم يُحمّل بعد", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun TurnCard(turn: ConversationTurn, onReplay: () -> Unit, onRetranslate: () -> Unit) {
    val mine = turn.side == ConversationSide.MINE
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (mine) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start
        ) {
            val sourceName = TranslationLanguages.resolve(turn.sourceLanguageCode).displayNameArabic
            Text(
                if (mine) "أنت ($sourceName)" else "الطرف الآخر ($sourceName)",
                style = MaterialTheme.typography.labelSmall
            )
            ForeignLine(turn.sourceText, MaterialTheme.typography.titleMedium)
            Text("⬇", style = MaterialTheme.typography.labelSmall)
            ForeignLine(turn.translatedText, MaterialTheme.typography.titleMedium)
            if (com.linguaforge.core.translate.TranslationQuality.unchanged(turn.sourceText, turn.translatedText)) {
                Text(
                    "مفيش ترجمة واضحة للجملة دي — النص رجع زي ما هو. جرّب صياغة تانية، أو اكتب المعنى بالعربي.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onReplay) { Text("🔊 إعادة النطق") }
                TextButton(onClick = onRetranslate) { Text("أعد الترجمة") }
            }
        }
    }
}

@Composable
private fun TalkButton(
    modifier: Modifier,
    label: String,
    language: TranslationLanguage,
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(modifier = modifier, enabled = enabled, onClick = onClick) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, textAlign = TextAlign.Center)
            Text(
                language.nativeLabel,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center
            )
            if (busy) {
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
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
