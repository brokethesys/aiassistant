# Avito AI Assistant (Android, Kotlin, Compose)

Приложение реализует AI-ассистента с авторизацией через Firebase и чатом на основе GigaChat.

## Что реализовано

- Экран входа/регистрации (Firebase Auth, E-mail/пароль)
- Автологин через `FirebaseAuth.getCurrentUser()`
- Обработка ошибок Firebase и сети через Snackbar
- Список чатов с локальным хранением (Room)
- Пагинация списка чатов (Paging 3)
- Поиск по названию чатов
- FAB для создания нового чата
- Экран чата:
  - история сообщений
  - отправка запроса в GigaChat
  - индикатор генерации
  - retry при ошибке
  - share ответа ассистента через Android Share Sheet
- Экран профиля:
  - имя, email, телефон
  - фото (выбор из галереи + загрузка в Firebase Storage)
  - переключение темы
  - выход из аккаунта
  - отображение количества использованных токенов
- NavigationDrawer:
  - поиск по чатам
  - новый чат
  - изображения (заглушка)
  - главная / список чатов
  - профиль



## Настройка GigaChat

Добавьте значения в `local.properties`:

```properties
GIGACHAT_AUTH_KEY=your_authorization_key
# Optional fallback if AUTH_KEY is empty
GIGACHAT_CLIENT_ID=your_client_id
GIGACHAT_CLIENT_SECRET=your_client_secret
# Опционально (по умолчанию уже заданы в BuildConfig)
GIGACHAT_AUTH_URL=https://ngw.devices.sberbank.ru:9443/api/v2/oauth
GIGACHAT_API_URL=https://gigachat.devices.sberbank.ru/api/v1/
GIGACHAT_SCOPE=GIGACHAT_API_PERS
```

## Как получить токен GigaChat (в приложении это делается автоматически)

1. Сформировать Basic авторизацию: `Base64(client_id:client_secret)`.
2. Выполнить POST на OAuth endpoint (`/api/v2/oauth`) с `scope`.
3. Из ответа взять `access_token`.
4. Использовать `Bearer access_token` для `/api/v1/chat/completions`.

## Запуск

1. Откройте проект в Android Studio.
2. Дождитесь sync Gradle.
3. Убедитесь, что `google-services.json` и ключи GigaChat заданы.
4. Запустите на эмуляторе/устройстве.

