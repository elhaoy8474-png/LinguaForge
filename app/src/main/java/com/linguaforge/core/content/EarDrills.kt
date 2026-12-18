package com.linguaforge.core.content

/**
 * Stage 2 of the learning path: sound discrimination.
 *
 * These are the contrasts an Arabic speaker cannot hear by default, so a word can be
 * perfectly "correct" and still unintelligible. Each pair is two real words that differ
 * only in the contrast being trained, so the learner hears the difference in a word
 * rather than in an isolated vowel.
 *
 * The Arabic hints are deliberately written the way an Arabic speaker would say the two
 * sounds, including the part where Arabic has no exact equivalent (ㅓ is a short "o/e"
 * blend, ㅡ is a flat "eu", ы is a dark "i"). The target script is kept out of the drill
 * until the learner asks for it, because letters come in stage 3.
 */
data class EarPair(
    val first: String,
    val second: String,
    val firstHint: String,
    val secondHint: String,
    val firstMeaning: String,
    val secondMeaning: String,
    val firstLetter: String,
    val secondLetter: String
)

data class EarDrill(
    val id: String,
    val titleArabic: String,
    val whyArabic: String,
    val tipArabic: String,
    val pairs: List<EarPair>
)

object EarDrills {

    private val korean = listOf(
        EarDrill(
            id = "ko-eo-o",
            titleArabic = "ㅓ مقابل ㅗ",
            whyArabic = "الصوتين دول أقرب حاجة في الكوري للعربي، والفرق بينهم هو اللي بيخلي كلمة مفهومة أو لأ. ㅓ بتتقال والفم مفتوح شوية زي \"أُو\" مفتوحة، وㅗ بتتقال والشفايف مدوّرة زي \"أو\" في \"قالوا\".",
            tipArabic = "ㅓ = أُو مفتوحة، من غير تدوير الشفايف. ㅗ = أُو مدوّرة، الشفايف بتستدير للأمام.",
            pairs = listOf(
                EarPair(
                    first = "것", second = "곳",
                    firstHint = "كَوْت", secondHint = "كُوت",
                    firstMeaning = "شيء", secondMeaning = "مكان",
                    firstLetter = "것 (ㄱ + ㅓ + ㅅ)", secondLetter = "곳 (ㄱ + ㅗ + ㅅ)"
                ),
                EarPair(
                    first = "점", second = "좀",
                    firstHint = "كَوْم", secondHint = "كُوم",
                    firstMeaning = "نقطة", secondMeaning = "شوية / قليلاً",
                    firstLetter = "점 (ㅈ + ㅓ + ㅁ)", secondLetter = "좀 (ㅈ + ㅗ + ㅁ)"
                ),
                EarPair(
                    first = "벌", second = "볼",
                    firstHint = "بَوْل", secondHint = "بُول",
                    firstMeaning = "نحلة / عقاب", secondMeaning = "خد",
                    firstLetter = "벌 (ㅂ + ㅓ + ㄹ)", secondLetter = "볼 (ㅂ + ㅗ + ㄹ)"
                )
            )
        ),
        EarDrill(
            id = "ko-eu-u",
            titleArabic = "ㅡ مقابل ㅜ",
            whyArabic = "ㅡ صوت مسطّح، الشفايف سايبة ومش مدوّرة خالص، وㅜ صوت مدوّر زي \"أو\" في العربي. العربي مش عنده الصوت المسطّح ده، فبيتحول تلقائي لـ\"أو\"، والنتيجة كلمة تانية.",
            tipArabic = "ㅡ = زي \"إي\" بس من غير ما تشد الشفايف، الشفايف سايبة. ㅜ = \"أو\" مدوّرة.",
            pairs = listOf(
                EarPair(
                    first = "그림", second = "구름",
                    firstHint = "كُورِيم (مسطّحة)", secondHint = "كُورُوم (مدوّرة)",
                    firstMeaning = "رسم / صورة", secondMeaning = "سحابة",
                    firstLetter = "그림 (ㅡ)", secondLetter = "구름 (ㅜ)"
                ),
                EarPair(
                    first = "그", second = "구",
                    firstHint = "كُو (مسطّحة)", secondHint = "كُو (مدوّرة)",
                    firstMeaning = "ذلك / ذاك", secondMeaning = "الرقم تسعة",
                    firstLetter = "그 (ㅡ)", secondLetter = "구 (ㅜ)"
                ),
                EarPair(
                    first = "늘", second = "눌",
                    firstHint = "نُول (مسطّحة)", secondHint = "نُول (مدوّرة)",
                    firstMeaning = "دائماً", secondMeaning = "يضغط (جذر الفعل)",
                    firstLetter = "늘 (ㅡ)", secondLetter = "눌 (ㅜ)"
                )
            )
        )
    )

