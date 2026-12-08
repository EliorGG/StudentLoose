# StudentLoose

## Project Overview

StudentLoose is an Android app for managing student schedules and lessons. It
uses Firebase authentication and a realtime database for user accounts and
schedules, and Android alarms and notifications for schedule reminders.

## Tech Stack & Libraries

- Java, Android SDK (minimum API 30, compile and target API 35)
- Gradle 8.7 and Android Gradle Plugin 8.6, using Kotlin build scripts
- AndroidX AppCompat, Activity and ConstraintLayout; Material Components
- Firebase Authentication and Realtime Database
- JUnit for local tests; AndroidX Test and Espresso for instrumented tests

## Project Structure

- `app/src/main/java/com/example/opening/`: activities, fragments, schedule
  models, adapters, and alarm/notification services.
- `app/src/main/res/`: layouts, resources, and application assets.
- `app/src/main/AndroidManifest.xml`: application components and permissions.
- `app/src/test/` and `app/src/androidTest/`: local and instrumented tests.
- `gradle/`: dependency version catalog and Gradle wrapper.

## Setup Instructions

1. Install Android Studio, a JDK 17, and the Android SDK with API 35.
2. Open the project in Android Studio and let it sync using the Gradle wrapper.
   Android Studio normally creates `local.properties` with the local SDK path.
   If necessary, create it in the project root with an `sdk.dir` entry pointing
   to your Android SDK; in a Java properties file, escape Windows backslashes
   (for example, `sdk.dir=C:\\Android\\Sdk`). This file is machine-specific
   and must not be committed. No custom keys are currently required.
3. Create or select a Firebase project, register an Android app with package
   name `com.example.opening`, and download its `google-services.json` into
   `app/`. Enable the authentication methods you intend to use and configure
   Realtime Database with appropriate security rules. The Firebase configuration
   file is ignored; obtain it separately rather than committing it.
4. Sync and run the `app` configuration on a device or emulator running Android
   11 (API 30) or later. To run local unit tests from the project root, use
   `gradlew.bat testDebugUnitTest` on Windows or `./gradlew testDebugUnitTest`
   on macOS/Linux.
