# Security Policy

## Supported versions
Security fixes are applied to the active development branch. No production release is currently declared.

## Reporting a vulnerability
Do not publish exploit details, personal data, access tokens or credentials in a public issue. Contact the repository owner privately through GitHub private vulnerability reporting, if enabled, or another verified private channel.

Include a concise description, affected feature, safe reproduction steps, impact and suggested mitigation.

## Security requirements
- Never commit service-account JSON, OAuth client secrets, signing keystores, passwords, local .env files or App Check debug tokens.
- Treat google-services.json as project configuration, not as a substitute for backend security.
- Grant admin access only through a trusted, audited process. Client-side UI visibility is not authorization.
- Validate Firestore rules with the emulator before deployment.
- Configure App Check separately for debug and production. Do not enforce it until valid attestation is verified.
- Do not embed privileged server credentials or a raw Gemini API key in the Android application.
- Review data collection, retention, deletion and privacy disclosures before publishing.

## Before production
Review Firestore rules, Firebase Authentication providers, App Check enforcement, OAuth SHA fingerprints, Play signing, exported Android components, backup policy and privacy policy. Test ordinary and separately provisioned administrator accounts.