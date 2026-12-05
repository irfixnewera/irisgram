# IrisGram

Лёгкий Telegram-клиент для Android в стиле iOS Telegram. Kotlin + Compose + TDLib + Coil, без DI-фреймворков.

## Сборка через GitHub (без Android Studio)
1. Залей проект в GitHub-репозиторий.
2. Settings → Secrets and variables → Actions → добавь `TG_API_ID` и `TG_API_HASH` (my.telegram.org).
3. Actions → Build APK → Run workflow. APK — в Artifacts.

## Сборка локально
`local.properties` в корне:
```
sdk.dir=ПУТЬ_К_ANDROID_SDK
TG_API_ID=12345
TG_API_HASH=abcdef...
```
TDLib подтягивается Gradle-зависимостью (JitPack), вручную класть .so и TdApi.java не нужно.

## Структура
```
com.irisgram
├── data/          TelegramClient + репозитории (TDLib)
├── domain/        модели + интерфейсы
└── presentation/  Compose UI (theme, components, auth, chats, chat)
```
