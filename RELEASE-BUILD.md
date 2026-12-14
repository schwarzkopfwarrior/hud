# Сборка HUD Light — подписанный APK

Проект собирается как release APK для Android 8.0+ (`minSdk 26`) с `compileSdk 36` и `targetSdk 36` (Android 16). Gradle Plugin 8.13.0, Gradle 8.13, JDK 17.

## Подпись

Release-сборка подписывается постоянным ключом. Настроены подписи APK v1, v2 и v3. Не меняйте и не теряйте ключ: Android не позволит установить обновление поверх прежней версии, если оно подписано другим сертификатом.

Файл `HUD-Light-signing-key.jks` и пароль к нему передаются отдельно от исходников. Не добавляйте их в Git, не загружайте в публичный репозиторий и не отправляйте третьим лицам. Сделайте резервную копию ключа в надёжном месте.

## Сборка через GitHub Actions

1. Создайте **приватный** GitHub-репозиторий и загрузите в него содержимое этого архива.
2. Откройте `Settings → Secrets and variables → Actions` и создайте четыре Repository secrets:
   - `HUDLIGHT_KEYSTORE_BASE64` — содержимое JKS-файла, закодированное в Base64 одной строкой.
   - `HUDLIGHT_KEYSTORE_PASSWORD` — пароль хранилища из файла с данными подписи.
   - `HUDLIGHT_KEY_ALIAS` — `hudlight`.
   - `HUDLIGHT_KEY_PASSWORD` — пароль ключа из файла с данными подписи.
3. Для Windows PowerShell Base64 можно получить командой:

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("HUD-Light-signing-key.jks")) | Set-Clipboard
   ```

   Для Linux:

   ```bash
   base64 -w 0 HUD-Light-signing-key.jks
   ```

4. Откройте вкладку `Actions`, выберите `Build signed release APK` и нажмите `Run workflow`.
5. После успешного выполнения скачайте артефакт `HudLight-signed-release`. Внутри будет APK, SHA-256 и отчёт `apksigner` о проверке подписи.

Workflow устанавливает Android SDK 36, собирает release-вариант и проверяет подпись перед публикацией артефакта. Если секреты подписи не заданы или не совпадают, сборка завершится ошибкой.

## Локальная сборка

Для локальной сборки нужны JDK 17, Android SDK Platform 36, Build Tools 36.0.0, Gradle 8.13 и переменные окружения `HUDLIGHT_STORE_FILE`, `HUDLIGHT_STORE_PASSWORD`, `HUDLIGHT_KEY_ALIAS`, `HUDLIGHT_KEY_PASSWORD`. Затем выполните:

```bash
gradle :app:assembleRelease
```

Не публикуйте файл ключа или пароли вместе с исходным кодом.

## Ограничения проверки

Исходники приложения — прототип. Изменения конфигурации и workflow подготовлены, но в среде создания архива нет Android SDK/Gradle и сетевого доступа для их установки, поэтому реальная компиляция, проверка APK и тест на физическом HUD здесь не выполнялись. Успешная сборка в Actions подтвердит компиляцию и криптографическую подпись, но не заменит проверку BLE-протокола на конкретной модели HUD.
