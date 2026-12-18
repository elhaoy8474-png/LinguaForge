package com.linguaforge.core.content.ko

import com.linguaforge.core.content.AlphabetEntry
import com.linguaforge.core.content.ConversationReply
import com.linguaforge.core.content.ConversationScenario
import com.linguaforge.core.content.ConversationStep
import com.linguaforge.core.content.ExampleSentence
import com.linguaforge.core.content.LanguageContent
import com.linguaforge.core.content.LearningLesson
import com.linguaforge.core.content.LearningUnit
import com.linguaforge.core.content.PartOfSpeech
import com.linguaforge.core.content.WordEntry

/**
 * A deliberately small Korean A0 starter track: greetings and hotel basics.
 * Hangul is the primary form, the Latin field follows the Revised Romanization
 * of Korean, and the Arabic pronunciation is a learning aid, not a phonetic
 * transcription. Words chosen to be useful at a hotel front desk and while
 * watching Korean dramas.
 */
object KoreanA0Content : LanguageContent {
    override val languageCode = "ko"
    override val displayNameArabic = "الكورية"
    override val flagEmoji = "🇰🇷"
    override val level = "A0"
    override val speechLocaleTag = "ko-KR"

    private fun word(
        id: String, unit: String, lesson: String, ko: String, roman: String, arPron: String,
        meaning: String, extra: List<String>, pos: PartOfSpeech,
        ex1: String, ex1Meaning: String, ex1Pron: String,
        ex2: String, ex2Meaning: String, ex2Pron: String,
        culture: String, mistake: String, review: Boolean = false
    ) = WordEntry(
        id = id, languageCode = "ko", unitId = unit, lessonId = lesson,
        original = ko, ipa = roman, arabicPronunciation = arPron,
        primaryMeaning = meaning, additionalMeanings = extra, partOfSpeech = pos,
        examples = listOf(
            ExampleSentence(ex1, ex1Meaning, ex1Pron),
            ExampleSentence(ex2, ex2Meaning, ex2Pron)
        ),
        culturalNote = culture,
        commonArabicSpeakerMistake = mistake,
        needsReview = review
    )

    override val alphabet = listOf(
        // الحروف الساكنة الأساسية
        AlphabetEntry("ko-g","ko","ㄱ (기역)","/g/ في بداية المقطع و/k/ في نهايته، قريبة من گ؛ ليست غ","가방 — حقيبة"),
        AlphabetEntry("ko-n","ko","ㄴ (니은)","/n/ مثل ن","나무 — شجرة"),
        AlphabetEntry("ko-d","ko","ㄷ (디귿)","/d/ في البداية و/t/ في النهاية، قريبة من د","도시 — مدينة"),
        AlphabetEntry("ko-r","ko","ㄹ (리을)","بين الراء واللام؛ ر خفيفة في البداية، ل في النهاية","라면 — نودلز"),
        AlphabetEntry("ko-m","ko","ㅁ (미음)","/m/ مثل م","물 — ماء"),
        AlphabetEntry("ko-b","ko","ㅂ (비읍)","/b/ في البداية و/p/ في النهاية، قريبة من ب","바다 — بحر"),
        AlphabetEntry("ko-s","ko","ㅅ (시옷)","/s/، وتقترب من ش قبل 이","사람 — إنسان"),
        AlphabetEntry("ko-ng","ko","ㅇ (이응)","صامت في أول المقطع، و/ŋ/ «نغ» في آخره","안녕 — مرحباً"),
        AlphabetEntry("ko-j","ko","ㅈ (지읒)","/tɕ/ بين الجيم المصرية والتش","집 — بيت"),
        AlphabetEntry("ko-ch","ko","ㅊ (치읓)","«تش» مع نفس قوي","차 — شاي"),
        AlphabetEntry("ko-k","ko","ㅋ (키읔)","ك مع نفس قوي","커피 — قهوة"),
        AlphabetEntry("ko-t","ko","ㅌ (티읕)","ت مع نفس قوي","토마토 — طماطم"),
        AlphabetEntry("ko-p","ko","ㅍ (피읖)","پ مع نفس قوي","포도 — عنب"),
        AlphabetEntry("ko-h","ko","ㅎ (히읗)","هـ خفيفة، وتكاد تختفي بين حرفين متحركين","하나 — واحد"),
        // الحركات الأساسية
        AlphabetEntry("ko-a","ko","ㅏ","فتحة قصيرة «أَ»","아이 — طفل"),
        AlphabetEntry("ko-ya","ko","ㅑ","«يا»","야구 — بيسبول"),
        AlphabetEntry("ko-eo","ko","ㅓ","بين الفتحة والضمة، «أو» مفتوحة","어머니 — أم"),
        AlphabetEntry("ko-yeo","ko","ㅕ","«يو» ممالة نحو الياء","여기 — هنا"),
        AlphabetEntry("ko-o","ko","ㅗ","«أو» بضم الشفتين","오이 — خيار"),
        AlphabetEntry("ko-yo","ko","ㅛ","«يو»","요리 — طبخ"),
        AlphabetEntry("ko-u","ko","ㅜ","«أو» ممدودة","우유 — حليب"),
        AlphabetEntry("ko-yu","ko","ㅠ","«يو» ممدودة","유리 — زجاج"),
        AlphabetEntry("ko-eu","ko","ㅡ","بين «إي» و«أو» بلا تدوير الشفتين","그림 — رسم"),
        AlphabetEntry("ko-i","ko","ㅣ","«إي»","이름 — اسم")
    )

