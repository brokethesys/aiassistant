# aiassistant

Android AI assistant app (Kotlin + Jetpack Compose) with:
- Firebase Authentication
- Local chat storage (Room + Paging)
- GigaChat integration
- Chat list, chat screen, profile screen, and drawer navigation

## Setup
1. Put `google-services.json` into `app/google-services.json`.
2. Configure `local.properties`:
   - `sdk.dir=C\\:\\Users\\murat\\AppData\\Local\\Android\\Sdk`
   - `GIGACHAT_AUTH_KEY=...` (or client id/secret fallback)
3. Build and install:
   - `./gradlew :app:installDebug`
