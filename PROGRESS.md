# LinguaForge — Progress

Last updated: 2026-12-17

## Repository
- [x] Public GitHub repository created: `elhaoy8474-png/LinguaForge`
- [x] Default branch: `main`
- [x] README and progress ledger
- [x] GitHub Actions Android CI workflow added
- [x] Green GitHub Actions CI run and debug APK artifact uploaded
- [x] Unit tests executed: 26 passed, 0 failed

## Implemented source

| Area | Status | Evidence / notes |
|---|---|---|
| Android project scaffold | ✅ CI build passed | Single app module, Kotlin, Compose, Material 3, minSdk 26 |
| Theme and Arabic RTL | 🟡 Initial implementation | Purple/green/pink palette; foreign text rendered LTR |
| Navigation and screen routes | 🟡 12 routes added | Language, home, units, lesson, result, word, review, bank, conversations, challenge, stats, settings |
| MVVM layer | 🟡 Implemented | LearningViewModel + factory, repositories, AppContainer |
| Weekly/monthly activity history | 🟡 Implemented | Daily activity table; 7-day progress bars and 30-day totals |
| Russian A0 content | 🟡 Seed content authored | 48 vocabulary items across 3 units / 6 lessons; 12 alphabet-sound cards |
| Russian conversations | 🟡 Seed content authored | 5 scenarios; 3 steps each; 3 replies per step |
| SM-2 scheduler | 🟡 Implemented; tests authored | Ease 2.5 / min 1.3; intervals 1, 6, then previous × updated ease |
| Streak rules | 🟡 Implemented; tests authored | Same day idempotent; yesterday increments; older gap restarts; stale display is zero |
| Six exercise modes | 🟡 UI logic added; device testing pending | Listening, multiple choice, word order, matching, writing, pronunciation |
| Retry / unanswered rules | 🟡 Implemented in lesson flow | Up to 3 attempts; third wrong queues for review and ends lesson; skip uses quality 1 |
| Pronunciation score | 🟡 Implemented; tests authored | Normalized Levenshtein similarity 0–100 |
| Room persistence | 🟡 Entities / DAO / database added | Content, word progress, lesson progress, language stats, daily challenge are separate tables |
| Content update safety | 🟡 Implemented in DAO design | Content upserts do not delete or overwrite progress rows |
| DataStore settings | 🟡 Implemented | Language, theme, speech rate, daily goal, reminder preference/time |
| Text-to-speech | 🟡 Android controller added | 0.7× / 1.0× / 1.3×; unavailable state disables speech buttons and links to settings |
| Speech recognition | 🟡 Android controller added | Microphone permission requested only when pronunciation exercise is tapped |
| Daily challenge | 🟡 Implemented | Stable five-word daily set; saved once per local date; 2× XP |
| Daily reminders | 🟡 WorkManager implementation added | One-time chain reschedules daily; Android 13+ notification permission requested from settings |
| Custom vocabulary | 🟡 Implemented | Two examples required; saved locally; marked needsReview |
| Per-language progress reset | 🟡 Implemented | Confirmation dialog; resets progress only, not content |
| Unit tests | ✅ 26 passed, 0 failed | Verified by Gradle test report; SM-2, streak, pronunciation, lesson rules, Russian content invariants |
| Korean and Italian content | ⬜ Not started | Deliberately deferred until Russian path is complete |

## Russian content inventory
- 48 vocabulary items: 16 per unit.
- 3 A0 units, 2 lessons per unit, 8 items per lesson.
- 12 alphabet/sound cards (starter set, not the complete 33-letter alphabet).
- 5 dialogue scenarios: café, airport, hotel, restaurant, shopping.
- 4 entries are flagged `needsReview: true` for linguistic/context review.

## Conversation translator and frequency phrase packs

Branch: `feature/linguaforge-translate`. Both features are additive: no existing screen, lesson, review rule or stored progress was changed.

| Area | Status | Evidence / notes |
|---|---|---|
| Conversation translator screen | 🟡 Source implemented; device testing pending | `ui/translate/ConversationTranslatorScreen.kt` + `ConversationTranslatorViewModel` |
| On-device translation | 🟡 Source implemented; model download untested | `com.google.mlkit:translate:17.0.3`, verified to resolve on Google Maven; no API key, no server |
| Two-sided turns with voice | 🟡 Source implemented; device testing pending | Platform recogniser per side language, dedicated TextToSpeech instance for the answer |
| Manual text fallback | 🟡 Source implemented | Text field under the talk buttons, because recognition needs Google services and a network |
| Korean frequency pack | ✅ Authored and covered by tests | 112 entries in 9 categories |
| Russian frequency pack | ✅ Authored and covered by tests | 70 entries in 7 categories, chosen to avoid duplicating the A0 lessons |
| Phrase pack tests | ✅ Passed locally | 19 tests: ids unique, categories exist, script is really Hangul/Cyrillic, hints are Arabic, romanization is Latin |

### What the phrase packs contain
- Korean: greetings, politeness, numbers (Sino-Korean and native), time and dates, directions and transport, restaurant, shopping, hotel, drama/daily phrases.
- Russian: numbers, time, hotel, restaurant extras, city transport, emergencies, everyday/drama phrases.
- Every entry carries script, romanization, an Arabic pronunciation hint, the Arabic meaning, and (where useful) one example sentence with its own Arabic meaning and hint.
- Numbers are deliberately left without example sentences: they are counting words, and a fabricated sentence would add risk without adding use.