    override val units = listOf(
        LearningUnit("ko-u1","ko","التحيات والفندق","عبارات تحتاجها في الفندق ومع المسلسلات الكورية.",1,listOf("ko-u1-l1","ko-u1-l2"))
    )

    override val lessons = listOf(
        LearningLesson("ko-u1-l1","ko-u1","التحيات والأدب",1,listOf("ko-hello","ko-thanks","ko-yes","ko-no","ko-sorry","ko-goodbye","ko-okay","ko-excuse")),
        LearningLesson("ko-u1-l2","ko-u1","في الفندق",2,listOf("ko-room","ko-reservation","ko-name","ko-passport","ko-howmuch","ko-toilet","ko-water","ko-help"))
    )

    override val words = listOf(
        // Lesson 1 — Greetings and politeness
        word("ko-hello","ko-u1","ko-u1-l1","안녕하세요","annyeonghaseyo","آن-نيونغ-ها-سيو","مرحباً",listOf("أهلاً","تحية عامة"),PartOfSpeech.INTERJECTION,"안녕하세요, 저는 아흐메드입니다.","مرحباً، أنا أحمد.","آن-نيونغ-ها-سيو، تشو-نون أحميدي-منيدا","안녕하세요, 방을 찾고 있어요.","مرحباً، أبحث عن غرفة.","آن-نيونغ-ها-سيو، بانغ-ول تشات-كو إت-سو-يو","تحية تُقال في أي وقت من اليوم، وعادةً يرافقها انحناء خفيف بالرأس.","لا تستخدم 안녕 وحدها مع الغرباء أو النزلاء؛ هي للمقربين فقط."),
        word("ko-thanks","ko-u1","ko-u1-l1","감사합니다","gamsahamnida","كام-سا-هام-ني-دا","شكراً",listOf("ممتن"),PartOfSpeech.INTERJECTION,"도와주셔서 감사합니다.","شكراً لمساعدتك.","توا-وا-جو-سيو-سو كام-سا-هام-ني-دا","감사합니다, 방이 아주 좋아요.","شكراً، الغرفة جيدة جداً.","كام-سا-هام-ني-دا، بانغ-يي آ-جو تشو-آ-يو","الصيغة الرسمية المهذبة، وهي المناسبة مع النزلاء والزملاء الأكبر سناً.","لا تستبدلها بـ 고마워 في العمل؛ هي أقل رسمية بكثير."),
        word("ko-yes","ko-u1","ko-u1-l1","네","ne","ني","نعم",listOf("حاضر","تمام"),PartOfSpeech.INTERJECTION,"네, 맞아요.","نعم، صحيح.","ني، مات-تشا-يو","네, 예약했습니다.","نعم، لقد حجزت.","ني، يياك-هيت-سوم-ني-دا","تُستخدم أيضاً بمعنى «حاضر» عند سماع طلب من زميل أو نزيل.","يسمعها البعض «دي» في بعض اللهجات الكورية؛ المعيار «ني»."),
        word("ko-no","ko-u1","ko-u1-l1","아니요","aniyo","أ-ني-يو","لا",listOf("ليس كذلك"),PartOfSpeech.INTERJECTION,"아니요, 괜찮아요.","لا، لا بأس.","أ-ني-يو، غوين-تشا-نا-يو","아니요, 저는 한국 사람이 아니에요.","لا، أنا لست كوريًا.","أ-ني-يو، تشو-نون هان-غوك سا-رام-يي أ-ني-يه-يو","الرفض في كوريا يُلطَّف غالباً بـ 아니요 ثم سبب قصير أو شكر.","أنا لا تناسب الغرباء؛ 아니요 هي المهذبة."),
        word("ko-sorry","ko-u1","ko-u1-l1","죄송합니다","joesonghamnida","تشوي-سونغ-هام-ني-دا","آسف",listOf("المعذرة"),PartOfSpeech.INTERJECTION,"늦어서 죄송합니다.","آسف على التأخير.","نو-جو-سو تشوي-سونغ-هام-ني-دا","죄송합니다, 다시 한 번 말해 주세요.","آسف، أعد مرة أخرى من فضلك.","تشوي-سونغ-هام-ني-دا، تا-سي هان بون مال-هي جو-سيو","اعتذار رسمي، وهو المتوقع في الفندق أمام النزيل.","미안해요 أخف وأقل رسمية؛ لا تستخدمها مع النزيل."),
        word("ko-goodbye","ko-u1","ko-u1-l1","안녕히 가세요","annyeonghi gaseyo","آن-نيونغ-هي كا-سيو","مع السلامة",listOf("إلى اللقاء"),PartOfSpeech.PHRASE,"안녕히 가세요, 또 오세요.","مع السلامة، تعال مرة أخرى.","آن-نيونغ-هي كا-سيو، تو أو-سيو","손님, 안녕히 가세요.","عميلنا العزيز، مع السلامة.","سون-نيم، آن-نيونغ-هي كا-سيو","تُقال لمن يغادر المكان؛ أما من يبقى فيُقال له 안녕히 계세요.","لا تقلها لمن يبقى في المكان؛ استخدم 안녕히 계세요."),
        word("ko-okay","ko-u1","ko-u1-l1","괜찮아요","gwaenchanayo","غوين-تشا-نا-يو","لا بأس",listOf("أنا بخير","لا شكراً"),PartOfSpeech.PHRASE,"괜찮아요, 걱정하지 마세요.","لا بأس، لا تقلق.","غوين-تشا-نا-يو، كوك-جونغ-ها-جي ما-سيو","물은 괜찮아요.","الماء لا أحتاجه.","مول-ون غوين-تشا-نا-يو","تُستخدم للطمأنة وللرفض اللطيف في الوقت نفسه.","قد تعني «لا شكراً»؛ لا تفهمها دائماً كموافقة."),
        word("ko-excuse","ko-u1","ko-u1-l1","실례합니다","sillyehamnida","شيل-ليه-هام-ني-دا","عفواً",listOf("المعذرة","لو سمحت"),PartOfSpeech.PHRASE,"실례합니다, 화장실이 어디예요?","عفواً، أين الحمام؟","شيل-ليه-هام-ني-دا، هوا-جانغ-سيل-لي أو-دي-يه-يو","실례합니다, 잠깐 지나갈게요.","عفواً، سأمر سريعاً.","شيل-ليه-هام-ني-دا، تشام-كان جي-نا-غال-كيه-يو","تُقال لطلب الانتباه أو المرور في مكان مزدحم.","للاعتذار عن خطأ استخدم 죄송합니다 لا 실례합니다."),

        // Lesson 2 — At the hotel
        word("ko-room","ko-u1","ko-u1-l2","방","bang","بانغ","غرفة",listOf("حجرة"),PartOfSpeech.NOUN,"방을 예약하고 싶어요.","أريد حجز غرفة.","بانغ-ول يياك-ها-غو سي-بو-يو","방이 아주 깨끗해요.","الغرفة نظيفة جداً.","بانغ-يي آ-جو كي-كيت-هيه-يو","غرفة الفندق تُسمى 객실 في اللافتات الرسمية، و방 في الكلام اليومي.","النون في نهاية 방 خفيفة، وليست غيناً عربية ثقيلة."),
        word("ko-reservation","ko-u1","ko-u1-l2","예약","yeyak","يياك","حجز",listOf("موعد محجوز"),PartOfSpeech.NOUN,"예약이 있습니다. 이름은 아흐메드입니다.","لدي حجز. الاسم أحمد.","يياك-يي إت-سوم-ني-دا. إي-ريم-ون أحميدي-منيدا","예약을 취소하고 싶어요.","أريد إلغاء الحجز.","يياك-ول تشوي-سو-ها-غو سي-بو-يو","تُستخدم للحجز في الفندق والمطعم وعيادة الطبيب.","تُنطق «يياك» بمدّ خفيف في البداية، لا «ياك»."),
        word("ko-name","ko-u1","ko-u1-l2","이름","ireum","إي-ريم","اسم",listOf("الاسم الشخصي"),PartOfSpeech.NOUN,"이름이 어떻게 되세요?","ما اسمك؟","إي-ريم-يي أو-تو-كيه دوي-سيو؟","제 이름은 아흐메드예요.","اسمي أحمد.","تشيه إي-ريم-ون أحميدي-يه-يو","صيغة مهذبة جداً للسؤال عن الاسم، مناسبة في الفندق.","이름이 뭐예요؟ أقل رسمية؛ لا تبدأ بها مع النزيل."),
        word("ko-passport","ko-u1","ko-u1-l2","여권","yeogwon","يو-غوون","جواز سفر",listOf("وثيقة السفر"),PartOfSpeech.NOUN,"여권을 보여 주세요.","أرني جواز السفر من فضلك.","يو-غوون-ول بو-يو جو-سيو","여권은 여기 있습니다.","جواز السفر هنا.","يو-غوون-ون يو-غي إت-سوم-ني-دا","يُطلب عند تسجيل الوصول في الفندق.","الحرف ㅕ ليس ياءً مفتوحة مثل «يا»؛ اقترب من «يو»."),
        word("ko-howmuch","ko-u1","ko-u1-l2","얼마예요?","eolmayeyo?","أول-ما-يه-يو؟","بكم؟",listOf("كم السعر؟"),PartOfSpeech.PHRASE,"이 방은 하루에 얼마예요?","كم هذه الغرفة في اليوم؟","إي بانغ-ون ها-رو-يه أول-ما-يه-يو؟","커피가 얼마예요?","كم سعر القهوة؟","كو-بي-غا أول-ما-يه-يو؟","سؤال سعر مباشر ومهذب في المتاجر والمقاهي.","얼마예요 للسعر و몇 명이에요 لعدد الأشخاص؛ لا تخلط بينهما."),
        word("ko-toilet","ko-u1","ko-u1-l2","화장실","hwajangsil","هوا-جانغ-سيل","حمام",listOf("دورة المياه"),PartOfSpeech.NOUN,"화장실이 어디예요?","أين الحمام؟","هوا-جانغ-سيل-لي أو-دي-يه-يو؟","화장실은 복도 끝에 있어요.","الحمام في نهاية الممر.","هوا-جانغ-سيل-ون بوك-دو كوت-هيه إت-سو-يو","الكلمة المستخدمة في كل الأماكن العامة تقريباً.","لا تستخدم كلمة toilet الإنجليزية؛ 화장실 هي المفهومة دائماً."),
        word("ko-water","ko-u1","ko-u1-l2","물","mul","مول","ماء",listOf("مياه"),PartOfSpeech.NOUN,"물 한 병 주세요.","زجاجة ماء من فضلك.","مول هان بيونغ جو-سيو","물은 무료예요?","هل الماء مجاني؟","مول-ون مو-ريو-يه-يو؟","في المطاعم الكورية الماء عادةً مجاني على الطاولة.","لا تقصّر اللام؛ «مول» أقرب من «مُل»."),
        word("ko-help","ko-u1","ko-u1-l2","도와주세요","dowajuseyo","توا-وا-جو-سيو","ساعدني من فضلك",listOf("أحتاج مساعدة"),PartOfSpeech.PHRASE,"잠깐 도와주세요.","ساعدني لحظة من فضلك.","تشام-كان توا-وا-جو-سيو","도와주세요, 길을 잃었어요.","ساعدني، لقد تهت.","توا-وا-جو-سيو، كي-رول إي-رو-سو-يو","عبارة مباشرة ومهذبة لطلب المساعدة، مناسبة للطوارئ.","تبدأ بـ «توا» لا «دو»؛ ㅈ هنا قريبة من الجيم المصرية.")
    )

