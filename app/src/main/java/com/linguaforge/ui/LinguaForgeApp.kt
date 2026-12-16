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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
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
import com.linguaforge.ui.theme.LinguaForgeTheme
import com.linguaforge.core.content.ExerciseType
import com.linguaforge.core.content.ExampleSentence
import com.linguaforge.core.content.PartOfSpeech
import com.linguaforge.core.content.WordEntry
import com.linguaforge.core.content.ru.RussianA0Content
import com.linguaforge.core.learning.LearningViewModel
import com.linguaforge.core.learning.LessonEngine
import com.linguaforge.core.learning.LessonSession
import com.linguaforge.core.learning.LessonAnswerResult
import com.linguaforge.core.learning.PronunciationScorer
import com.linguaforge.core.speech.SpeechInputResult
import com.linguaforge.core.speech.TtsStatus
import kotlinx.coroutines.launch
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
    const val SETTINGS = "settings"
    fun lesson(id: String) = "lesson/$id"
    fun word(id: String) = "word/$id"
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
    val languageStats by learningViewModel.russianStats.collectAsState()
    val dueProgress by learningViewModel.dueRussianWords.collectAsState()
    val weeklyActivity by learningViewModel.weeklyActivity.collectAsState()
    val monthlyActivity by learningViewModel.monthlyActivity.collectAsState()
    val vocabulary by container.contentRepository.observeWords("ru").collectAsState(initial = RussianA0Content.words)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    LaunchedEffect(Unit) {
        container.contentRepository.syncRussianA0()
    }
    LaunchedEffect(settings.selectedLanguage, settings.speechRate) {
        container.textToSpeechController.setLanguage(settings.selectedLanguage)
        container.textToSpeechController.setSpeechRate(settings.speechRate)
    }
    LaunchedEffect(ttsStatus) {
        if (ttsStatus == TtsStatus.LanguageUnavailable || ttsStatus == TtsStatus.EngineUnavailable) {
            val action = snackbar.showSnackbar(
                message = "الصوت الروسي غير متاح. ثبّت بيانات محرك النطق من إعدادات الجهاز.",
                actionLabel = "الإعدادات"
            )
            if (action == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                nav.navigate(Routes.SETTINGS)
            }
        }
    }

    LinguaForgeTheme(darkTheme = settings.darkTheme) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar {
                    val tabs = listOf(
                        Triple(Routes.HOME, "الرئيسية", "⌂"),
                        Triple(Routes.BANK, "الكلمات", "▤"),
                        Triple(Routes.CONVERSATIONS, "المحادثات", "◉"),
                        Triple(Routes.STATS, "الإحصائيات", "▥"),
                        Triple(Routes.SETTINGS, "الإعدادات", "⚙")
                    )
                    tabs.forEach { (destination, label, icon) ->
                        NavigationBarItem(
                            selected = route == destination,
                            onClick = { nav.navigate(destination) { launchSingleTop = true } },
                            icon = { Text(icon) },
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
                        onLanguage = { nav.navigate(Routes.LANGUAGE) },
                        onReview = { nav.navigate(Routes.REVIEW) },
                        onChallenge = { nav.navigate(Routes.CHALLENGE) },
                        streak = languageStats?.let { learningViewModel.displayedStreak(it) } ?: 0,
                        xp = languageStats?.xp ?: 0,
                        dailyCount = languageStats?.dailyActivityCount ?: 0,
                        dailyGoal = settings.dailyGoal
                    )
                }
                composable(Routes.LANGUAGE) {
                    LanguageScreen(
                        selected = settings.selectedLanguage,
                        onSelect = { code ->
                            scope.launch { container.settingsRepository.setLanguage(code) }
                            nav.popBackStack()
                        }
                    )
                }
                composable(Routes.UNITS) {
                    UnitsScreen(
                        onLesson = { nav.navigate(Routes.lesson(it)) },
                        speak = { container.textToSpeechController.speak(it) },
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
                        onWord = { nav.navigate(Routes.word(it)) },
                        onFinished = { score, completed ->
                            if (completed) learningViewModel.completeLesson(id, score)
                            nav.navigate(Routes.RESULT) { popUpTo(Routes.UNITS) }
                        },
                        recordAnswer = { wordId, quality -> learningViewModel.recordAnswer(wordId, quality) },
                        recognize = { callback -> container.speechRecognitionController.start(callback) },
                        ttsReady = ttsStatus == TtsStatus.Ready,
                        speak = { container.textToSpeechController.speak(it) }
                    )
                }
                composable(Routes.RESULT) {
                    ResultScreen(onContinue = { nav.navigate(Routes.UNITS) { popUpTo(Routes.HOME) } })
                }
                composable(
                    Routes.WORD,
                    arguments = listOf(navArgument("wordId") { type = NavType.StringType })
                ) { entry ->
                    WordScreen(entry.arguments?.getString("wordId").orEmpty(), words = vocabulary, onBack = { nav.popBackStack() }, ttsReady = ttsStatus == TtsStatus.Ready, speak = { container.textToSpeechController.speak(it) })
                }
                composable(Routes.REVIEW) { ReviewScreen(dueWordIds = dueProgress.map { it.wordId }, words = vocabulary, onWord = { nav.navigate(Routes.word(it)) }) }
                composable(Routes.BANK) {
                    BankScreen(
                        words = vocabulary,
                        onWord = { nav.navigate(Routes.word(it)) },
                        onAddWord = { word -> scope.launch { container.contentRepository.addCustomWord(word) } }
                    )
                }
                composable(Routes.CONVERSATIONS) { ConversationsScreen(ttsReady = ttsStatus == TtsStatus.Ready, speak = { container.textToSpeechController.speak(it) }) }
                composable(Routes.CHALLENGE) {
                    ChallengeScreen(
                        ttsReady = ttsStatus == TtsStatus.Ready,
                        speak = { container.textToSpeechController.speak(it) },
                        loadExisting = { learningViewModel.getTodayChallenge() },
                        onComplete = { score ->
                            learningViewModel.completeDailyChallenge(score) { firstCompletion ->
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
                        onReset = { learningViewModel.resetLanguageProgress(settings.selectedLanguage) },
                        onOpenTtsSettings = { container.textToSpeechController.openTtsSettings(appContext) },
                        onDarkTheme = { scope.launch { container.settingsRepository.setDarkTheme(it) } },
                        onSpeechRate = {
                            scope.launch { container.settingsRepository.setSpeechRate(it) }
                        },
                        onDailyGoal = { scope.launch { container.settingsRepository.setDailyGoal(it) } }
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun Page(title: String, content: @Composable ColumnScope.() -> Unit) {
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
private fun HomeScreen(onStart: () -> Unit, onLanguage: () -> Unit, onReview: () -> Unit, onChallenge: () -> Unit, streak: Int, xp: Int, dailyCount: Int, dailyGoal: Int) {
    Page("LinguaForge") {
        Text("تعلّم لغة جديدة، خطوة كل يوم", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.End) {
                Text("مسارك الحالي", style = MaterialTheme.typography.titleMedium)
                Text("🇷🇺 الروسية • المستوى A0", style = MaterialTheme.typography.headlineSmall)
                Text("48 كلمة وعبارة، و12 بطاقة للحروف والأصوات.")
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
        ActionCard("📖", "الوحدات والدروس", "ابدأ من التحيات والتعارف", onStart)
        ActionCard("🔁", "مراجعة الكلمات", "الكلمات التي تحتاج إلى تثبيت", onReview)
        ActionCard("🎯", "التحدي اليومي", "خمسة أسئلة من محتوى الروسية", onChallenge)
        ActionCard("🌐", "اختيار اللغة", "الروسية أولاً، ثم الكورية والإيطالية", onLanguage)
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
        LanguageChoice("🇷🇺 الروسية", "المسار الأول — متاح الآن", selected == "ru") { onSelect("ru") }
        LanguageChoice("🇰🇷 الكورية", "تُفتح بعد اكتمال المسار الروسي", false) { }
        LanguageChoice("🇮🇹 الإيطالية", "تُفتح بعد اكتمال المسار الروسي", false) { }
    }
}

@Composable
private fun LanguageChoice(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(enabled = selected || title.contains("الروسية"), onClick = onClick)) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle)
            if (selected) Text("محددة حالياً", color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun UnitsScreen(onLesson: (String) -> Unit, speak: (String) -> Boolean, ttsReady: Boolean) {
    Page("الوحدات الروسية") {
        RussianA0Content.units.forEach { unit ->
            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.End) {
                    Text("الوحدة ${unit.order}", style = MaterialTheme.typography.labelMedium)
                    Text(unit.titleArabic, style = MaterialTheme.typography.titleLarge)
                    Text(unit.descriptionArabic)
                    RussianA0Content.lessons.filter { it.unitId == unit.id }.forEach { lesson ->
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
    onWord: (String) -> Unit,
    onFinished: (Int, Boolean) -> Unit,
    recordAnswer: (String, Int) -> Unit,
    recognize: ((SpeechInputResult) -> Unit) -> Boolean,
    ttsReady: Boolean,
    speak: (String) -> Boolean
) {
    val lesson = RussianA0Content.lessons.firstOrNull { it.id == lessonId }
    if (lesson == null) {
        Page("الدرس غير موجود") { Text("تعذر العثور على هذا الدرس في المحتوى الحالي.") }
        return
    }

    val items = lesson.wordEntryIds.mapNotNull { id -> RussianA0Content.words.firstOrNull { it.id == id } }
    var session by remember(lessonId) { mutableStateOf(LessonSession(items.map { it.id })) }
    var selectedAnswer by rememberSaveable(lessonId) { mutableStateOf("") }
    var writingAnswer by rememberSaveable(lessonId) { mutableStateOf("") }
    var orderedTokens by rememberSaveable(lessonId) { mutableStateOf(emptyList<String>()) }
    var recognizedText by rememberSaveable(lessonId) { mutableStateOf("") }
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

    val context = LocalContext.current
    val exerciseType = ExerciseType.entries[index % ExerciseType.entries.size]
    val choices = remember(word.id) {
        (listOf(word) + RussianA0Content.words.filter { it.id != word.id }.shuffled().take(3)).shuffled()
    }
    val sentenceTokens = remember(word.id) { word.examples.first().original.trim().split(Regex("\\s+")) }
    val scrambledTokens = remember(word.id) { sentenceTokens.reversed() }
    val microphonePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            recognize { result ->
                when (result) {
                    is SpeechInputResult.Recognized -> {
                        recognizedText = result.text
                        pronunciationScore = PronunciationScorer.score(word.original, result.text)
                        feedback = "تم تحليل النطق."
                    }
                    SpeechInputResult.PermissionRequired -> feedback = "يلزم إذن الميكروفون."
                    SpeechInputResult.RecognitionUnavailable -> feedback = "التعرف على الكلام غير متاح؛ يمكنك تخطي السؤال."
                    is SpeechInputResult.Failed -> feedback = "لم يتم التعرف على الكلام. حاول مرة أخرى."
                }
            }
        } else {
            feedback = "لم يتم منح إذن الميكروفون؛ يمكنك تخطي سؤال النطق."
        }
    }

    fun clearAnswerState() {
        selectedAnswer = ""
        writingAnswer = ""
        orderedTokens = emptyList()
        recognizedText = ""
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
                        ExerciseType.WRITING -> "اكتب الكلمة الروسية"
                        ExerciseType.PRONUNCIATION -> "انطق الكلمة بوضوح"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(8.dp))
                ForeignText(word.original, MaterialTheme.typography.headlineMedium)
                Text("النطق التقريبي: ${word.arabicPronunciation}")
                if (exerciseType != ExerciseType.PRONUNCIATION) {
                    Button(onClick = { speak(word.original) }, enabled = ttsReady) { Text("🔊 تشغيل النطق") }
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
                                if (writingAnswer.isEmpty()) Text("اكتب هنا باللغة الروسية…")
                                inner()
                            }
                        )
                    }
                    ExerciseType.PRONUNCIATION -> {
                        Button(onClick = {
                            if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                recognize { result ->
                                    when (result) {
                                        is SpeechInputResult.Recognized -> {
                                            recognizedText = result.text
                                            pronunciationScore = PronunciationScorer.score(word.original, result.text)
                                            feedback = "اكتمل تقييم النطق."
                                        }
                                        SpeechInputResult.PermissionRequired -> feedback = "يلزم إذن الميكروفون."
                                        SpeechInputResult.RecognitionUnavailable -> feedback = "التعرف على الكلام غير متاح؛ تخطَّ السؤال."
                                        is SpeechInputResult.Failed -> feedback = "لم يتم التعرف على الكلام؛ حاول مرة أخرى."
                                    }
                                }
                            } else {
                                microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }) { Text("🎙 ابدأ التسجيل") }
                        if (recognizedText.isNotBlank()) {
                            ForeignText(recognizedText, MaterialTheme.typography.titleMedium)
                            Text("درجة التشابه: $pronunciationScore%")
                        }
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
                            ExerciseType.PRONUNCIATION -> pronunciationScore >= 80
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
        Text("انتهيت من جلسة التعلّم. ستظهر مراجعات الكلمات عند ربط حفظ تقدم الدرس.")
        Button(onClick = onContinue) { Text("العودة إلى الوحدات") }
    }
}

@Composable
private fun WordScreen(wordId: String, words: List<WordEntry>, onBack: () -> Unit, ttsReady: Boolean, speak: (String) -> Boolean) {
    val word = words.firstOrNull { it.id == wordId }
    Page(word?.primaryMeaning ?: "الكلمة غير موجودة") {
        if (word == null) {
            Text("لم يتم العثور على الكلمة.")
        } else {
            ForeignText(word.original, MaterialTheme.typography.headlineLarge)
            Text("IPA: ${word.ipa}")
            Text("النطق بالعربية: ${word.arabicPronunciation}")
            Text("المعنى: ${word.primaryMeaning}")
            word.additionalMeanings.forEach { Text("• $it") }
            Button(onClick = { speak(word.original) }, enabled = ttsReady) { Text("🔊 استمع للنطق") }
            Text("ملاحظة ثقافية: ${word.culturalNote}")
            Text("خطأ شائع: ${word.commonArabicSpeakerMistake}")
            word.examples.forEachIndexed { index, example ->
                Spacer(Modifier.height(8.dp))
                Text("مثال ${index + 1}")
                ForeignText(example.original, MaterialTheme.typography.titleMedium)
                Text(example.arabicMeaning)
                Text("النطق: ${example.arabicPronunciation}")
            }
            if (word.needsReview) Text("⚠️ هذه المادة تحتاج مراجعة لغوية.", color = MaterialTheme.colorScheme.error)
        }
        TextButton(onClick = onBack) { Text("رجوع") }
    }
}

@Composable
private fun ReviewScreen(dueWordIds: List<String>, words: List<WordEntry>, onWord: (String) -> Unit) {
    Page("مراجعة الكلمات") {
        val dueItems = dueWordIds.mapNotNull { id -> words.firstOrNull { it.id == id } }
        Text("الكلمات المستحقة اليوم: ${dueItems.size}")
        dueItems.forEach { word ->
            TextButton(onClick = { onWord(word.id) }) {
                Text("${word.original} — ${word.primaryMeaning}")
            }
        }
        val reviewItems = words.filter { it.needsReview }
        Text("مواد معلّمة للمراجعة اللغوية: ${reviewItems.size}")
        reviewItems.forEach { word ->
            TextButton(onClick = { onWord(word.id) }) {
                Text("${word.original} — ${word.primaryMeaning} ⚠")
            }
        }
        if (dueItems.isEmpty()) Text("لا توجد كلمات مستحقة الآن. أكمل درساً لتكوين جدول مراجعة شخصي.")
    }
}

@Composable
private fun BankScreen(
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
            label = { Text("ابحث بالعربية أو الروسية") },
            singleLine = true
        )
        Text("إضافة كلمة خاصة", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(original, { original = it }, modifier = Modifier.fillMaxWidth(), label = { Text("الكلمة الروسية") }, singleLine = true)
        OutlinedTextField(meaning, { meaning = it }, modifier = Modifier.fillMaxWidth(), label = { Text("المعنى بالعربية") }, singleLine = true)
        OutlinedTextField(ipa, { ipa = it }, modifier = Modifier.fillMaxWidth(), label = { Text("IPA (اختياري)") }, singleLine = true)
        OutlinedTextField(arabicPronunciation, { arabicPronunciation = it }, modifier = Modifier.fillMaxWidth(), label = { Text("النطق بالعربية") }, singleLine = true)
        OutlinedTextField(exampleOne, { exampleOne = it }, modifier = Modifier.fillMaxWidth(), label = { Text("مثال روسي 1") })
        OutlinedTextField(exampleOneMeaning, { exampleOneMeaning = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ترجمة المثال 1") })
        OutlinedTextField(exampleTwo, { exampleTwo = it }, modifier = Modifier.fillMaxWidth(), label = { Text("مثال روسي 2") })
        OutlinedTextField(exampleTwoMeaning, { exampleTwoMeaning = it }, modifier = Modifier.fillMaxWidth(), label = { Text("ترجمة المثال 2") })
        Button(
            enabled = original.isNotBlank() && meaning.isNotBlank() &&
                exampleOne.isNotBlank() && exampleOneMeaning.isNotBlank() &&
                exampleTwo.isNotBlank() && exampleTwoMeaning.isNotBlank(),
            onClick = {
                onAddWord(
                    WordEntry(
                        id = "custom-${java.util.UUID.randomUUID()}",
                        languageCode = "ru",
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
private fun ConversationsScreen(ttsReady: Boolean, speak: (String) -> Boolean) {
    Page("المحادثات العملية") {
        RussianA0Content.conversations.forEach { scenario ->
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
private fun ChallengeScreen(ttsReady: Boolean, speak: (String) -> Boolean, loadExisting: suspend () -> com.linguaforge.data.local.DailyChallengeEntity?, onComplete: (Int) -> Unit) {
    val daily = remember {
        val seed = Math.floorMod(LocalDate.now().toEpochDay(), RussianA0Content.words.size.toLong()).toInt()
        (0 until 5).map { offset -> RussianA0Content.words[(seed + offset * 7) % RussianA0Content.words.size] }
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
            val options = remember(item.id) {
                (listOf(item) + RussianA0Content.words.filter { it.id != item.id }.shuffled().take(3)).shuffled()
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
    onDailyGoal: (Int) -> Unit
) {
    var reminderTimeInput by rememberSaveable { mutableStateOf(reminderTime) }
    var notificationMessage by rememberSaveable { mutableStateOf("") }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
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
        Text("الهدف اليومي: $dailyGoal")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15, 20).forEach { goal ->
                TextButton(onClick = { onDailyGoal(goal) }) { Text("$goal") }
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
private fun ForeignText(value: String, style: androidx.compose.ui.text.TextStyle) {
    androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(value, style = style, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
    }
}