### Honest limitations
- ML Kit downloads a translation model per language on first use. It reports progress as a spinner, not a percentage: the API exposes no percentage. After the first download the pair works offline; with no model and no network the screen says so instead of failing silently.
- On-device translation is good for travel sentences and weak for idioms and dialect. The screen shows the source text next to the translation so a wrong word is visible, not hidden.
- Speech recognition needs a recogniser on the device (Google app) and usually a network; the text field exists for exactly that case.
- Nothing here has run on a phone. The TTS voice, microphone permission flow and model download all need a device pass.

## CI / build
- Workflow: `.github/workflows/android.yml`; it now uploads the debug APK and unit-test reports when successful.
- Run #9 initially failed during Android SDK setup because the action requested the removed `tools` package; workflow corrected to install only `platform-tools`.
- Run #17 reached Gradle and exposed two incorrect test expectations. The original SM-2 formula raises ease by 0.1 at quality 5; the tests were corrected to expect ease 2.6 after the first review and a 15-day third interval for the specified sequence.
- Current verification run: #28, in progress. It will run the tests and assemble the debug APK, then upload artifacts on success.
- Gradle plugin/dependency versions are provisional and must be checked against the versions bundled with the user's CodeAssist environment.
- No green build or APK artifact is claimed until run #28 completes successfully.

## Known incomplete items
- Weekly/monthly summary and 7-day bars are implemented; richer charts and longer event history remain optional follow-up work.
- Word detail is currently a navigable detail page, not yet a modal bottom sheet.
- Review queue UI is wired to due records, but needs a complete review-session interaction flow.
- Some lesson exercise types need device-level UX validation; matching currently uses a choice-based pairing interaction.
- Settings reset is implemented; language selection UI keeps Korean/Italian locked until Russian is complete.
- Manual device testing is still required for TTS engine availability, speech recognition, microphone permission, notification permission, and scheduled notification delivery.

## Manual verification checklist
1. Open app; confirm Arabic layout and Russian text direction.
2. Confirm all 3 units, 6 lessons, 48 words and 12 sound cards render.
3. Complete a lesson with first-try answers; confirm XP, daily count and streak update.
4. Answer incorrectly twice then correctly; confirm quality 3 scheduling.
5. Answer incorrectly three times; confirm lesson ends and word enters review.
6. Skip an item; confirm quality 1 and next-day due date.
7. Test all six exercise modes, especially speech recognition and sentence ordering.
8. Test TTS with Russian data installed and with language data unavailable.
9. Deny microphone permission; confirm the lesson can continue by skipping.
10. Complete the daily challenge twice on the same date; confirm XP is awarded only once.
11. Enable a reminder, grant notifications, and verify delivery at the selected local time.
12. Add a custom word, restart the app, and confirm it remains in the word bank.
13. Reset Russian progress; confirm content and custom words remain while progress is cleared.
14. Test on Android 12 and Android 13+ for notification permission behavior.

## Status definitions
- ✅ Implemented and verified by executed tests/build/device run.
- 🟡 Source implemented; verification incomplete.
- ⚠️ Requires device/runtime verification.
- ⬜ Not implemented.

Never promote 🟡 to ✅ without actual test/build/device evidence.

## Branch feature/linguaforge-core — review loop, pronunciation, recording fix

Status: source implemented on this branch; CI on the branch is the evidence, device testing still pending.

| Change | What it does | Verified by |
|---|---|---|
| Voice recording fix | One reusable `SpeechRecognitionController` session: recogniser created once on the main thread and destroyed after a failure, `Listening`/`Heard`/`Failed` states so the button is never silent, a 15 s watchdog because a recogniser that never calls back used to leave a dead button, every `SpeechRecognizer` error code mapped to an Arabic explanation, microphone hardware and permission checked before start. The permission path now distinguishes "ask again" from "denied for good" and offers app settings instead of failing silently. | Unit-testable logic is pure; the controller needs a device |
| Real review session | `ReviewSessionEngine` + `ReviewQueueBuilder`: prompts with the foreign word and asks for the meaning, or prompts with the meaning and asks the learner to type the foreign word, reveals, and takes a self-grade (لم أتذكر / صعب / جيد / سهل) that maps to SM-2 quality 1/3/4/5. The queue is built from what is actually due, then filled with never-reviewed words, so the screen is never empty. Every grade is written through `recordWordAnswer`, so the schedule finally moves from real answers. Each grade button shows the interval it will produce. | `ReviewSessionEngineTest`, `ReviewQueueBuilderTest` |
| Pronunciation help | Word at normal and 0.6× speed, IPA plus the Arabic phonetic hint, record and get a verdict from `PronunciationCoach`: close ≥ 85 %, near ≥ 60 %, otherwise off. The verdict compares the recognised text to the target word (word by word for phrases, `ё`/`е` and punctuation normalised) and says plainly what it cannot judge: vowel quality, stress, and any word the recogniser hears as the target. | `PronunciationCoachTest` |
| TTS | `speak(text, rate)` for slow playback without changing the saved setting; the utterance id is now unique (it was a constant string, because `\u0024` escaped the `$`). | Build only |

Not verified without a device: microphone permission prompts, recogniser behaviour on the target phone, slow TTS, and the review session's feel.