    override val conversations = listOf(
        ConversationScenario("ko-hotel","ko","تسجيل الوصول في الفندق","فندق",listOf(
            ConversationStep("어서 오세요. 예약하셨어요?","أهلاً بك. هل لديك حجز؟","أو-سو أو-سيو. يياك-ها-شيو-سو-يو؟",listOf(
                ConversationReply("네, 예약했습니다. 이름은 아흐메드입니다.","نعم، لدي حجز. الاسم أحمد.","ني، يياك-هيت-سوم-ني-دا. إي-ريم-ون أحميدي-منيدا","ابدأ بـ 네 لتأكيد الحجز، ثم اذكر الاسم كما هو في الجواز."),
                ConversationReply("아니요, 방을 예약하고 싶어요.","لا، أريد حجز غرفة.","أ-ني-يو، بانغ-ول يياك-ها-غو سي-بو-يو","صيغة مهذبة لطلب غرفة بدون حجز مسبق."),
                ConversationReply("잠시만요, 예약을 확인할게요.","لحظة، سأتحقق من الحجز.","تشام-سي-مان-يو، يياك-ول هواك-ين-هال-كيه-يو","잠시만요 تعني «لحظة من فضلك».")
            )),
            ConversationStep("여권을 보여 주세요.","أرني جواز السفر من فضلك.","يو-غوون-ول بو-يو جو-سيو",listOf(
                ConversationReply("여기 있습니다.","ها هو.","يو-غي إت-سوم-ني-دا","رد قصير ومهذب عند تقديم شيء."),
                ConversationReply("네, 잠깐만 기다려 주세요.","نعم، انتظر لحظة من فضلك.","ني، تشام-كان-مان كي-دا-ريو جو-سيو","기다려 주세요 تعني «انتظر من فضلك»."),
                ConversationReply("여권이 여기 있어요.","جواز السفر هنا.","يو-غوون-يي يو-غي إت-سو-يو","صيغة أقل رسمية قليلاً، مقبولة مع الزملاء.")
            )),
            ConversationStep("방은 3층입니다. 엘리베이터는 저쪽에 있어요.","الغرفة في الطابق الثالث. المصعد من ذلك الجانب.","بانغ-ون سام-تشونغ-يم-ني-دا. إل-لي-بي-إي-تو-نون تشو-تشوك-يه إت-سو-يو",listOf(
                ConversationReply("감사합니다. 와이파이 비밀번호가 뭐예요?","شكراً. ما كلمة سر الواي فاي؟","كام-سا-هام-ني-دا. وا-يي-با-يي بي-ميل-بون-هو-غا مو-يه-يو؟","سؤال عملي شائع عند الوصول."),
                ConversationReply("감사합니다. 조식은 몇 시예요?","شكراً. في أي ساعة الإفطار؟","كام-سا-هام-ني-دا. تشو-شيك-ون ميو-تشي-يه-يو؟","조식 هي كلمة الإفطار في الفندق."),
                ConversationReply("네, 알겠습니다. 감사합니다.","نعم، فهمت. شكراً.","ني، آل-غيت-سوم-ني-دا. كام-سا-هام-ني-دا","알겠습니다 تعني «فهمت» أو «حسناً».")
            ))
        ))
    )

    init {
        require(words.size == 16) { "Korean A0 seed must contain exactly 16 vocabulary items" }
        require(alphabet.size == 24) { "Korean alphabet starter set must contain 6 sound cards" }
        require(words.all { it.languageCode == languageCode }) { "Every Korean word must carry the ko language code" }
        require(words.map { it.id }.distinct().size == words.size) { "Korean word IDs must be unique" }
        require(units.sumOf { unit -> lessons.filter { it.unitId == unit.id }.sumOf { it.wordEntryIds.size } } == words.size) {
            "Every Korean word must belong to exactly one lesson"
        }
    }
}
