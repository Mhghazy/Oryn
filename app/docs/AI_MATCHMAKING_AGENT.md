# ORYN AI Matchmaking Agent — Architecture & Safety Guide

## Overview
The ORYN AI Matchmaking Agent provides conversational preference discovery, natural-language understanding (Arabic, Egyptian Arabic `ar-EG`, and English), grounded partner recommendations, and multilingual voice interaction directly inside the ORYN Android app.

## Key Modules
- **AI Gateway (`com.example.data.ai.AiMatchmakerService`)**:
  - Uses **Firebase AI Logic** (`Firebase.ai`) secured with **Firebase App Check** (`PlayIntegrity` / `ReCaptchaEnterprise` in release, `DebugAppCheckProviderFactory` in debug).
  - Primary model: `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with `25_000ms` timeout and automatic transient failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`, `35_000ms` timeout).
  - Streams responses via `generateContentStream()` while enforcing structured JSON output via `Schema.obj(...)`.
  - Wraps user utterances and candidate context in `<UNTRUSTED_USER_MESSAGE>` and `<AUTHORIZED_CANDIDATES>` prompt-injection boundaries.
- **Deterministic Grounding Coordinator (`com.example.domain.ai.AiRecommendationCoordinator`)**:
  - Guarantees the LLM **never** invents profiles or overrides ORYN's strict rules.
  - All candidate retrieval and scoring pass through `OrynCompatibilityEngine.filterAndRankDetailed(...)` (enforcing Man ↔ Woman bipartition, age/distance bounds, faith rules, deal-breakers, and blocked/reported exclusions).
  - Resolves multilingual religious mentions (English, Arabic, Arabizi) via `OrynCompatibilityEngine.resolveWorldviewConcept(...)`.
  - Extracted preferences remain **pending proposals** until explicitly approved by the user.
- **Private Memory & Conversation Repository (`com.example.data.ai.AiMemoryRepository`)**:
  - Persists user-approved AI memory under `users/{userId}/ai_profile/current` and conversation history under `users/{userId}/ai_conversations/{messageId}` in Cloud Firestore.
  - Protected by owner-only Firestore security rules (`request.auth.uid == userId`, Google Sign-In required) with full consent toggle, manual chip editing, memory wipe, and conversation reset.
  - **No raw audio is ever stored or transmitted to Firestore.**
- **Speech Pipeline (`com.example.data.speech`)**:
  - `OrynSpeechToTextManager`: On-device `SpeechRecognizer` supporting `Auto`, `ar-EG`, and `en-US`, partial transcripts, runtime `RECORD_AUDIO` permission, and immediate cancellation/interruption.
  - `OrynTextToSpeechManager`: Android `TextToSpeech` with Arabic/English locale switching, sentence queue pause/resume/stop, playback rate controls (`0.85x`, `1x`, `1.25x`), and automatic suppression of auto-playback when `containsSensitiveInsight == true`.
- **UI & State (`OrynViewModel` + `AiMatchmakerScreen`)**:
  - Dedicated `Matchmaker` tab (`OrynRoutes.AI_MATCHMAKER`) featuring streaming replies, voice conversation banner, inline grounded match cards with compatibility scores and Connect CTAs, approval cards, `UiState.Error` retry state, and the AI Preference Memory & Privacy sheet.
