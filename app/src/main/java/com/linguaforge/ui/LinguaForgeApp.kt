package com.linguaforge.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.linguaforge.AppContainer
import com.linguaforge.R
import com.linguaforge.ui.theme.LinguaForgeTheme
import com.linguaforge.ui.frequency.FrequencyPhrasebookScreen
import com.linguaforge.ui.translate.ConversationTranslatorScreen
import com.linguaforge.ui.alphabet.AlphabetScreen
import com.linguaforge.ui.packs.ExtensionsScreen
import com.linguaforge.core.content.EarDrills
import com.linguaforge.core.packs.PackContent
import com.linguaforge.core.content.ExerciseType
import com.linguaforge.core.content.ExampleSentence
import com.linguaforge.core.content.PartOfSpeech
import com.linguaforge.core.content.WordEntry
import com.linguaforge.core.content.LanguageCatalog
import com.linguaforge.core.content.LanguageContent
import com.linguaforge.core.learning.LearningViewModel
import com.linguaforge.core.learning.LessonEngine
import com.linguaforge.core.learning.LessonSession
import com.linguaforge.core.learning.LessonAnswerResult
import com.linguaforge.core.learning.PronunciationCoach
import com.linguaforge.core.speech.TtsStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import java.time.LocalDate

private object Routes {
    const val HOME = "home"
    const val LANGUAGE = "language"
    const val UNITS = "units"
    const val LESSON = "lesson/{lessonId}"
    const val RESULT = "lesson-result"
    const val WORD = "word/{wordId}"
    const val REVIEW = "review"
    const val BANK = "bank"
    const val CONVERSATIONS = "conversations"
    const val CHALLENGE = "challenge"
    const val STATS = "stats"
    const val ALPHABET = "alphabet"
    const val STAGE_SPEAK = "stage-speak"
    const val STAGE_EARS = "stage-ears"
    const val PACKS = "packs"
    const val PACK_LESSON = "packlesson/{packId}/{lessonId}"
    const val TRANSLATOR = "translator"
    const val PHRASEBOOK = "phrasebook"
    const val SETTINGS = "settings"
    fun lesson(id: String) = "lesson/$id"
    fun word(id: String) = "word/$id"
    fun packLesson(packId: String, lessonId: String) = "packlesson/$packId/$lessonId"
}

