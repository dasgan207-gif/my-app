# Superhub Manager 0.1

Android-приложение (Java) для управления сервером Superhub через Pterodactyl Client API.

## Сборка APK
Нужно: JDK 21, Android SDK (Platform 34, Build-Tools 34.0.0), интернет при первой сборке.

1. Распакуйте архив в путь без кириллицы и пробелов.
2. Укажите SDK: создайте файл `local.properties` рядом с `settings.gradle`:
   - Windows: `sdk.dir=C\:\\Users\\ИМЯ\\AppData\\Local\\Android\\Sdk`
   - Linux: `sdk.dir=/home/ИМЯ/Android/Sdk`
   - macOS: `sdk.dir=/Users/ИМЯ/Library/Android/sdk`
   (или откройте проект в Android Studio — файл создастся сам).
3. В консоли в папке проекта:
   - Windows: `gradlew.bat assembleDebug`
   - Linux/macOS: `chmod +x gradlew && ./gradlew assembleDebug`
4. APK: `app/build/outputs/apk/debug/app-debug.apk`

Если SDK жалуется на лицензии: `sdkmanager --licenses`.

## Первый запуск
1. Продолжить → вкладка «Регистрация».
2. API-ключ: панель → Account → API Credentials.
3. Server ID: 8 символов в адресе `.../server/XXXXXXXX`.

## Что есть
- Управление: статус, CPU/RAM/диск (каждые 5 сек), Start/Restart/Stop/Kill.
- Консоль: WebSocket, команды, журнал за 72 часа.
- Права: ваши разрешения, саб-пользователи, OP/deop и LuckPerms.
- Настройки: API, общие (имя, SFTP, переустановка), запуск и Java, бэкапы,
  порты, базы данных, расписания, файлы, журнал действий, приложение.

## Ограничения
- Лог пишется только пока открыт главный экран. Фоновой службы нет;
  при подключении панель отдаёт лишь недавнюю часть истории.
- Профили и пароли локальные (на устройстве), это не аккаунт на сервере.
- Загрузки файлов на сервер нет (используйте SFTP); редактор — до 200 КБ.
- Разделы, запрещённые хостингом или вашими правами, покажут экран «Доступ запрещён».
