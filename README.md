# EduMind AI — Android SaaS Platform

**Learn Smarter. Understand Better. Achieve More.**

EduMind AI is a native Android (**Kotlin + Jetpack Compose + Material Design 3**) international AI-powered education platform with complete **English (LTR)** and **Urdu (RTL)** support, Google Sign-In, Cloud Firestore persistence, and Gemini AI via **Firebase AI Logic** (App Check attested—no client-side API key required).

## Architecture Overview

- **UI Layer (`ui/`)**: Medium-tone slate design system (`#E8EDF3` background, `#26364B` sidebar, `#F2F4F7` cards, `#526D9B` primary accent, `#A18BC1` highlight, `#4C9478` success, `#D49B54` warning, `#C76D73` error). Bundled local fonts (`Inter`, `Manrope`, `Noto Nastaliq Urdu`, `Noto Sans Arabic`). Adaptive phone (`NavigationBar` + Drawer) and tablet/desktop (`#26364B` permanent sidebar) navigation.
- **Core (`core/`)**: `AppCheckHelper` (synchronous debug secret commit + release reCAPTCHA), `AuthHelper` (Jetpack Credential Manager Google Sign-In), `LanguageManager` (DataStore pre-login language persistence), `AppStrings` (complete English & Urdu string tables), `FirestoreErrorHandler` (structured JSON logging).
- **Data (`data/`)**:
  - `Models.kt`: `@Keep @IgnoreExtraProperties` Firestore models with `@DocumentId` and nullable `@ServerTimestamp`.
  - `EduMindRepository.kt`: Uses custom named Firestore database (`R.string.firestore_database_id`), `ServerTimestampBehavior.ESTIMATE`, safe `Result<T>` mutations, and rule-aligned queries.
  - `AiRepository.kt`: `Firebase.ai` using `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic split-timeout failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`). Supports streaming chat/notes/writing/PDF/past-paper solving, multimodal PDF page image analysis, and structured JSON generation for quizzes, flashcards, and roadmaps.
- **ViewModel (`viewmodel/`)**: `EduMindViewModel` keyed by authenticated user UID with two-tier Flow error unwrapping.

## Firestore Schema

See `firebase-blueprint.json` and `firestore.rules`:
- `/users/{userId}` — Student profile, onboarding state, language prefs, usage stats, `planTier` (admin-controlled after create).
- `/users/{userId}/notes/{noteId}` — Personal & AI notes.
- `/users/{userId}/conversations/{convId}` + `/messages/{msgId}` — AI Tutor chat history.
- `/users/{userId}/documents/{docId}` — PDF metadata linked to device SAF URIs + AI summaries.
- `/users/{userId}/quizzes/{quizId}` — Quiz scores and history.
- `/users/{userId}/flashcards/{cardId}` — Flashcard decks and learned status.
- `/users/{userId}/roadmaps/{roadmapId}` — Milestone learning roadmaps.
- `/users/{userId}/exams/{examId}` — Exam schedules and AI study plans.
- `/users/{userId}/tickets/{ticketId}` — Support & billing upgrade requests.
- `/past_papers/{paperId}` — User-submitted (PENDING_REVIEW) & admin-approved past papers.
- `/announcements/{announcementId}` — Admin-published bilingual announcements & FAQs.
- `/admins/{adminUid}` — Server-managed admin flags.

## Security Rules & Testing

Run local rules tests against the Firestore emulator:
```bash
firebase emulators:start --only firestore --project demo-no-project
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

## External Configuration Notes

- **PDF Storage**: PDF files stay on-device via Android Storage Access Framework (`OpenDocument`) and render locally with `PdfRenderer`. Cloud file hosting (Firebase Storage) requires enabling Storage in the Firebase Console if cross-device PDF sync is desired later.
- **Payments**: Subscription tiers (`FREE`, `PRO $9.99/mo`, `PREMIUM $19.99/mo`) are configurable example plans. No card credentials are collected in-app. Live billing requires Stripe or Google Play Billing server-side webhook verification.