@Composable
fun LinguaForgeApp(container: AppContainer) {
    val nav = rememberNavController()
    val appContext = LocalContext.current
    val learningViewModel: LearningViewModel = viewModel(factory = container.learningViewModelFactory)
    val settings by container.settingsRepository.settings.collectAsState(
        initial = com.linguaforge.data.settings.UserSettings()
    )
    val ttsStatus by container.textToSpeechController.status.collectAsState()
    val activeLanguage = LanguageCatalog.resolve(settings.selectedLanguage)
    val statsFlow = remember(activeLanguage.languageCode) {
        learningViewModel.languageStats(activeLanguage.languageCode)
    }
    val languageStats by statsFlow.collectAsState(initial = null)
    val dueFlow = remember(activeLanguage.languageCode) {
        learningViewModel.dueWords(activeLanguage.languageCode)
    }
    val dueProgress by dueFlow.collectAsState(initial = emptyList())
    val weeklyFlow = remember(activeLanguage.languageCode) {
        learningViewModel.weeklyActivity(activeLanguage.languageCode)
    }
    val weeklyActivity by weeklyFlow.collectAsState(initial = emptyList())
    val monthlyFlow = remember(activeLanguage.languageCode) {
        learningViewModel.monthlyActivity(activeLanguage.languageCode)
    }
    val monthlyActivity by monthlyFlow.collectAsState(initial = emptyList())
    val storedWords by remember(activeLanguage.languageCode) {
        container.contentRepository.observeWords(activeLanguage.languageCode)
    }.collectAsState(initial = activeLanguage.words)
    // Right after a switch the persisted flow can still replay the previous track's
    // rows for one frame, so keep only the selected language and fall back to the
    // bundled seed content while the database write lands.
    val vocabulary = storedWords.filter { it.languageCode == activeLanguage.languageCode }
        .ifEmpty { activeLanguage.words }
    val translationModels by container.offlineModelManager.models.collectAsState()
    val packState by container.packManager.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    LaunchedEffect(activeLanguage.languageCode) {
        container.contentRepository.syncLanguageContent(activeLanguage.languageCode)
    }
    LaunchedEffect(activeLanguage.languageCode, settings.speechRate) {
        container.textToSpeechController.setLanguage(activeLanguage.languageCode)
        container.textToSpeechController.setSpeechRate(settings.speechRate)
        container.speechRecognitionController.setLanguage(activeLanguage.languageCode)
    }
    LaunchedEffect(ttsStatus, activeLanguage.languageCode) {
        if (ttsStatus == TtsStatus.LanguageUnavailable || ttsStatus == TtsStatus.EngineUnavailable) {
            val action = snackbar.showSnackbar(
                message = "صوت ${activeLanguage.displayNameArabic} غير متاح. ثبّت بيانات محرك النطق من إعدادات الجهاز.",
                actionLabel = "الإعدادات"
            )
            if (action == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                nav.navigate(Routes.SETTINGS)
            }
        }
    }

    LaunchedEffect(settings.volumeBoost) {
        container.textToSpeechController.setBoost(settings.volumeBoost)
    }

    // The online assessment exists only when a key is set. With no key, every screen keeps
    // the on-device approximate comparison and says so; nothing waits on the network.
    val assessPhrase: (suspend (java.io.File, String) -> com.linguaforge.core.speech.AssessmentResult?)? =
        if (settings.azureKey.isNotBlank() && settings.azureRegion.isNotBlank()) {
            { file, reference ->
                withContext(Dispatchers.IO) {
                    container.pronunciationAssessment.assess(
                        wav = file,
                        languageTag = activeLanguage.speechLocaleTag,
                        referenceText = reference,
                        key = settings.azureKey,
                        region = settings.azureRegion
                    )
                }
            }
        } else {
            null
        }

    LinguaForgeTheme(darkTheme = settings.darkTheme) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar {
                    val tabs = listOf(
                        Triple(Routes.HOME, "الرئيسية", R.drawable.ic_home),
                        Triple(Routes.BANK, "الكلمات", R.drawable.ic_words),
                        Triple(Routes.CONVERSATIONS, "المحادثات", R.drawable.ic_speaker),
                        Triple(Routes.STATS, "الإحصائيات", R.drawable.ic_stats),
                        Triple(Routes.SETTINGS, "الإعدادات", R.drawable.ic_settings)
                    )
                    tabs.forEach { (destination, label, icon) ->
                        NavigationBarItem(
                            selected = route == destination,
                            onClick = { nav.navigate(destination) { launchSingleTop = true } },
                            icon = { Icon(painterResource(icon), contentDescription = label, modifier = Modifier.size(22.dp)) },
                            label = { Text(label) }
                        )
                    }
                }
            }
    ) { padding ->
            NavHost(
                navController = nav,
                startDestination = Routes.HOME,
                modifier = Modifier.padding(padding)
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        onStart = { nav.navigate(Routes.UNITS) },
                        onSpeakStage = { nav.navigate(Routes.STAGE_SPEAK) },
                        onEarStage = { nav.navigate(Routes.STAGE_EARS) },
                        onLanguage = { nav.navigate(Routes.LANGUAGE) },
                        onReview = { nav.navigate(Routes.REVIEW) },
                        onChallenge = { nav.navigate(Routes.CHALLENGE) },
                        onTranslate = { nav.navigate(Routes.TRANSLATOR) },
                        onPhrasebook = { nav.navigate(Routes.PHRASEBOOK) },
                        onAlphabet = { nav.navigate(Routes.ALPHABET) },
                        onPacks = { nav.navigate(Routes.PACKS) },
                        language = activeLanguage,
                        streak = languageStats?.let { learningViewModel.displayedStreak(it) } ?: 0,
                        xp = languageStats?.xp ?: 0,
                        dailyCount = languageStats?.dailyActivityCount ?: 0,
                        dailyGoal = settings.dailyGoal
                    )
                }
                composable(Routes.LANGUAGE) {
                    LanguageScreen(
                        selected = activeLanguage.languageCode,
                        onSelect = { code ->
                            scope.launch { container.settingsRepository.setLanguage(code) }
                            nav.popBackStack()
                        }
                    )
                }
                composable(Routes.UNITS) {
                    UnitsScreen(
                        language = activeLanguage,
                        onLesson = { nav.navigate(Routes.lesson(it)) },
                        speak = { container.textToSpeechController.speak(it) },
                        ttsReady = ttsStatus == TtsStatus.Ready,
                        packs = container.packManager.enabledContents(),
                        onPackLesson = { packId, lessonId -> nav.navigate(Routes.packLesson(packId, lessonId)) }
                    )
                }
                composable(Routes.PACKS) {
                    ExtensionsScreen(
                        state = packState,
                        onAddRepository = { container.packManager.addRepository(it) },
                        onRemoveRepository = { container.packManager.removeRepository(it) },
                        onInstall = { container.packManager.install(it) },
                        onToggle = { id, enabled -> container.packManager.setEnabled(id, enabled) },
                        onRemove = { container.packManager.remove(it) },
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(
                    Routes.PACK_LESSON,
                    arguments = listOf(
                        navArgument("packId") { type = NavType.StringType },
                        navArgument("lessonId") { type = NavType.StringType }
                    )
                ) { entry ->
                    val packId = entry.arguments?.getString("packId").orEmpty()
                    val lessonId = entry.arguments?.getString("lessonId").orEmpty()
                    val packContent = container.packManager.enabledContents().firstOrNull { it.pack.id == packId }
                    if (packContent == null) {
                        Page("الحزمة غير متاحة") {
                            Text("هذه الحزمة معطّلة أو محذوفة. فعّلها من الإضافات.")
                            TextButton(onClick = { nav.popBackStack() }) { Text("رجوع") }
                        }
                    } else {
                        LessonScreen(
                            lessonId = lessonId,
                            language = packContent,
                            onWord = { },
                            onFinished = { _, _ -> nav.popBackStack() },
                            recordAnswer = { _, _ -> },
                            speechController = container.speechRecognitionController,
                            ttsReady = ttsStatus == TtsStatus.Ready,
                            speak = { text, rate -> container.textToSpeechController.speak(text, rate) },
                            speakArabic = { text -> container.textToSpeechController.speakIn("ar", text) },
                            recorder = container.voiceRecorder,
                            assess = assessPhrase
                        )
                    }
                }
                composable(Routes.ALPHABET) {
                    AlphabetScreen(
                        language = activeLanguage,
                        ttsReady = ttsStatus == TtsStatus.Ready,
                        speak = { container.textToSpeechController.speak(it) },
                        onBack = { nav.popBackStack() }
                    )
                }
                composable(Routes.STAGE_SPEAK) {
                    ListenSpeakScreen(
                        languageCode = activeLanguage.languageCode,
                        displayNameArabic = activeLanguage.displayNameArabic,
                        speechLocaleTag = activeLanguage.speechLocaleTag,
                        speak = { text, rate -> container.textToSpeechController.speak(text, rate) },
                        speakArabic = { text -> container.textToSpeechController.speakIn("ar", text) },
                        ttsReady = ttsStatus == TtsStatus.Ready,
                        controller = container.speechRecognitionController,
                        recorder = container.voiceRecorder,
                        assess = assessPhrase
                    )
                }
                composable(Routes.STAGE_EARS) {
                    EarDrillScreen(
                        drills = EarDrills.forLanguage(activeLanguage.languageCode),
                        displayNameArabic = activeLanguage.displayNameArabic,
                        speak = { text, rate -> container.textToSpeechController.speak(text, rate) },
                        ttsReady = ttsStatus == TtsStatus.Ready
                    )
                }
                composable(
                    Routes.LESSON,
                    arguments = listOf(navArgument("lessonId") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("lessonId").orEmpty()
                    LessonScreen(
                        lessonId = id,
                        language = activeLanguage,
                        onWord = { nav.navigate(Routes.word(it)) },
                        onFinished = { score, completed ->
                            if (completed) {
                                learningViewModel.completeLesson(id, activeLanguage.languageCode, score)
                            }
                            nav.navigate(Routes.RESULT) { popUpTo(Routes.UNITS) }
                        },
                        recordAnswer = { wordId, quality ->
                            learningViewModel.recordAnswer(wordId, activeLanguage.languageCode, quality)
                        },
                        speechController = container.speechRecognitionController,
                        ttsReady = ttsStatus == TtsStatus.Ready,
                        speak = { text, rate -> container.textToSpeechController.speak(text, rate) },
                        speakArabic = { text -> container.textToSpeechController.speakIn("ar", text) },
                        recorder = container.voiceRecorder,
                        assess = assessPhrase
                    )
                }
                composable(Routes.RESULT) {
                    ResultScreen(onContinue = { nav.navigate(Routes.UNITS) { popUpTo(Routes.HOME) } })
                }
                composable(
                    Routes.WORD,
                    arguments = listOf(navArgument("wordId") { type = NavType.StringType })
                ) { entry ->
                    WordScreen(
                        wordId = entry.arguments?.getString("wordId").orEmpty(),
                        words = vocabulary,
                        language = activeLanguage,
                        onBack = { nav.popBackStack() },
                        speechController = container.speechRecognitionController,
                        ttsReady = ttsStatus == TtsStatus.Ready,
                        speak = { text, rate -> container.textToSpeechController.speak(text, rate) },
                        speakArabic = { text -> container.textToSpeechController.speakIn("ar", text) },
                        recorder = container.voiceRecorder,
                        assess = assessPhrase
                    )
                }
                composable(Routes.REVIEW) {
                    val reviewSession by learningViewModel.reviewSession.collectAsState()
                    val reviewCounts by learningViewModel.reviewCounts.collectAsState()
                    LaunchedEffect(activeLanguage.languageCode) {
                        learningViewModel.refreshReviewCounts(activeLanguage.languageCode)
                    }
                    ReviewSessionScreen(
                        session = reviewSession,
                        dueCount = reviewCounts.due,
                        newCount = reviewCounts.fresh,
                        onStart = { learningViewModel.startReviewSession(activeLanguage.languageCode) },
                        onReveal = { learningViewModel.revealCard() },
                        onTypedChange = { learningViewModel.updateTypedAnswer(it) },
                        onCheckTyped = { learningViewModel.checkTypedAnswer() },
                        onGrade = { learningViewModel.gradeCurrentCard(it) },
                        onExit = {
                            learningViewModel.endReviewSession()
                            nav.popBackStack()
                        },
                        onOpenWord = { nav.navigate(Routes.word(it)) },
                        ttsReady = ttsStatus == TtsStatus.Ready,
                        speak = { text, rate -> container.textToSpeechController.speak(text, rate) }
                    )
                }
                composable(Routes.BANK) {
                    BankScreen(
                        language = activeLanguage,
                        words = vocabulary,
                        onWord = { nav.navigate(Routes.word(it)) },
                        onAddWord = { word -> scope.launch { container.contentRepository.addCustomWord(word) } }
                    )
                }
                composable(Routes.CONVERSATIONS) { ConversationsScreen(language = activeLanguage, ttsReady = ttsStatus == TtsStatus.Ready, speak = { container.textToSpeechController.speak(it) }) }
                composable(Routes.CHALLENGE) {
                    ChallengeScreen(
                        language = activeLanguage,
                        ttsReady = ttsStatus == TtsStatus.Ready,
                        speak = { container.textToSpeechController.speak(it) },
                        loadExisting = { learningViewModel.getTodayChallenge() },
                        onComplete = { score ->
                            learningViewModel.completeDailyChallenge(score, activeLanguage.languageCode) { firstCompletion ->
                                scope.launch {
                                    snackbar.showSnackbar(if (firstCompletion) "تم تسجيل التحدي ومضاعفة نقاطك!" else "أنهيت تحدي اليوم بالفعل؛ لا تُكرر المكافأة.")
                                }
                            }
                        }
                    )
                }
                composable(Routes.STATS) {
                    StatsScreen(
                        xp = languageStats?.xp ?: 0,
                        dailyXp = languageStats?.dailyXp ?: 0,
                        streak = languageStats?.let { learningViewModel.displayedStreak(it) } ?: 0,
                        dailyCount = languageStats?.dailyActivityCount ?: 0,
                        dailyGoal = settings.dailyGoal,
                        dueCount = dueProgress.size,
                        weeklyActivity = weeklyActivity,
                        monthlyActivity = monthlyActivity
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        darkTheme = settings.darkTheme,
                        speechRate = settings.speechRate,
                        dailyGoal = settings.dailyGoal,
                        reminderEnabled = settings.reminderEnabled,
                        reminderTime = settings.reminderTime,
                        onReminder = { enabled, time -> scope.launch { container.settingsRepository.setReminder(enabled, time) } },
                        onReset = { learningViewModel.resetLanguageProgress(activeLanguage.languageCode) },
                        onOpenTtsSettings = { container.textToSpeechController.openTtsSettings(appContext) },
                        onDarkTheme = { scope.launch { container.settingsRepository.setDarkTheme(it) } },
                        onSpeechRate = {
                            scope.launch { container.settingsRepository.setSpeechRate(it) }
                        },
                        onDailyGoal = { scope.launch { container.settingsRepository.setDailyGoal(it) } },
                        volumeBoost = settings.volumeBoost,
                        onVolumeBoost = { scope.launch { container.settingsRepository.setVolumeBoost(it) } },
                        translationModels = translationModels,
                        onDownloadModel = { container.offlineModelManager.download(it) },
                        onDeleteModel = { container.offlineModelManager.delete(it) },
                        azureKey = settings.azureKey,
                        azureRegion = settings.azureRegion,
                        onSaveAzure = { key, region -> scope.launch { container.settingsRepository.setAzure(key, region) } }
                    )
                }
                composable(Routes.TRANSLATOR) {
                    ConversationTranslatorScreen(factory = container.conversationTranslatorFactory)
                }
                composable(Routes.PHRASEBOOK) {
                    FrequencyPhrasebookScreen(
                        speak = { languageCode, text ->
                            container.conversationSpeaker.speak(
                                com.linguaforge.core.translate.TranslationLanguages.resolve(languageCode).ttsLocale,
                                text
                            )
                        }
                    )
                }
            }
        }
        }
    }
}

