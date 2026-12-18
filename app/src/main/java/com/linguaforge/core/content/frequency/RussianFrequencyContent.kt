package com.linguaforge.core.content.frequency

/**
 * High-frequency Russian that the A0 lesson path does not cover yet: numbers,
 * time, hotel check-in, restaurant extras, city transport, emergencies and the
 * everyday phrases that fill real conversations.
 *
 * The existing A0 course already teaches the first greetings, the cafe, shopping
 * and basic directions, so this pack deliberately avoids duplicating them.
 * Romanization is a practical transliteration, not a scientific one, and the
 * Arabic hint marks the stressed syllable by where it sits in the word.
 */
object RussianFrequencyContent : FrequencyPack {
    override val languageCode: String = "ru"
    override val displayNameArabic: String = "الروسية"

    private fun p(
        id: String,
        categoryId: String,
        script: String,
        romanization: String,
        arabicPronunciation: String,
        arabicMeaning: String,
        exampleScript: String = "",
        exampleArabicMeaning: String = "",
        exampleArabicPronunciation: String = "",
        usageNoteArabic: String = ""
    ) = FrequencyPhrase(
        id = id,
        languageCode = "ru",
        categoryId = categoryId,
        script = script,
        romanization = romanization,
        arabicPronunciation = arabicPronunciation,
        arabicMeaning = arabicMeaning,
        exampleScript = exampleScript,
        exampleArabicMeaning = exampleArabicMeaning,
        exampleArabicPronunciation = exampleArabicPronunciation,
        usageNoteArabic = usageNoteArabic
    )

    override val categories: List<FrequencyCategory> = listOf(
        FrequencyCategory("ru-numbers", "ru", "الأرقام", 1),
        FrequencyCategory("ru-time", "ru", "الوقت والتواريخ", 2),
        FrequencyCategory("ru-hotel", "ru", "الفندق", 3),
        FrequencyCategory("ru-food", "ru", "المطعم والمقهى", 4),
        FrequencyCategory("ru-city", "ru", "المدينة والمواصلات", 5),
        FrequencyCategory("ru-help", "ru", "المساعدة والطوارئ", 6),
        FrequencyCategory("ru-everyday", "ru", "عبارات يومية ومن الدراما", 7)
    )

