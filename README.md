# Дневник и задачи (Desktop)

Десктопное приложение «дневник + трекер задач» с локальным шифрованием.
Kotlin + Compose Multiplatform (desktop). Архитектура local-first: данные живут
в локальной SQLite-базе, все пользовательские данные зашифрованы AES-256-GCM.

Возможности первой версии:
- дневник: создание, редактирование, удаление записей;
- задачи: добавление, отметка о выполнении, заметки, удаление;
- хранилище с паролем: Argon2id (KDF) + AES-256-GCM, мастер-ключ в памяти только
  в разблокированной сессии;
- ключ восстановления (recovery key) на случай забытого пароля, смена пароля
  без перешифрования данных;
- мягкое удаление (tombstone) — задел под будущую синхронизацию.

## Требования

- JDK 17 или новее (например, [Temurin](https://adoptium.net/));
- для сборки установщика MSI/EXE — [WiX Toolset 3.14](https://wixtoolset.org/docs/wix3/)
  (должен быть в PATH);
- Gradle качать не нужно — в проекте есть wrapper (`gradlew` / `gradlew.bat`).

## Запуск в режиме разработки

Windows:
```
gradlew.bat :app:run
```
Linux/macOS:
```
./gradlew :app:run
```

При первом запуске приложение предложит создать пароль и покажет ключ
восстановления — сохраните его, без него при забытом пароле данные
не восстановить.

## Сборка под Windows без своего компьютера (GitHub Actions)

В проекте есть готовый workflow `.github/workflows/build-windows.yml`:

1. Залейте проект в репозиторий на GitHub.
2. Поставьте тег и запушьте: `git tag v1.0.0 && git push --tags`
   (или запустите workflow вручную: вкладка Actions → Build Windows installer → Run workflow).
3. Через ~10–15 минут установщик появится в **Releases** репозитория,
   а также как артефакт в прогоне workflow.

На вашем компьютере при этом не нужен ни JDK, ни WiX — только Git.

## Сборка под Windows локально

Установщик (нужен WiX, собирать на Windows):
```
gradlew.bat :app:packageMsi
gradlew.bat :app:packageExe
```
Результат: `app\build\compose\binaries\main\msi\` / `...\exe\`

Вариант без установщика и без WiX (портативная папка с `DiaryTasks.exe`):
```
gradlew.bat :app:createDistributable
```
Результат: `app\build\compose\binaries\main\app\DiaryTasks\` — можно заархивировать
и переносить.

## Тесты

```
gradlew.bat :app:desktopTest
```
Покрыты: шифрование (roundtrip, неверный ключ, случайный nonce), Argon2id,
формат recovery key, сценарии хранилища (установка/разблокировка/смена пароля,
восстановление, ротация recovery key), репозитории.

## Где лежат данные

- Windows: `%APPDATA%\DiaryTasks\diary.db`
- Linux: `~/.local/share/diary-tasks/diary.db`
- macOS: `~/Library/Application Support/DiaryTasks/diary.db`

В базе — только зашифрованные блобы; открытыми остаются служебные метаданные
(id записей, метки времени, соли и обёрнутые ключи в `vault_meta`).

## Структура проекта

```
app/src/commonMain/sqldelight/com/diarytasks/db/   # схема SQLite (SQLDelight)
app/src/desktopMain/kotlin/com/diarytasks/
├── Main.kt                 # точка входа, окно
├── App.kt                  # машина состояний: настройка/блокировка/работа
├── crypto/                 # Crypto (Argon2id, AES-GCM), RecoveryKey, Vault
├── data/                   # модели, репозитории, фабрика БД, пути
└── ui/                     # экраны: дневник, задачи, настройки, блокировка
app/src/desktopTest/        # юнит-тесты
```

## Следующие шаги (дорожная карта)

1. Синхронизация с Яндекс Диском (REST API, папка приложения `cloud_api:disk.app_folder`,
   манифест + файлы записей, мерж по `updated_at`, tombstone'ы уже заложены в схему).
2. Автоблокировка по таймеру неактивности.
3. Поиск по записям, теги.
4. Android-версия на том же коде (добавить `androidTarget` — модель, крипто и
   логика синхронизации уже платформенно-нейтральны).