@Composable
internal fun Page(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Top
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
        Spacer(Modifier.height(16.dp))
        content()
    }
}

@Composable
private fun HomeScreen(onStart: () -> Unit, onSpeakStage: () -> Unit, onEarStage: () -> Unit, onLanguage: () -> Unit, onReview: () -> Unit, onChallenge: () -> Unit, onTranslate: () -> Unit, onPhrasebook: () -> Unit, onAlphabet: () -> Unit, onPacks: () -> Unit, language: LanguageContent, streak: Int, xp: Int, dailyCount: Int, dailyGoal: Int) {
    Page("LinguaForge") {
        Text("تعلّم لغة جديدة، خطوة كل يوم", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.End) {
                Text("مسارك الحالي", style = MaterialTheme.typography.titleMedium)
                Text("${language.flagEmoji} ${language.displayNameArabic} • المستوى ${language.level}", style = MaterialTheme.typography.headlineSmall)
                Text("${language.words.size} كلمة وعبارة، و${language.alphabet.size} بطاقة للحروف والأصوات.")
                Text("🔥 $streak يوم متتالٍ  •  ⭐ $xp XP")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("هدف اليوم")
                        Text("$dailyCount من $dailyGoal عناصر")
                    }
                    CircularProgressIndicator(
                        progress = { (dailyCount.toFloat() / dailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.size(58.dp),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Button(onClick = onStart) { Text("ابدأ التعلّم") }
            }
        }
        Spacer(Modifier.height(12.dp))
        ActionCard("١", "المرحلة ١ — اسمع وتكلّم", "تسمع العبارة، تشوف معناها بالعربي، وتقولها. من غير حروف خالص.", onSpeakStage)
        ActionCard("٢", "المرحلة ٢ — تمييز الأصوات", "الأزواج اللي العربي مابيفرقهاش: ㅓ/ㅗ وㅡ/ㅜ، وы/и، والحرف المفخّم والمرقّق.", onEarStage)
        ActionCard("٣", "المرحلة ٣ — الحروف والقراءة", "الحروف والأرقام بعد ما ودنك اتعودت على الصوت، والكتابة آخر حاجة.", onAlphabet)
        ActionCard("📖", "الوحدات والدروس", "الدروس بالترتيب — وكل عنصر فيه صوت", onStart)
        ActionCard("🔁", "جلسة المراجعة", "اسألك، وتقيّم نفسك، والجدول بيتحرك", onReview)
        ActionCard("🎯", "التحدي اليومي", "خمسة أسئلة من محتوى ${language.displayNameArabic}", onChallenge)
        ActionCard("🗣", "المترجم الحواري", "تحدث مع أي شخص بلغتين — كتابة وصوت", onTranslate)
        ActionCard("📚", "العبارات الأكثر استخداماً", "كوري وروسي — الكلمات اللي تُقال فعلاً", onPhrasebook)
        ActionCard("🧩", "الإضافات", "حزم دروس من مستودع تضيفه — مثل مستودعات البث", onPacks)
        ActionCard("🌐", "اختيار اللغة", "الروسية والكورية متاحتان الآن", onLanguage)
    }
}

@Composable
private fun ActionCard(icon: String, title: String, subtitle: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon)
            Column(Modifier.weight(1f).padding(start = 12.dp), horizontalAlignment = Alignment.End) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun LanguageScreen(selected: String, onSelect: (String) -> Unit) {
    Page("اختيار اللغة") {
        // The cards come from the catalog, so every track that has content is selectable.
        LanguageCatalog.all.forEach { language ->
            LanguageChoice(
                title = "${language.flagEmoji} ${language.displayNameArabic}",
                subtitle = "${language.words.size} كلمة وعبارة • المستوى ${language.level}",
                selected = language.languageCode == selected,
                enabled = true,
                onClick = { onSelect(language.languageCode) }
            )
        }
    }
}

@Composable
private fun LanguageChoice(title: String, subtitle: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(enabled = enabled, onClick = onClick)) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle)
            if (selected) Text("محددة حالياً", color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun UnitsScreen(language: LanguageContent, onLesson: (String) -> Unit, speak: (String) -> Boolean, ttsReady: Boolean, packs: List<PackContent> = emptyList(), onPackLesson: (String, String) -> Unit = { _, _ -> }) {
    Page("الوحدات ${language.displayNameArabic}") {
        packs.forEach { pack ->
            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.End) {
                    Text("حزمة: ${pack.pack.name}", style = MaterialTheme.typography.titleMedium)
                    if (pack.pack.description.isNotBlank()) {
                        Text(pack.pack.description, style = MaterialTheme.typography.bodySmall)
                    }
                    pack.lessons.forEach { lesson ->
                        TextButton(onClick = { onPackLesson(pack.pack.id, lesson.id) }) {
                            Text("الدرس ${lesson.order}: ${lesson.titleArabic}  ←")
                        }
                    }
                }
            }
        }
        language.units.forEach { unit ->
            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.End) {
                    Text("الوحدة ${unit.order}", style = MaterialTheme.typography.labelMedium)
                    Text(unit.titleArabic, style = MaterialTheme.typography.titleLarge)
                    Text(unit.descriptionArabic)
                    language.lessonsOf(unit.id).forEach { lesson ->
                        TextButton(onClick = { onLesson(lesson.id) }) {
                            Text("الدرس ${lesson.order}: ${lesson.titleArabic}  ←")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonScreen(
    lessonId: String,
    language: LanguageContent,
    onWord: (String) -> Unit,
    onFinished: (Int, Boolean) -> Unit,
    recordAnswer: (String, Int) -> Unit,
    speechController: com.linguaforge.core.speech.SpeechRecognitionController,
    ttsReady: Boolean,
    speak: (String, Float) -> Boolean,
    speakArabic: (String) -> Boolean = { false },
    recorder: com.linguaforge.core.speech.VoiceRecorder? = null,
    assess: (suspend (java.io.File, String) -> com.linguaforge.core.speech.AssessmentResult?)? = null
) {
    val lesson = language.lessonById(lessonId)
    if (lesson == null) {
        Page("الدرس غير موجود") { Text("تعذر العثور على هذا الدرس في المحتوى الحالي.") }
        return
    }

    val items = lesson.wordEntryIds.mapNotNull { id -> language.wordById(id) }
    var session by remember(lessonId) { mutableStateOf(LessonSession(items.map { it.id })) }
    var selectedAnswer by rememberSaveable(lessonId) { mutableStateOf("") }
    var writingAnswer by rememberSaveable(lessonId) { mutableStateOf("") }
    var orderedTokens by rememberSaveable(lessonId) { mutableStateOf(emptyList<String>()) }
    var pronunciationScore by rememberSaveable(lessonId) { mutableIntStateOf(-1) }
    var feedback by rememberSaveable(lessonId) { mutableStateOf("") }

    val index = session.currentIndex
    val attempts = session.currentAttempts
    val correctCount = session.completedQualities.count { it.value >= 3 }
    val endedByMistake = session.reviewQueue.isNotEmpty()
    val word = items.getOrNull(index)

    if (word == null || session.isEnded) {
        Page("انتهى الدرس") {
            Text(
                if (endedByMistake) {
                    "وصلت إلى ثلاث محاولات خاطئة. نُقلت الكلمة إلى المراجعة وانتهى الدرس."
                } else {
                    "أحسنت! أكملت عناصر هذا الدرس."
                }
            )
            Button(
                onClick = {
                    val score = if (items.isEmpty()) 0 else (correctCount * 100 / items.size).coerceIn(0, 100)
                    onFinished(score, session.reviewQueue.isEmpty() && session.currentIndex >= items.size)
                }
            ) { Text("متابعة") }
        }
        return
    }

    val exerciseType = ExerciseType.entries[index % ExerciseType.entries.size]
    val choices = remember(language.languageCode, word.id) {
        (listOf(word) + language.distractors(word, 3)).shuffled()
    }
    val sentenceTokens = remember(word.id) { word.examples.first().original.trim().split(Regex("\\s+")) }
    val scrambledTokens = remember(word.id) { sentenceTokens.reversed() }

    fun clearAnswerState() {
        selectedAnswer = ""
        writingAnswer = ""
        orderedTokens = emptyList()
        pronunciationScore = -1
        feedback = ""
    }

    fun advance(correct: Boolean) {
        val (nextSession, result) = LessonEngine.submitAnswer(session, correct)
        session = nextSession
        when (result) {
            is LessonAnswerResult.Completed -> {
                recordAnswer(word.id, result.quality)
                clearAnswerState()
            }
            is LessonAnswerResult.Retry -> {
                feedback = "ليست صحيحة بعد. حاول مرة أخرى؛ المتبقي: ${result.attemptsRemaining}."
            }
            LessonAnswerResult.MovedToReviewAndEnded -> {
                recordAnswer(word.id, 1)
                feedback = "تم استنفاد المحاولات الثلاث ونقل الكلمة للمراجعة."
            }
        }
    }

    val canCheck = when (exerciseType) {
        ExerciseType.LISTENING, ExerciseType.MULTIPLE_CHOICE, ExerciseType.MATCHING -> selectedAnswer.isNotBlank()
        ExerciseType.WORD_ORDER -> orderedTokens.size == sentenceTokens.size
        ExerciseType.WRITING -> writingAnswer.isNotBlank()
        ExerciseType.PRONUNCIATION -> pronunciationScore >= 0
    }

    Page(lesson.titleArabic) {
        Text("السؤال ${index + 1} من ${items.size}")
        Text("المحاولة ${attempts + 1} من 3")
        Spacer(Modifier.height(8.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.End) {
                Text(
                    when (exerciseType) {
                        ExerciseType.LISTENING -> "استمع واختر المعنى الصحيح"
                        ExerciseType.MULTIPLE_CHOICE -> "اختر الترجمة الصحيحة"
                        ExerciseType.WORD_ORDER -> "رتّب كلمات الجملة"
                        ExerciseType.MATCHING -> "طابق الكلمة مع معناها"
                        ExerciseType.WRITING -> "اكتب الكلمة باللغة ${language.displayNameArabic}"
                        ExerciseType.PRONUNCIATION -> "انطق الكلمة بوضوح"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                ForeignText(word.original, MaterialTheme.typography.headlineMedium)
                Text("النطق التقريبي: ${word.arabicPronunciation}")
                if (exerciseType != ExerciseType.PRONUNCIATION) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { speak(word.original, 1.0f) }, enabled = ttsReady) { Text("🔊 تشغيل النطق") }
                        OutlinedButton(
                            onClick = { speakArabic(word.arabicPronunciation) },
                            enabled = ttsReady
                        ) { Text("🔊 النطق بالعربي") }
                    }
                }

                when (exerciseType) {
                    ExerciseType.LISTENING, ExerciseType.MULTIPLE_CHOICE, ExerciseType.MATCHING -> {
                        choices.forEach { option ->
                            val label = if (exerciseType == ExerciseType.MATCHING) {
                                "${option.original} — ${option.primaryMeaning}"
                            } else option.primaryMeaning
                            TextButton(onClick = { selectedAnswer = option.id }) {
                                Text(if (selectedAnswer == option.id) "● $label" else label)
                            }
                        }
                    }
                    ExerciseType.WORD_ORDER -> {
                        Text("رتّب كلمات المثال التالي:")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            scrambledTokens.forEach { token ->
                                TextButton(
                                    enabled = sentenceTokens.count { it == token } > orderedTokens.count { it == token },
                                    onClick = { orderedTokens = orderedTokens + token }
                                ) { Text(token) }
                            }
                        }
                        Text("ترتيبك: ${orderedTokens.joinToString(" ")}")
                        TextButton(onClick = { orderedTokens = emptyList() }) { Text("مسح الترتيب") }
                    }
                    ExerciseType.WRITING -> {
                        BasicTextField(
                            value = writingAnswer,
                            onValueChange = { writingAnswer = it },
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            singleLine = true,
                            decorationBox = { inner ->
                                if (writingAnswer.isEmpty()) Text("اكتب هنا باللغة ${language.displayNameArabic}…")
                                inner()
                            }
                        )
                    }
                    ExerciseType.PRONUNCIATION -> {
                        PronunciationPractice(
                            word = word,
                            languageTag = language.speechLocaleTag,
                            controller = speechController,
                            ttsReady = ttsReady,
                            speak = speak,
                            onVerdict = { verdict -> pronunciationScore = verdict?.score ?: -1 },
                            recorder = recorder,
                            assess = assess
                        )
                    }
                }

                if (feedback.isNotBlank()) Text(feedback, color = MaterialTheme.colorScheme.secondary)
                Button(
                    onClick = {
                        val correct = when (exerciseType) {
                            ExerciseType.LISTENING, ExerciseType.MULTIPLE_CHOICE, ExerciseType.MATCHING ->
                                choices.firstOrNull { it.id == selectedAnswer }?.id == word.id
                            ExerciseType.WORD_ORDER -> orderedTokens == sentenceTokens
                            ExerciseType.WRITING -> writingAnswer.trim().equals(word.original, ignoreCase = true)
                            ExerciseType.PRONUNCIATION -> pronunciationScore >= PronunciationCoach.CLOSE_THRESHOLD
                        }
                        advance(correct)
                    },
                    enabled = canCheck
                ) { Text("تحقق من الإجابة") }
                TextButton(onClick = {
                    session = LessonEngine.markUnanswered(session)
                    recordAnswer(word.id, 1)
                    clearAnswerState()
                }) { Text("تخطي السؤال") }
                TextButton(onClick = { onWord(word.id) }) { Text("تفاصيل الكلمة") }
            }
        }
    }
}

@Composable
private fun ResultScreen(onContinue: () -> Unit) {
    Page("أحسنت!") {
        Text("انتهيت من جلسة التعلّم. الكلمات اللي أجبتها صح دخلت جدول المراجعة، وهترجعلك في جلسة المراجعة في الوقت اللي محتاجة ترجع فيه.")
        Button(onClick = onContinue) { Text("العودة إلى الوحدات") }
    }
}

@Composable
private fun WordScreen(
    wordId: String,
    words: List<WordEntry>,
    language: LanguageContent,
    onBack: () -> Unit,
    speechController: com.linguaforge.core.speech.SpeechRecognitionController,
    ttsReady: Boolean,
    speak: (String, Float) -> Boolean,
    speakArabic: (String) -> Boolean = { false },
    recorder: com.linguaforge.core.speech.VoiceRecorder? = null,
    assess: (suspend (java.io.File, String) -> com.linguaforge.core.speech.AssessmentResult?)? = null
) {
    val word = words.firstOrNull { it.id == wordId }
    Page(word?.primaryMeaning ?: "الكلمة غير موجودة") {
        if (word == null) {
            Text("لم يتم العثور على الكلمة.")
        } else {
            ForeignText(word.original, MaterialTheme.typography.headlineLarge)
            Text("النطق بالحروف اللاتينية: ${word.ipa}")
            Text("النطق بالعربية: ${word.arabicPronunciation}")
            Text("المعنى: ${word.primaryMeaning}")
            word.additionalMeanings.forEach { Text("• $it") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { speak(word.original, 1.0f) }, enabled = ttsReady) { Text("🔊 استمع للنطق") }
                OutlinedButton(
                    onClick = { speakArabic(word.arabicPronunciation) },
                    enabled = ttsReady
                ) { Text("🔊 النطق بالعربي") }
            }
            PronunciationPractice(
                word = word,
                languageTag = language.speechLocaleTag,
                controller = speechController,
                ttsReady = ttsReady,
                speak = speak,
                recorder = recorder,
                assess = assess
            )
            Text("ملاحظة ثقافية: ${word.culturalNote}")
            Text("خطأ شائع: ${word.commonArabicSpeakerMistake}")
            word.examples.forEachIndexed { index, example ->
                Spacer(Modifier.height(8.dp))
                Text("مثال ${index + 1}")
                ForeignText(example.original, MaterialTheme.typography.titleMedium)
                Text(example.arabicMeaning)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { speak(example.original, 1.0f) }, enabled = ttsReady) {
                        Text("🔊 الجملة")
                    }
                    OutlinedButton(onClick = { speakArabic(example.arabicPronunciation) }, enabled = ttsReady) {
                        Text("🔊 نطقها بالعربي")
                    }
                }
                Text("النطق: ${example.arabicPronunciation}")
            }
            if (word.needsReview) Text("⚠️ هذه المادة تحتاج مراجعة لغوية.", color = MaterialTheme.colorScheme.error)
        }
        TextButton(onClick = onBack) { Text("رجوع") }
    }
}

