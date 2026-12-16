# LinguaForge — Progress

Last updated: 2026-12-17

## Repository
- [x] Public GitHub repository created: `elhaoy8474-png/LinguaForge`
- [x] Default branch confirmed: `main`
- [x] Initial project scope documented
- [ ] Android project scaffold and Gradle configuration
- [ ] First Gradle sync/build in target CodeAssist environment

## Implementation
| Area | Status | Evidence / notes |
|---|---|---|
| Product scope and architecture constraints | ✅ Documented | README.md |
| Core SM-2 scheduler | 🟡 Implemented, tests authored but not run | Sm2Scheduler.kt; original ease formula and 1/6-day intervals |
| Streak date rules | 🟡 Implemented, tests authored but not run | StreakCalculator.kt |
| Pronunciation similarity | 🟡 Implemented, tests authored but not run | PronunciationScorer.kt; normalized Levenshtein 0–100 |
| Learning content models | 🟡 Implemented, not compiled | ContentModels.kt; lesson/conversation size invariants |
| Russian learning content (55–75 items) | ⬜ Not started | Russian only before Korean/Italian |
| Room entities/DAOs/repositories | ⬜ Not started | Content separated from progress |
| Compose screens (12) | ⬜ Not started | RTL/LTR handling required |
| TTS / SpeechRecognizer | ⬜ Not started | Device-dependent; manual verification required |
| Unit tests | 🟡 Test source authored, not executed | SM-2, streak boundaries, pronunciation scoring |
| Build / APK | ⚠️ Not verified | No Android Gradle runtime available in this workspace |

## Implementation notes
- SM-2: initial ease 2.5, minimum 1.3; successful repetitions use 1-day then 6-day intervals and thereafter the updated ease factor. Quality 1 resets the repetition count; quality 3 passes but lowers ease.
- Streak: same-day activity is idempotent; yesterday increments; a gap of two or more days restarts at one. Display is zero after a gap longer than one day.
- Pronunciation: case-insensitive, trimmed, normalized Levenshtein similarity.
- Content schema is separate from learner progress by design. Content upserts must never overwrite progress rows.

## Rules for status
- ✅ Implemented and verified.
- 🟡 Implemented but not fully verified.
- ⚠️ Requires device/runtime verification.
- ⬜ Not implemented.

Never mark a feature complete based on source creation alone. Device-dependent behavior must include a manual test checklist. Do not claim Gradle sync, tests, or APK build unless actually executed.
