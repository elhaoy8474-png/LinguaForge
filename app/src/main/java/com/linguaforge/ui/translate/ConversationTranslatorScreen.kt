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

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text("المترجم الحواري", style = MaterialTheme.typography.headlineSmall)
        Text(
            "تختار لغتين، ثم يتحدث كل واحد بلغته والتطبيق يترجم له كتابةً ويقرأ الترجمة بصوت.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(8.dp))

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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = viewModel::swapLanguages) { Text("⇄ تبديل اللغتين") }
            TextButton(onClick = viewModel::retryModels) { Text("إعادة تحميل النموذج") }
            TextButton(onClick = viewModel::clearConversation) { Text("مسح المحادثة") }
        }

        ModelStatusRow(state.myLanguage, state.modelState(state.myLanguage.code))

        OfflineMicNote(visible = !state.micOfflineCapable)
        Spacer(Modifier.height(6.dp))
        MicDiagnosticCard(report = state.onDevice)
        ModelStatusRow(state.theirLanguage, state.modelState(state.theirLanguage.code))

        state.statusMessage?.let { message ->
            Text(
                message,
                color = if (state.statusIsError) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        if (state.sameLanguageSelected()) {
            Text(
                "اللغتان متطابقتان. اختر لغة مختلفة لأحد الطرفين.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        HorizontalDivider(Modifier.padding(vertical = 6.dp))

        if (state.turns.isEmpty()) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    "لا توجد جُمل بعد. اضغط زر الميكروفون وابدأ الكلام، أو اكتب الجملة بالأسفل.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.turns, key = { turn -> turn.id }) { turn ->
                    TurnCard(
                        turn = turn,
                        onReplay = { viewModel.replay(turn) }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = state.manualInput,
            onValueChange = viewModel::updateManualInput,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("اكتب جملة لو الكلام مش واضح") },
            maxLines = 3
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TalkButton(
                modifier = Modifier.weight(1f),
                label = if (state.listening == ConversationSide.MINE) "أستمع إليك…" else "🎙 أتحدث أنا",
                language = state.myLanguage,
                busy = state.listening == ConversationSide.MINE || state.translating == ConversationSide.MINE,
                enabled = !state.sameLanguageSelected(),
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
                enabled = !state.sameLanguageSelected(),
                onClick = {
                    if (state.listening == ConversationSide.THEIRS) viewModel.stopListening()
                    else talk(ConversationSide.THEIRS)
                }
            )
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
private fun MicDiagnosticCard(report: com.linguaforge.core.speech.SpeechRecognitionController.OnDeviceReport) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text("تشخيص الميكروفون على هذا الجهاز", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                if (report.available) "التعرف على الكلام على الجهاز: متاح"
                else "التعرف على الكلام على الجهاز: غير متاح — الميكروفون يحتاج اتصالاً بالإنترنت",
                style = MaterialTheme.typography.bodySmall,
                color = if (report.available) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
            )
            if (!report.checked) {
                Text("جارٍ سؤال محرك الجهاز…", style = MaterialTheme.typography.bodySmall)
            }
            report.error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            report.perLanguage.forEach { (tag, status) ->
                Text("• $tag: $status", style = MaterialTheme.typography.bodySmall)
            }
            if (report.installed.isNotEmpty()) {
                Text(
                    "مثبتة على الجهاز: ${report.installed.joinToString("، ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            if (report.pending.isNotEmpty()) {
                Text(
                    "قيد التنزيل: ${report.pending.joinToString("، ")}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                "هذه القراءة تأتي من نظام أندرويد نفسه، لا من التطبيق.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OfflineMicNote(visible: Boolean) {
    if (!visible) return
    Text(
        "الميكروفون على هذا الجهاز يستخدم خدمة التعرف في النظام ويحتاج إنترنت. " +
            "الترجمة نفسها تعمل بدون نت بعد تثبيت النموذج، ويمكنك الكتابة بدل الكلام.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun TurnCard(turn: ConversationTurn, onReplay: () -> Unit) {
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
            TextButton(onClick = onReplay) { Text("🔊 إعادة النطق") }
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
