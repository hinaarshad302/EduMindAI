# EduMind AI

**A bilingual AI study companion for Android — Learn smarter. Understand better. Achieve more.**

EduMind AI is a native Android learning application built with Kotlin, Jetpack Compose and Material 3. It is designed to help students study in English or Urdu through AI-assisted tutoring and personal study tools.

> **Project status:** Active development. Firebase project configuration, provider setup, device testing and production signing must be completed before a public release. A successful CI build is not a substitute for end-to-end testing.

## Highlights

- Native Android application using Kotlin and Jetpack Compose.
- English and Urdu interface support, including right-to-left layouts.
- Google Sign-In through Android Credential Manager and Firebase Authentication.
- Cloud Firestore data layer for student profiles and study content.
- Gemini-powered learning features through Firebase AI Logic.
- AI tutor, notes, quizzes, flashcards, roadmaps, PDF library and past-paper workflows.
- Material 3 design system with bundled Inter, Manrope and Urdu font resources.

Feature availability depends on Firebase configuration, provider availability, quotas and the current app build.

## Technology

| Area | Technology |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Android build | Gradle, Android Gradle Plugin |
| Authentication | Firebase Authentication, Credential Manager |
| Database | Cloud Firestore |
| Generative AI | Firebase AI Logic (Gemini) |
| App integrity | Firebase App Check |
| Local preferences | DataStore |
| Testing | JUnit, Robolectric, AndroidX test |

## Repository layout

```text
app/
  src/main/
    java/com/example/
      core/       # Authentication, language and App Check helpers
      data/       # Models and Firebase/AI repositories
      ui/         # Compose screens, components and theme
      viewmodel/  # UI state and app actions
    res/          # Fonts, icons, images and Android resources
  src/test/       # Local JVM/Robolectric tests
  src/androidTest/# Instrumented Android tests
.github/workflows/ # Android CI and build artifacts
firestore.rules    # Firestore authorization and validation rules
firestore.test.js  # Firestore emulator security-rule tests
firebase.json      # Firebase CLI and emulator configuration
firebase-blueprint.json # Expected Firestore data model
```

## Requirements

- Android Studio with a compatible Android SDK (compile SDK 37).
- JDK 17 for the current CI toolchain.
- A Firebase project with the Android app registered using this exact application ID:

```text
com.hinaarshad.edumindai
```

- Firebase Authentication (Google provider), Cloud Firestore and Firebase AI Logic configured.
- App Check configured for the app's debug and production environments.

## Getting started

1. Clone the repository and open it in Android Studio.
2. Confirm the Gradle and Android SDK versions requested by the project.
3. Register an Android app in Firebase with application ID `com.hinaarshad.edumindai`.
4. Download the matching `google-services.json` and place it at `app/google-services.json`. Do not commit production secrets or signing keys.
5. Configure Google Sign-In OAuth credentials and register the SHA fingerprints for the signing certificate used by each build.
6. Configure the Firestore database and deploy `firestore.rules` to the database ID expected by the app. Review the database ID before deployment.
7. Configure Firebase App Check for debug and release builds, then test on a physical device.

See [Firebase setup](docs/FIREBASE_SETUP.md) for the configuration checklist.

## Build and test

The GitHub Actions workflow runs Firestore emulator security-rule tests, Android unit tests and lint, then builds debug/release APK and AAB artifacts when all checks pass.

Run Firestore security-rule tests locally from the repository root with `npm install --no-audit --no-fund` followed by `npm run test:firestore`.

From Android Studio, use the Gradle tasks:

- `testDebugUnitTest`
- `lintDebug`
- `assembleDebug`
- `assembleRelease`
- `bundleRelease`

The repository currently uses a CI-managed Gradle installation. If you build locally from a terminal, use a compatible Gradle installation or configure the Gradle wrapper in Android Studio.

## Security notes

- Never commit `.env`, `google-services.json` from a private environment, upload keystores, passwords, OAuth client secrets or App Check debug tokens.
- Keep Firestore rules restrictive. A client-side admin screen is not an authorization boundary; admin privileges must be granted through a trusted process.
- Do not place a Gemini API key in the Android app. Firebase AI Logic with App Check is the intended client integration.
- Do not treat a local PDF content URI as cloud storage. The current PDF metadata model references files stored on the device.
- Review [SECURITY.md](SECURITY.md) before reporting a vulnerability.

## Release readiness

A release is not production-ready until all of the following are complete:

- Firebase app registration matches the application ID.
- Google Sign-In works with the final signing certificate.
- Firestore rules are deployed to the intended database and emulator tests pass.
- App Check is enforced only after valid debug and production providers are verified.
- AI requests, quotas, error states and fallback behavior are tested.
- The app is tested on supported physical Android devices and screen sizes.
- A production upload key is configured securely and the signed AAB is verified.
- Privacy policy, data-safety disclosures, store listing and support contact are ready.

See [Release checklist](docs/RELEASE_CHECKLIST.md).

## License

No open-source license has been added yet. Until a license is published, all rights are reserved by the copyright holder.