    private val russian = listOf(
        EarDrill(
            id = "ru-y-i",
            titleArabic = "ы مقابل и",
            whyArabic = "и صوت رقيق زي \"إي\"، وы صوت مفخّم مافيش بعده ياء خالص: لسانك بيرجع لورا وبعدها الحرف اللي قبله بيبقى مفخّم. العربي لما يشوف ы بيقولها \"إي\"، فالكلمة بتتغير.",
            tipArabic = "и = إي رقيقة، زي \"فِيل\". ы = بين إي وأو، اللسان لورا من غير ياء.",
            pairs = listOf(
                EarPair(
                    first = "был", second = "бил",
                    firstHint = "بِيل (مفخّمة)", secondHint = "بِيل (رقيقة)",
                    firstMeaning = "كان", secondMeaning = "كان يضرب",
                    firstLetter = "был (ы)", secondLetter = "бил (и)"
                ),
                EarPair(
                    first = "выть", second = "вить",
                    firstHint = "ڤِيت (مفخّمة)", secondHint = "ڤِيت (رقيقة)",
                    firstMeaning = "يعوي", secondMeaning = "يلف / يجدل",
                    firstLetter = "выть (ы)", secondLetter = "вить (и)"
                ),
                EarPair(
                    first = "пыл", second = "пил",
                    firstHint = "بِيل (مفخّمة)", secondHint = "بِيل (رقيقة)",
                    firstMeaning = "حماس / لهيب", secondMeaning = "شرب",
                    firstLetter = "пыл (ы)", secondLetter = "пил (и)"
                )
            )
        ),
        EarDrill(
            id = "ru-hard-soft",
            titleArabic = "الحرف المفخّم مقابل المرقّق",
            whyArabic = "في الروسي كل حرف ساكن ليه نسختين: واحدة مفخّمة وواحدة مرقّقة (بعدها ياء خفيفة). العربي بيقول النسخة المفخّمة على طول، فكلمات كتير بتطلع غلط.",
            tipArabic = "المفخّم: اللسان لورا والصوت أتخن. المرقّق: اللسان لقدام وفيه ياء خفيفة في الآخر.",
            pairs = listOf(
                EarPair(
                    first = "лук", second = "люк",
                    firstHint = "لُوك (مفخّمة)", secondHint = "لْيُوك (مرقّقة)",
                    firstMeaning = "بصل", secondMeaning = "فتحة / باب أرضي",
                    firstLetter = "лук (л + у)", secondLetter = "люк (л + ю)"
                ),
                EarPair(
                    first = "рад", second = "ряд",
                    firstHint = "رَاد (مفخّمة)", secondHint = "رْيَاد (مرقّقة)",
                    firstMeaning = "مبسوط / سعيد", secondMeaning = "صف / ترتيب",
                    firstLetter = "рад (р + а)", secondLetter = "ряд (р + я)"
                ),
                EarPair(
                    first = "угол", second = "уголь",
                    firstHint = "أُوگُل (مفخّمة)", secondHint = "أُوگُلْ (مرقّقة، بلام خفيفة)",
                    firstMeaning = "زاوية", secondMeaning = "فحم",
                    firstLetter = "угол (л مفخّمة)", secondLetter = "уголь (ль مرقّقة)"
                )
            )
        )
    )

    fun forLanguage(languageCode: String): List<EarDrill> = when (languageCode) {
        "ko" -> korean
        "ru" -> russian
        else -> emptyList()
    }
}
