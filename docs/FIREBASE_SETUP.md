# Firebase setup

This guide lists the manual Firebase Console work required before the app can connect to a real project. Never paste passwords, private keys or App Check debug tokens into chat or public issues.

## 1. Register the Android app
1. Open Firebase Console and create or select the EduMindAI project.
2. Add an Android app.
3. Enter the exact package/application ID: `com.hinaarshad.edumindai`.
4. Download `google-services.json` and place it at `app/google-services.json`.
5. Keep private project configuration out of public commits. Never commit service-account credentials.

## 2. Authentication
1. In Authentication, enable Google as a sign-in provider.
2. Configure the project support email.
3. Add SHA-1 and SHA-256 fingerprints for the debug certificate and production upload certificate.
4. Download a fresh `google-services.json` after changing OAuth configuration.
5. Test sign-in, cancellation, sign-out and account switching on a physical device.

## 3. Cloud Firestore
1. Create the Firestore database in the required region and choose the correct database ID.
2. The current code expects database ID `ai-studio-android-eduminda-314d9a49-3028-4c2e-9fd4-6f0f4fbcdd78`. Create that named database in the Firebase project, or change both Android resource `firestore_database_id` and the database entry in `firebase.json` to the database ID you actually created.
3. Review `firestore.rules` and `firebase-blueprint.json`.
4. Deploy rules only to the intended Firebase project and database.
5. Run emulator rule tests before production deployment. From the repository root, install the Node test dependencies with `npm install --no-audit --no-fund`, then run `npm run test:firestore`.

**Important:** A database ID mismatch can make the app read from a different database or fail to connect. Do not deploy rules until the project and database have been verified.

## 4. Firebase AI Logic
1. Enable Firebase AI Logic for the project.
2. Confirm the selected Gemini models are supported for the project, region and current SDK.
3. Configure App Check before enforcing requests.
4. Test normal responses, streaming, quota exhaustion, model unavailability and fallback behavior.
5. Do not add a Gemini API key to the Android client. The app is designed to use Firebase AI Logic.

Model identifiers and capabilities can change. Verify them in Firebase documentation and the Firebase Console before release.

## 5. App Check
- Debug: use the Firebase App Check debug provider only for development devices. Register debug tokens in the Firebase Console and never publish them.
- Production: configure a supported production attestation provider for Android and verify it on real devices.
- Current code uses a reCAPTCHA provider and a site-key resource for release builds. Confirm that this provider is supported and correctly configured for this Firebase project and Android app. If switching providers, update dependencies and initialization code together.
- Enable enforcement only after valid tokens are observed for all required Firebase products.

## 6. Admin provisioning

Admin privileges are now based only on a document at `/admins/{firebaseAuthUid}`. The Android client and Firestore rules do not allow users to create or edit these documents. Provision the admin document through the Firebase Console or a trusted Admin SDK process after verifying the account UID. Never use a client app to grant admin access.

## 7. Release checks
- Verify Firebase project ID, Android app registration and database ID.
- Verify Google OAuth configuration and signing SHA fingerprints.
- Verify Firestore rules and emulator test results.
- Verify App Check debug and release behavior.
- Verify AI model availability, quotas and billing/usage limits.
- Verify privacy disclosures and data deletion behavior.

Firebase quotas and free-tier eligibility vary by product, region and usage. Check current pricing and limits in Firebase Console before enabling services.