    override val phrases: List<FrequencyPhrase> = listOf(
        // الأرقام
        p("ru-num-1", "ru-numbers", "один", "odin", "أدين", "واحد (١)", usageNoteArabic = "مع الأسماء المذكرة: один билет تذكرة واحدة."),
        p("ru-num-2", "ru-numbers", "два", "dva", "دڤا", "اثنان (٢)", usageNoteArabic = "مع المؤنث تصبح две: две минуты دقيقتان."),
        p("ru-num-3", "ru-numbers", "три", "tri", "تري", "ثلاثة (٣)", usageNoteArabic = "الراء الروسية مشدّدة قليلاً، لا كالراء العربية."),
        p("ru-num-4", "ru-numbers", "четыре", "chetyre", "تشيتِيري", "أربعة (٤)"),
        p("ru-num-5", "ru-numbers", "пять", "pyat'", "پْيات", "خمسة (٥)", usageNoteArabic = "الـ ь في النهاية ترقّق الحرف ولا تُنطق صوتاً مستقلاً."),
        p("ru-num-6", "ru-numbers", "шесть", "shest'", "شيست", "ستة (٦)"),
        p("ru-num-7", "ru-numbers", "семь", "sem'", "سيم", "سبعة (٧)"),
        p("ru-num-8", "ru-numbers", "восемь", "vosem'", "ڤوسيم", "ثمانية (٨)"),
        p("ru-num-9", "ru-numbers", "девять", "devyat'", "دِيڤِيت", "تسعة (٩)"),
        p("ru-num-10", "ru-numbers", "десять", "desyat'", "دِيسِيت", "عشرة (١٠)"),
        p("ru-num-100", "ru-numbers", "сто", "sto", "ستو", "مئة (١٠٠)"),
        p("ru-num-1000", "ru-numbers", "тысяча", "tysyacha", "تِسِيتشا", "ألف (١٠٠٠)", usageNoteArabic = "في الأسعار يقال ألف روبل: тысяча рублей. صوت ы ليس ياءً ولا كسرة تماماً: هو بين الفتحة والياء مع سحب اللسان إلى الخلف، والاقتراب المكتوب هنا «ـِ» مقصود."),

        // الوقت والتواريخ
        p("ru-time-now", "ru-time", "сейчас", "seychas", "سِيتشاس", "الآن", "Я сейчас занят.", "أنا مشغول الآن.", "يا سِيتشاس زانيت", "في الكلام السريع تصير сейчас تقرِباً «ششاس»؛ اكتبها كاملة في المحادثة."),
        p("ru-time-today", "ru-time", "сегодня", "segodnya", "سِيفودنيا", "اليوم", "Сегодня холодно.", "الجو بارد اليوم.", "سِيفودنيا خولادنا", "الحرف г هنا يُنطق ڤ: سِيفودنيا، وهذه من أشهر صعوبات القراءة."),
        p("ru-time-tomorrow", "ru-time", "завтра", "zavtra", "زافترا", "غداً", "До завтра!", "إلى الغد!", "دا زافترا"),
        p("ru-time-yesterday", "ru-time", "вчера", "vchera", "فتشيرا", "أمس", "Вчера я был дома.", "أمس كنت في البيت.", "فتشيرا يا بيل دوما"),
        p("ru-time-morning", "ru-time", "утро", "utro", "أوترا", "الصباح", "Доброе утро!", "صباح الخير!", "دوبرايي أوترا"),
        p("ru-time-evening", "ru-time", "вечер", "vecher", "ڤيتشير", "المساء", "Добрый вечер!", "مساء الخير!", "دوبري ڤيتشير"),
        p("ru-time-whattime", "ru-time", "сколько времени?", "skol'ko vremeni?", "سكولكا ڤريميني؟", "كم الساعة؟", "Сколько сейчас времени?", "كم الساعة الآن؟", "سكولكا سِيتشاس ڤريميني؟"),
        p("ru-time-hour", "ru-time", "час", "chas", "تشاس", "ساعة", "Я жду уже час.", "أنتظر منذ ساعة.", "يا ژدو أوژي تشاس", "بعد ٢ و٣ و٤ يصبح часа، وبعد ٥ إلى ٢٠ часов."),
        p("ru-time-minute", "ru-time", "минута", "minuta", "مينوتا", "دقيقة", "Подождите минуту.", "انتظر دقيقة.", "پاداژديتي مينوتو"),
        p("ru-time-week", "ru-time", "неделя", "nedelya", "نيديلِيا", "أسبوع", "Я здесь на неделю.", "أنا هنا لأسبوع.", "يا زديس نا نيديلْيو"),
        p("ru-time-when", "ru-time", "когда", "kogda", "كاگدا", "متى", "Когда вы открываетесь?", "متى تفتحون؟", "كاگدا ڤِ أتكريڤايتيس؟"),
        p("ru-time-sunday", "ru-time", "воскресенье", "voskresen'ye", "ڤاسكريبسِينْيي", "الأحد", "В воскресенье я свободен.", "أنا متفرغ يوم الأحد.", "ڤ ڤاسكريبسِينْيي يا سڤابودين"),

        // الفندق
        p("ru-hotel-hotel", "ru-hotel", "гостиница", "gostinitsa", "گاستينيتسا", "فندق", "Где гостиница?", "أين الفندق؟", "گدي گاستينيتسا؟"),
        p("ru-hotel-booking", "ru-hotel", "бронирование", "bronirovaniye", "برانيروڤانيي", "حجز", "У меня бронирование.", "لدي حجز.", "أو مينيا برانيروڤانيي", "في الكلام اليومي يقولون просто «у меня бронь»."),
        p("ru-hotel-passport", "ru-hotel", "паспорт", "pasport", "پاسپورت", "جواز السفر", "Вот мой паспорт.", "هذا جواز سفري.", "ڤوت موي پاسپورت", "كل فندق روسي يطلب الجواز عند تسجيل الوصول ويأخذ صورة منه."),
        p("ru-hotel-key", "ru-hotel", "ключ", "klyuch", "كليوتش", "مفتاح", "Можно ключ от номера?", "هل يمكنني مفتاح الغرفة؟", "موژنا كليوتش أت نوميرا؟"),
        p("ru-hotel-room", "ru-hotel", "комната", "komnata", "كومناتا", "غرفة", "Комната на двоих.", "غرفة لشخصين.", "كومناتا نا دڤاييخ"),
        p("ru-hotel-wifi", "ru-hotel", "вай-фай", "vay-fay", "ڤاي-فاي", "واي فاي", "Какой пароль от вай-фая?", "ما كلمة مرور الواي فاي؟", "كاكوي پارول أت ڤاي-فايا؟"),
        p("ru-hotel-breakfast", "ru-hotel", "завтрак", "zavtrak", "زافتراك", "فطور", "Завтрак включён?", "هل الفطور مشمول؟", "زافتراك ڤكليوتشون؟"),
        p("ru-hotel-towel", "ru-hotel", "полотенце", "polotentse", "پالاتينتسي", "منشفة", "Мне нужно полотенце.", "أحتاج منشفة.", "مني نوجنا پالاتينتسي"),
        p("ru-hotel-lift", "ru-hotel", "лифт", "lift", "ليفت", "مصعد", "Где лифт?", "أين المصعد؟", "گدي ليفت؟"),
        p("ru-hotel-night", "ru-hotel", "ночь", "noch'", "نوتش", "ليلة", "Одна ночь, пожалуйста.", "ليلة واحدة من فضلك.", "أدنا نوتش، پاجالستا"),

        // المطعم والمقهى
        p("ru-food-juice", "ru-food", "сок", "sok", "سوك", "عصير", "Апельсиновый сок, пожалуйста.", "عصير برتقال من فضلك.", "أپيلسينوڤي سوك، پاجالستا"),
        p("ru-food-bread", "ru-food", "хлеб", "khleb", "خليب", "خبز", "Хлеб свежий?", "هل الخبز طازج؟", "خليب سڤيژي؟", "حرف х يُنطق خ؛ لا تنطقه كاف."),
        p("ru-food-soup", "ru-food", "суп", "sup", "سوب", "شوربة", "Суп очень вкусный.", "الشوربة لذيذة جداً.", "سوب أوتشين ڤكوسني"),
        p("ru-food-meat", "ru-food", "мясо", "myaso", "مياسا", "لحم", "Я не ем мясо.", "أنا لا آكل اللحم.", "يا ني يم مياسا"),
        p("ru-food-fish", "ru-food", "рыба", "ryba", "رِبا", "سمك", "Рыба с рисом.", "سمك مع أرز.", "رِبا س ريسام"),
        p("ru-food-salt", "ru-food", "соль", "sol'", "سول", "ملح", "Передайте соль, пожалуйста.", "مرّر الملح من فضلك.", "پيريدايتي سول، پاجالستا"),
        p("ru-food-sugar", "ru-food", "сахар", "sakhar", "ساكار", "سكر", "Без сахара, пожалуйста.", "بدون سكر من فضلك.", "بيز ساكارا، پاجالستا"),
        p("ru-food-fork", "ru-food", "вилка", "vilka", "ڤيلكا", "شوكة", "Мне нужна вилка.", "أحتاج شوكة.", "مني نوجنا ڤيلكا"),
        p("ru-food-spoon", "ru-food", "ложка", "lozhka", "لوشكا", "ملعقة", "Дайте ложку.", "أعطني ملعقة.", "دايتي لوشكو"),
        p("ru-food-stillwater", "ru-food", "вода без газа", "voda bez gaza", "ڤادا بيز گازا", "ماء بدون غاز", "Воду без газа, пожалуйста.", "ماء بدون غاز من فضلك.", "ڤودو بيز گازا، پاجالستا", "في روسيا الماء يُطلب غازياً أو بلا غاز؛ «فودا» وحدها قد تعني الغازية."),

        // المدينة والمواصلات
        p("ru-city-metro", "ru-city", "метро", "metro", "ميترو", "المترو", "Где метро?", "أين المترو؟", "گدي ميترو؟", "في موسكو محطات المترو مكتوبة بالروسية فقط؛ احفظ شكل الحرف الأول من اسم محطتك."),
        p("ru-city-station", "ru-city", "вокзал", "vokzal", "ڤوكزال", "محطة القطار", "Как пройти на вокзал?", "كيف أصل إلى محطة القطار؟", "كاك پرايتي نا ڤوكزال؟"),
        p("ru-city-airport", "ru-city", "аэропорт", "aeroport", "أيراپورت", "المطار", "Сколько ехать до аэропорта?", "كم يستغرق الوصول إلى المطار؟", "سكولكا يخات دو أيراپورتا؟"),
        p("ru-city-stop", "ru-city", "остановка", "ostanovka", "أستانوڤكا", "موقف الحافلة", "Где автобусная остановка?", "أين موقف الحافلة؟", "گدي أڤتوبوسنايا أستانوڤكا؟"),
        p("ru-city-far", "ru-city", "далеко", "daleko", "داليكو", "بعيد", "Это далеко отсюда?", "هل هذا بعيد من هنا؟", "إتا داليكو أتسيودا؟"),
        p("ru-city-near", "ru-city", "близко", "blizko", "بليزكا", "قريب", "Это близко.", "هذا قريب.", "إتا بليزكا"),
        p("ru-city-walk", "ru-city", "пешком", "peshkom", "پيشكوم", "على القدم", "Я пойду пешком.", "سأمشي على قدمي.", "يا پايدو پيشكوم"),
        p("ru-city-late", "ru-city", "опаздываю", "opazdyvayu", "أپازدِڤايو", "أنا متأخر", "Извините, я опаздываю.", "آسف، أنا متأخر.", "إزڤينيتي، يا أپازدِڤايو"),

        // المساعدة والطوارئ
        p("ru-help-help", "ru-help", "помогите", "pomogite", "پاموگيتي", "ساعدوني", "Помогите, пожалуйста!", "ساعدوني من فضلك!", "پاموگيتي، پاجالستا!"),
        p("ru-help-sick", "ru-help", "мне плохо", "mne plokho", "مني بلوخا", "حالتي سيئة", "Мне плохо, нужен врач.", "حالتي سيئة، أحتاج طبيباً.", "مني بلوخا، نوجين ڤراتش"),
        p("ru-help-pharmacy", "ru-help", "аптека", "apteka", "أپتيكا", "صيدلية", "Где ближайшая аптека?", "أين أقرب صيدلية؟", "گدي بليژايشايا أپتيكا؟"),
        p("ru-help-headache", "ru-help", "болит голова", "bolit golova", "باليت گالاڤا", "رأسي يؤلمني", "У меня болит голова.", "رأسي يؤلمني.", "أو مينيا باليت گالاڤا", "التركيب: у меня болит + العضو، أي «عندي يؤلم»."),
        p("ru-help-doctor", "ru-help", "вызовите врача", "vyzovite vracha", "ڤِزوڤيتي ڤراتشا", "نادوا طبيباً", "Вызовите врача, пожалуйста.", "نادوا طبيباً من فضلك.", "ڤِزوڤيتي ڤراتشا، پاجالستا"),
        p("ru-help-lostphone", "ru-help", "я потерял телефон", "ya poteryal telefon", "يا پاتيريال تيليفون", "أضعت هاتفي", "Я потерял телефон.", "أضعت هاتفي.", "يا پاتيريال تيليفون", "إذا كانت المتحدثة أنثى: я потеряла."),

        // عبارات يومية ومن الدراما
        p("ru-everyday-really", "ru-everyday", "серьёзно?", "ser'yozno?", "سيريوزنا؟", "حقاً؟", "Серьёзно? Ты шутишь?", "حقاً؟ أتمزح؟", "سيريوزنا؟ تي شوتيش؟"),
        p("ru-everyday-nolie", "ru-everyday", "да ладно", "da ladno", "دا لادنا", "لا تقل ذلك / مستحيل", "Да ладно, не может быть!", "مستحيل، لا يمكن أن يكون!", "دا لادنا، ني موژِت بِت!"),
        p("ru-everyday-wow", "ru-everyday", "ничего себе", "nichego sebe", "نيتشيڤو سيبيه", "يا للعجب", "Ничего себе! Это очень дорого.", "يا للعجب! هذا غال جداً.", "نيتشيڤو سيبيه! إتا أوتشين دوراگا"),
        p("ru-everyday-sure", "ru-everyday", "конечно", "konechno", "كانيشنا", "بالتأكيد", "Конечно, я помогу.", "بالتأكيد، سأساعدك.", "كانيشنا، يا پاموگو", "تنطق «كانيشنا» ولا تنطق تش؛ من أشهر أخطاء القراءة."),
        p("ru-everyday-maybe", "ru-everyday", "может быть", "mozhet byt'", "موژِت بِت", "ربما", "Может быть, позже.", "ربما لاحقاً.", "موژِت بِت، پوزي"),
        p("ru-everyday-dontknow", "ru-everyday", "я не знаю", "ya ne znayu", "يا ني زنايو", "لا أعرف", "Извините, я не знаю.", "آسف، لا أعرف.", "إزڤينيتي، يا ني زنايو"),
        p("ru-everyday-wait", "ru-everyday", "подожди", "podozhdi", "پادوژدي", "انتظر", "Подожди минуту.", "انتظر دقيقة.", "پادوژدي مينوتو", "الصيغة المهذبة للأكبر أو الغريب: подождите."),
        p("ru-everyday-faster", "ru-everyday", "быстрее", "bystreye", "بِسترييي", "أسرع", "Пожалуйста, быстрее.", "أسرع من فضلك.", "پاجالستا، بِسترييي"),
        p("ru-everyday-miss", "ru-everyday", "скучаю", "skuchayu", "سكوتشايو", "أشتاق", "Я по тебе скучаю.", "أشتاق إليك.", "يا پا تيبيه سكوتشايو"),
        p("ru-everyday-love", "ru-everyday", "люблю тебя", "lyublyu tebya", "ليوبليو تيبيا", "أحبك", "Я тебя люблю.", "أنا أحبك.", "يا تيبيا ليوبليو"),
        p("ru-everyday-goodnight", "ru-everyday", "спокойной ночи", "spokoynoy nochi", "سپاكويني نوتشي", "تصبح على خير", "Спокойной ночи, сладких снов.", "تصبح على خير، وأحلاماً حلوة.", "سپاكويني نوتشي، سلادكيخ سنوڤ"),
        p("ru-everyday-goodluck", "ru-everyday", "удачи", "udachi", "أوداتشي", "حظاً سعيداً", "Удачи тебе!", "حظاً سعيداً لك!", "أوداتشي تيبيه!")
    )
}