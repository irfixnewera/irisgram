irisgram/
├─ settings.gradle.kts, build.gradle.kts, gradle.properties, gradle/libs.versions.toml
├─ .github/workflows/build.yml      сборка APK в GitHub Actions
└─ app/src/main/java/com/irisgram/
   ├─ IrisApp / AppContainer        ручной DI
   ├─ MainActivity
   ├─ domain/      Models, Repositories (интерфейсы)
   ├─ data/        TelegramClient (TDLib), Auth/Chat/Message репозитории, Mappers
   └─ presentation/
      ├─ theme/       цвета и типографика iOS
      ├─ components/  Avatar, GlassTopBar + GlassBackdrop (blur), SearchField, кнопки, поля
      ├─ auth/        вход: номер -> код -> пароль
      ├─ chats/       список чатов + поиск
      └─ chat/        переписка: пузыри, разделители дат, поле ввода
