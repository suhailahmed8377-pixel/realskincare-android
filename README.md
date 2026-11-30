# RealSkinCare Android

Official Android application (Kotlin + Jetpack Compose) for **RealSkinCare India** (`realskincare.in`), backed by Firebase Authentication (Email/Password) and Cloud Firestore.

## Features
- **Email/Password Authentication**: Sign in, create account, password reset email, and email verification status.
- **Skin Profile**: Syncs display name, skin type (`Normal`, `Dry`, `Oily`, `Combination`, `Sensitive`), and climate (`Humid Coastal`, `Dry Heat`, `Hard Water`, `Moderate`) in `/users/{uid}`.
- **Daily AM/PM Routine Tracker**: Create, toggle, and delete Morning/Evening skincare steps synced live with `/users/{uid}/routines/{routineId}`.
- **Indian Skincare Guides**: Evidence-based skincare guides linked to [realskincare.in](https://realskincare.in/).

## Download APK
- **Direct Download**: [https://realskincare-android.web.app](https://realskincare-android.web.app)
- **GitHub Releases**: [Releases](https://github.com/suhailahmed8377-pixel/realskincare-android/releases)

## Building from Source
1. Ensure Android Studio / JDK 17+ and Android SDK (`compileSdk = 37`) are installed.
2. Add your `app/google-services.json` from Firebase project `realskincare-in`.
3. Run unit tests and debug APK build:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
4. Deploy Firebase Auth and Firestore security rules:
   ```bash
   npx -y firebase-tools@latest deploy --only auth,firestore
   ```