@Composable
private fun BankScreen(
    language: LanguageContent,
    words: List<WordEntry>,
    onWord: (String) -> Unit,
    onAddWord: (WordEntry) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var original by rememberSaveable { mutableStateOf("") }
    var meaning by rememberSaveable { mutableStateOf("") }
    var ipa by rememberSaveable { mutableStateOf("") }
    var arabicPronunciation by rememberSaveable { mutableStateOf("") }
    var exampleOne by rememberSaveable { mutableStateOf("") }
    var exampleOneMeaning by rememberSaveable { mutableStateOf("") }
    var exampleTwo by rememberSaveable { mutableStateOf("") }
    var exampleTwoMeaning by rememberSaveable { mutableStateOf("") }
    var savedMessage by rememberSaveable { mutableStateOf("") }

    Page("بنك الكلمات") {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("ابحث بالعربية أو بلغة المسار") },
            singleLine = true
        )
        Text("إضافة كلمة خاصة", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(original, { original = it }, modifier = Modifier.fillMaxWidth(), label = { Text("الكلمة بـ${language.displayNameArabic}") }, singleLine = true)
        OutlinedTextField(meaning, { meaning = it }, modifier = Modifier.fillMaxWidth(), label = { Text("المعنى بالعربية") }, singleLine = true)
        OutlinedTextField(ipa, { ipa = it }, modifier = Modifier.fillMaxWidth(), label = { Text("IPA أو رومنة (اختياري)") }, singleLine = true)
        OutlinedTextField(arabicPronunciation, { arabicPronunciation = it }, modifier = Modifier.fillMaxWidth(), label = { Text("النطق بالعربية") }, singleLine = true)
        OutlinedTextField(exampleOne, { exampleOne = it }, modifier = Modifier.fillMaxWidth(), label = { Text("مثال 1") })
        OutlinedTextField(exampleOneMeaning, { exampleOneMeaning = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ترجمة المثال 1") })
        OutlinedTextField(exampleTwo, { exampleTwo = it }, modifier = Modifier.fillMaxWidth(), label = { Text("مثال 2") })
        OutlinedTextField(exampleTwoMeaning, { exampleTwoMeaning = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ترجمة المثال 2") })
        Button(
            enabled = original.isNotBlank() && meaning.isNotBlank() &&
                exampleOne.isNotBlank() && exampleOneMeaning.isNotBlank() &&
                exampleTwo.isNotBlank() && exampleTwoMeaning.isNotBlank(),
            onClick = {
                onAddWord(
                    WordEntry(
                        id = "custom-${java.util.UUID.randomUUID()}",
                        languageCode = language.languageCode,
                        unitId = "custom",
                        lessonId = "custom",
                        original = original.trim(),
                        ipa = ipa.ifBlank { "غير محدد" },
                        arabicPronunciation = arabicPronunciation.ifBlank { "غير محدد" },
                        primaryMeaning = meaning.trim(),
                        additionalMeanings = emptyList(),
                        partOfSpeech = PartOfSpeech.OTHER,
                        examples = listOf(
                            ExampleSentence(exampleOne.trim(), exampleOneMeaning.trim(), ""),
                            ExampleSentence(exampleTwo.trim(), exampleTwoMeaning.trim(), "")
                        ),
                        culturalNote = "أضافها المتعلم؛ تحتاج إلى مراجعة سياقية.",
                        commonArabicSpeakerMistake = "لم يتم تحديد خطأ شائع بعد.",
                        needsReview = true
                    )
                )
                original = ""
                meaning = ""
                ipa = ""
                arabicPronunciation = ""
                exampleOne = ""
                exampleOneMeaning = ""
                exampleTwo = ""
                exampleTwoMeaning = ""
                savedMessage = "تمت إضافة الكلمة إلى بنكك المحلي، وعُلّمت للمراجعة."
            }
        ) { Text("حفظ الكلمة") }
        if (savedMessage.isNotBlank()) Text(savedMessage, color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(12.dp))
        Text("الكلمات المحفوظة: ${words.size}", style = MaterialTheme.typography.titleMedium)
        words.filter {
            it.original.contains(query, true) || it.primaryMeaning.contains(query, true)
        }.forEach { word ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onWord(word.id) }) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(word.primaryMeaning)
                    ForeignText(word.original, MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun ConversationsScreen(language: LanguageContent, ttsReady: Boolean, speak: (String) -> Boolean) {
    Page("المحادثات العملية") {
        language.conversations.forEach { scenario ->
            Text(scenario.titleArabic, style = MaterialTheme.typography.titleLarge)
            scenario.steps.forEachIndexed { index, step ->
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.End) {
                        Text("الخطوة ${index + 1}")
                        ForeignText(step.systemPhrase, MaterialTheme.typography.titleMedium)
                        Text(step.arabicTranslation)
                        Button(onClick = { speak(step.systemPhrase) }, enabled = ttsReady) { Text("🔊 استمع") }
                        step.replies.forEach { reply ->
                            TextButton(onClick = { speak(reply.original) }, enabled = ttsReady) {
                                Text("${reply.original} — ${reply.arabicTranslation}")
                            }
                            Text(reply.coachCommentArabic, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengeScreen(language: LanguageContent, ttsReady: Boolean, speak: (String) -> Boolean, loadExisting: suspend () -> com.linguaforge.data.local.DailyChallengeEntity?, onComplete: (Int) -> Unit) {
    val pool = language.words
    val daily = remember(pool) {
        val seed = Math.floorMod(LocalDate.now().toEpochDay(), pool.size.toLong()).toInt()
        (0 until 5).map { offset -> pool[(seed + offset * 7) % pool.size] }
    }
    var current by rememberSaveable { mutableIntStateOf(0) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var saved by rememberSaveable { mutableStateOf(false) }
    var alreadyCompleted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val existing = loadExisting()
        if (existing != null) {
            current = daily.size
            score = existing.scoreOutOfFive
            saved = true
            alreadyCompleted = true
        }
    }
    LaunchedEffect(current, score) {
        if (current >= daily.size && !saved) {
            onComplete(score)
            saved = true
        }
    }
    Page("التحدي اليومي") {
        if (current >= daily.size) {
            Text("نتيجتك: $score من 5")
            Text(if (alreadyCompleted) "لقد أكملت تحدي اليوم بالفعل. نتيجتك المحفوظة: $score من 5." else "اكتمل تحدي اليوم. تُحتسب 20 نقطة XP لكل إجابة صحيحة، مرة واحدة في اليوم.")
        } else {
            val item = daily[current]
            Text("السؤال ${current + 1} من 5")
            ForeignText(item.original, MaterialTheme.typography.headlineMedium)
            item.examples.firstOrNull()?.let { Text(it.arabicPronunciation) }
            val options = remember(language.languageCode, item.id) {
                (listOf(item) + language.distractors(item, 3)).shuffled()
            }
            options.forEach { option ->
                Button(onClick = {
                    if (option.id == item.id) score += 1
                    current += 1
                }, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(option.primaryMeaning)
                }
            }
            Button(onClick = { speak(item.original) }, enabled = ttsReady) { Text("🔊 استمع") }
        }
    }
}

@Composable
private fun StatsScreen(
    xp: Int,
    dailyXp: Int,
    streak: Int,
    dailyCount: Int,
    dailyGoal: Int,
    dueCount: Int,
    weeklyActivity: List<com.linguaforge.data.local.DailyActivityEntity>,
    monthlyActivity: List<com.linguaforge.data.local.DailyActivityEntity>
) {
    Page("الإحصائيات") {
        Text("إجمالي الخبرة: $xp XP", style = MaterialTheme.typography.titleLarge)
        Text("خبرة اليوم: $dailyXp XP")
        Text("السلسلة الحالية: $streak يوم")
        Text("إنجاز الهدف اليومي: $dailyCount / $dailyGoal")
        Text("كلمات مستحقة للمراجعة: $dueCount")
        Spacer(Modifier.height(12.dp))
        Text("آخر 7 أيام", style = MaterialTheme.typography.titleLarge)
        (6 downTo 0).forEach { offset ->
            val date = LocalDate.now().minusDays(offset.toLong())
            val activity = weeklyActivity.firstOrNull { it.dateEpochDay == date.toEpochDay() }
            Column(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalAlignment = Alignment.End) {
                Text("${date.dayOfMonth}/${date.monthValue} — ${activity?.completedItems ?: 0} عنصر • ${activity?.xpEarned ?: 0} XP")
                LinearProgressIndicator(
                    progress = { ((activity?.completedItems ?: 0).toFloat() / dailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("آخر 30 يوماً", style = MaterialTheme.typography.titleLarge)
        Text("العناصر المكتملة: ${monthlyActivity.sumOf { it.completedItems }}")
        Text("XP المكتسب: ${monthlyActivity.sumOf { it.xpEarned }}")
        Text("أيام النشاط: ${monthlyActivity.count { it.completedItems > 0 }}")
    }
}

@Composable
private fun SettingsScreen(
    darkTheme: Boolean,
    speechRate: Float,
    dailyGoal: Int,
    reminderEnabled: Boolean,
    reminderTime: String,
    onReminder: (Boolean, String) -> Unit,
    onReset: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onDarkTheme: (Boolean) -> Unit,
    onSpeechRate: (Float) -> Unit,
    onDailyGoal: (Int) -> Unit,
    volumeBoost: Float,
    onVolumeBoost: (Float) -> Unit,
    translationModels: List<com.linguaforge.core.translate.TranslationModelInfo>,
    onDownloadModel: (String) -> Unit,
    onDeleteModel: (String) -> Unit,
    azureKey: String,
    azureRegion: String,
    onSaveAzure: (String, String) -> Unit
) {
    var reminderTimeInput by rememberSaveable { mutableStateOf(reminderTime) }
    var notificationMessage by rememberSaveable { mutableStateOf("") }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    // The saved key is never shown back, so the field always starts empty: it takes a new key.
    var azureKeyInput by rememberSaveable { mutableStateOf("") }
    var azureRegionInput by rememberSaveable { mutableStateOf(azureRegion) }
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onReminder(true, reminderTimeInput)
        else notificationMessage = "لم يتم منح إذن الإشعارات؛ لن يظهر التذكير حتى تسمح به من إعدادات الجهاز."
    }
    Page("الإعدادات") {
        Text("المظهر")
        Button(onClick = { onDarkTheme(!darkTheme) }) { Text(if (darkTheme) "التبديل إلى الفاتح" else "التبديل إلى الداكن") }
        Text("سرعة النطق")
        TextButton(onClick = onOpenTtsSettings) { Text("فتح إعدادات محرك النطق في الجهاز") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.7f, 1.0f, 1.3f).forEach { rate ->
                Button(onClick = { onSpeechRate(rate) }) { Text("${rate}x") }
            }
        }
        Text("أقصى مستوى للصوت: ${(volumeBoost * 100).toInt()}%")
        Text(
            "فوق 100% يُرفع الصوت بمضخّم LoudnessEnhancer على جلسة التشغيل نفسها، مثل مشغل الفيديو في كلاود3.",
            style = MaterialTheme.typography.bodySmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1.0f, 1.5f, 2.0f, 2.5f, 3.0f).forEach { factor ->
                Button(onClick = { onVolumeBoost(factor) }) { Text("${(factor * 100).toInt()}%") }
            }
        }
        Text("الهدف اليومي: $dailyGoal")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15, 20).forEach { goal ->
                TextButton(onClick = { onDailyGoal(goal) }) { Text("$goal") }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("الترجمة بدون إنترنت", style = MaterialTheme.typography.titleMedium)
        Text(
            "نموذج كل لغة يُحمَّل مرة واحدة بحجم عشرات الميغابايت. بعد تثبيته تعمل الترجمة بالكامل بدون شبكة، ويمكنك حذفه لتوفير المساحة.",
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            "المثبّتة الآن: ${translationModels.count { it.status == com.linguaforge.core.translate.ModelStatus.INSTALLED }} من ${translationModels.size}",
            style = MaterialTheme.typography.bodySmall
        )
        translationModels.forEach { model ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(model.displayNameArabic, style = MaterialTheme.typography.bodyLarge)
                    when (model.status) {
                        com.linguaforge.core.translate.ModelStatus.INSTALLED ->
                            Text(
                                "مثبّت" + (model.sizeLabel?.let { " · $it" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        com.linguaforge.core.translate.ModelStatus.DOWNLOADING -> {
                            Text("جارٍ التنزيل… التقدم غير متاح من المحرك، قد يستغرق دقائق", style = MaterialTheme.typography.labelSmall)
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                        }
                        com.linguaforge.core.translate.ModelStatus.FAILED ->
                            Text("فشل التنزيل — تحقق من الاتصال", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        else ->
                            Text("غير مثبّت", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                when (model.status) {
                    com.linguaforge.core.translate.ModelStatus.INSTALLED ->
                        TextButton(onClick = { onDeleteModel(model.code) }) { Text("حذف") }
                    com.linguaforge.core.translate.ModelStatus.DOWNLOADING -> Unit
                    else ->
                        TextButton(onClick = { onDownloadModel(model.code) }) { Text("تنزيل") }
                }
            }
        }
        Text("التذكير اليومي")
        OutlinedTextField(
            value = reminderTimeInput,
            onValueChange = { reminderTimeInput = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("الوقت (24 ساعة، مثل 20:00)") },
            singleLine = true
        )
        Button(onClick = {
            val enable = !reminderEnabled
            if (!reminderTimeInput.matches(Regex("^([01]\\d|2[0-3]):[0-5]\\d$"))) {
                notificationMessage = "أدخل الوقت بصيغة 24 ساعة مثل 20:00."
            } else if (enable && Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onReminder(enable, reminderTimeInput)
                notificationMessage = ""
            }
        }) { Text(if (reminderEnabled) "إيقاف التذكير" else "تفعيل التذكير") }
        if (notificationMessage.isNotBlank()) Text(notificationMessage, color = MaterialTheme.colorScheme.error)
        Text("يمكن تغيير وقت التذكير ثم تفعيله مجدداً لحفظ الموعد الجديد.")
        Text("تقييم النطق أونلاين (اختياري)")
        Text(
            "من غير مفتاح، التطبيق بيقارن اللي المحرك سمعه بالكلمة وبيقول تقدير تقريبي. " +
                "لو حطيت مفتاح Azure Speech، التطبيق بيقيّم الصوت نفسه بدرجة لكل صوت ويقول الصوت اللي طلع غلط. " +
                "المفتاح بيتحفظ على الجهاز بس، والتطبيق مش بيوقف أي درس لو النت قطع."
        )
        OutlinedTextField(
            value = azureKeyInput,
            onValueChange = { azureKeyInput = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("مفتاح Azure Speech (الصق مفتاحاً جديداً)") },
            singleLine = true,
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
            )
        )
        OutlinedTextField(
            value = azureRegionInput,
            onValueChange = { azureRegionInput = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("المنطقة، مثل westeurope") },
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (azureKeyInput.isNotBlank()) {
                        onSaveAzure(azureKeyInput, azureRegionInput)
                        azureKeyInput = ""
                    }
                },
                enabled = azureKeyInput.isNotBlank()
            ) { Text("حفظ المفتاح") }
            OutlinedButton(onClick = {
                onSaveAzure("", "")
                azureKeyInput = ""
                azureRegionInput = ""
            }) { Text("مسح المفتاح") }
        }
        Text(
            if (azureKey.isBlank()) {
                "الحالة: مفيش مفتاح محفوظ — التقدير التقريبي على الجهاز."
            } else {
                "الحالة: مفتاح محفوظ على الجهاز (${azureRegion}) ومش بيظهر تاني بعد الحفظ. التقييم الأونلاين شغّال."
            }
        )
        TextButton(onClick = { showResetDialog = true }) { Text("إعادة تعيين تقدم هذه اللغة") }
    }
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("إعادة تعيين التقدم؟") },
            text = { Text("سيتم حذف XP والسلسلة وسجلات الدروس والمراجعة لهذه اللغة فقط. لن تُحذف الكلمات أو المحتويات. لا يمكن التراجع عن هذا الإجراء.") },
            confirmButton = {
                TextButton(onClick = {
                    onReset()
                    showResetDialog = false
                }) { Text("تأكيد إعادة التعيين") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
internal fun ForeignText(value: String, style: androidx.compose.ui.text.TextStyle) {
    androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(value, style = style, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
    }
}
