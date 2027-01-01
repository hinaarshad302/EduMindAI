# EduMindAI release checklist

A green CI run proves only that configured automated checks passed. It does not prove that Firebase services or the app work end to end.

## Project configuration
- [ ] Confirm application ID is `com.hinaarshad.edumindai`.
- [ ] Increment versionCode for every Play Store upload.
- [ ] Confirm target SDK and Play policy requirements at release time.
- [ ] Confirm production Firebase project, Android app and Firestore database ID.
- [ ] Confirm production google-services.json is configured safely.
- [ ] Confirm no secrets, debug tokens or private signing material are tracked by Git.

## Backend and identity
- [ ] Google Sign-In works with the production signing certificate.
- [ ] Sign-out and account switching clear the correct credential state.
- [ ] Firestore rules are deployed to the correct database.
- [ ] Emulator security-rule tests pass, including unauthorized access tests.
- [ ] Admin access is provisioned through a trusted process and tested separately.
- [ ] App Check is validated and enforcement enabled only after verification.
- [ ] AI model IDs, quotas, fallback and error handling are verified.

## App quality
- [ ] Test onboarding, profile editing, language switching and RTL layout.
- [ ] Test notes, conversations, quizzes, flashcards and roadmaps.
- [ ] Test PDF selection, permission persistence and large documents.
- [ ] Test offline/poor-network behavior and loading/error/empty states.
- [ ] Test accessibility, font scaling, small phones and tablets.
- [ ] Test app restore/backup behavior and account data isolation.
- [ ] Review logs to ensure personal data and tokens are not exposed.

## Store submission
- [ ] Create and securely back up the upload keystore.
- [ ] Store signing secrets only in an approved secret manager / GitHub Actions secrets.
- [ ] Build and verify a signed release AAB.
- [ ] Test the signed build through an internal Play testing track.
- [ ] Prepare privacy policy, data safety form, content rating and store assets.
- [ ] Confirm support contact, version notes and incident contact.
- [ ] Obtain explicit release approval before merging or publishing.