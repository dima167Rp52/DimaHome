# DimaHome

Android app for managing a Yandex smart home.

## Current status
- Initial Android project structure
- Basic dark home screen
- GitHub Actions APK build
- Yandex OAuth and Smart Home API integration are next

## Build
Pushes to `main` trigger the Android APK workflow. Download the APK from the workflow run's Artifacts section.

## Security
Do not put a Yandex account password, OAuth client secret, or long-lived access token in the Android source code or commit them to Git. The app will use the supported OAuth authorization flow.
