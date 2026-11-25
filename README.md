# Oryn — Faith-Aware, Privacy-First Dating App (Android Kotlin MVP)

Oryn is a warm, editorial, privacy-conscious, faith-aware dating application built with Kotlin and Jetpack Compose. Oryn **suggests compatible matches** based on shared interests, faith and branch/madhhab alignment, relationship intentions, proximity, age fit, and profile completeness.

## Product & Brand Summary
- **Tone:** Warm, optimistic, trustworthy, and non-discriminatory.
- **Brand Tokens:** Peach (`#F7D9BE`), Ivory (`#FFF7EE`), Golden Orange (`#FF9A00`), Amber (`#F77F00`), Deep Orange (`#D9480F`), Burgundy (`#6A0D12`), Espresso Text (`#2B1009`), Muted Brown (`#7A5544`), Button Brown (`#6F331D`).
- **Typography:** Editorial serif display headers (`Playfair Display`) paired with geometric sans-serif body & controls (`Plus Jakarta Sans`), bundled locally in `app/src/main/res/font/`.

## Architecture (Phased Delivery)
Feature-first Clean Architecture + MVVM with Kotlin Coroutines/Flow, `StateFlow<UiState<T>>`, type-safe Navigation Compose, Hilt/factory DI, Firebase (`Auth`, `Firestore`, `Storage`, `AI Logic`), Mapbox Geocoding/Static Maps, Android `SpeechRecognizer` + `TextToSpeech`, CameraX selfie framing, and WorkManager quiet hours.

- **Phase 1 (Complete):** Project setup, Gradle version catalog, `AndroidManifest.xml`, custom adaptive launcher icon & vector assets, `core/theme/*`, `core/util/*`, `shared/components/*`, and `README.md` skeleton.
- **Phase 2:** DI modules, Navigation Compose `@Serializable` route graph, auth & recovery screens, CameraX verification workflow.
- **Phase 3:** Manual multi-step onboarding (faith/branch/madhhab, lifestyle, photo story grid, preferences) + Oryn AI conversational onboarding (`Firebase.ai` + `VoiceService`).
- **Phase 4:** Profile repository + hardened `firestore.rules`, `firestore.indexes.json`, `storage.rules`.
- **Phase 5:** Mapbox location discovery, geohash proximity queries, deterministic matching engine (`MatchEngine`), and match celebration.
- **Phase 6:** Real-time Firestore chat, Android Photo Picker image attachments, AI icebreakers, report/block moderation.
- **Phase 7:** Privacy-first gamification (`gamification/{uid}`), settings & WorkManager quiet hours, JVM & Compose UI tests, final verification.

## Setup & Credentials
1. **Secrets Configuration:** Enter `MAPBOX_ACCESS_TOKEN` in the **Secrets panel in AI Studio** (mapped via `.env` / `.env.example` using the Secrets Gradle Plugin into `BuildConfig.MAPBOX_ACCESS_TOKEN`). Never commit secrets or `local.properties`.
2. **Firebase:** Configured via `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` (Firebase AI Logic, Auth, Firestore).
3. **Build:** Verified using `compile_applet` / `gradle assembleDebug` (JDK 17, `minSdk = 26`, `targetSdk = 35`).

## Assumptions & Environment Notes
1. **Secondary Stitch URL:** `https://stitch.google.com/projects/6474638074072739938` could not be loaded directly in this offline/headless build environment; all Phase 1–7 screens are ported directly from the attached Stitch design composite image (`/public/assets/aistudio/Untitled_fa270a51.png`) paired with this specification.
2. **Namespace & Incremental Migration:** `app/build.gradle.kts` retains `namespace = "com.example"` and `applicationId = "com.aistudio.oryn.kpmxqz"` so existing `google-services.json`, OAuth SHA-1 bindings, and generated `R`/`BuildConfig` remain intact while new feature modules under `com.oryn.app.*` are wired in across Phases 1–7 without breaking intermediate builds.
3. **Secrets Management (`.env` vs `local.properties`):** Per build-container policy, `local.properties` is not created or modified (`ANDROID_SDK_ROOT` is pre-configured by the environment). Credentials are injected via `.env` / `.env.example` through the Secrets Gradle Plugin.
4. **Photo Selection Policy:** Per Google Play Developer Program policy, broad storage permissions (`READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE`) are omitted from `AndroidManifest.xml` in favor of the zero-permission Android Photo Picker (`ActivityResultContracts.PickVisualMedia`).
5. **Authentication & Verification Rules:** Firebase `signInAnonymously()` and password-credential sign-in are disabled per zero-trust project guardrails; primary authentication uses Google Sign-In (`CredentialManager`) and Firebase `PhoneAuthProvider` (with graceful fallback notices if SMS provider `17006` is not yet enabled in Firebase Console). `verificationStatus` transitions to `verified` only via server/admin-side authority—clients never self-write `verified`.
6. **Mapbox SDK Artifacts:** Mapbox native SDK v11 Maven coordinates require a private `MAPBOX_DOWNLOADS_TOKEN` (`sk.*`) for Gradle dependency download; therefore, `libs.versions.toml` keeps the native Maven artifact commented and Phase 5 uses Mapbox Geocoding + Static Maps REST APIs (requiring only public `BuildConfig.MAPBOX_ACCESS_TOKEN`) rendered inside an interactive Compose map canvas wrapper so builds always succeed cleanly.
7. **SDK Alignment:** `compileSdk = 36` is retained for `androidx.core:core-ktx:1.18.0` and `activity-compose:1.10.1` compatibility while `minSdk = 26` and `targetSdk = 35` match the project target.
