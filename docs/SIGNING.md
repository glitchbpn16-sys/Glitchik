# Подпись релизного APK — постоянным ключом

Чтобы пользователи могли ставить обновления **поверх** предыдущей версии,
все релизные APK должны подписываться **одним и тем же** ключом. Ключ хранится
только в GitHub Secrets репозитория и никогда не попадает в git.

## Шаг 1. Создай keystore локально (один раз в жизни)

Нужен JDK (или Android Studio). В терминале:

```bash
keytool -genkeypair -v \
  -keystore glitchik-release.jks \
  -alias glitchik \
  -keyalg RSA -keysize 2048 -validity 10000
```

Команда спросит пароли и данные владельца. **Запиши и сохрани пароли** —
без них восстановить ключ нельзя, а пользователи не смогут обновиться.

Положи файл `glitchik-release.jks` в надёжное место (менеджер паролей /
шифрованный архив). В репозиторий его класть нельзя.

## Шаг 2. Закодируй keystore в Base64

Linux/macOS:

```bash
base64 -w 0 glitchik-release.jks > glitchik-release.jks.b64
```

Windows (PowerShell):

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("glitchik-release.jks")) |
  Set-Content -NoNewline glitchik-release.jks.b64
```

## Шаг 3. Добавь четыре секрета в GitHub

Репозиторий → **Settings → Secrets and variables → Actions → New repository secret**:

| Имя секрета | Значение |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | содержимое `.b64` файла одной строкой |
| `ANDROID_KEYSTORE_PASSWORD` | пароль от keystore |
| `ANDROID_KEY_ALIAS` | алиас ключа (например `glitchik`) |
| `ANDROID_KEY_PASSWORD` | пароль ключа (часто совпадает с паролем keystore) |

## Шаг 4. Проверь

Запусти workflow **Android APK** вручную (Actions → Run workflow) или отправь
тег `v*`. В логе шага «Prepare release keystore» должно быть
`Release signing keystore decoded...`, а APK соберётся задачей `assembleRelease`.

## Что будет, если секретов нет

CI честно собирает **debug**-APK и пишет предупреждение в лог. Такой APK
ставится «с нуля», но поверх версии, подписанной другим ключом, Android
установить его не даст (потребуется удалить приложение и потерять данные).
Именно поэтому для публичных релизов нужен постоянный ключ из шагов выше.

## Как выпускать релиз с APK в Releases

```bash
git tag v0.21.0
git push origin v0.21.0
```

Workflow соберёт APK, прогонит тесты и сам создаст GitHub Release с файлом
`Glitchik.apk`. Либо: Actions → Android APK → Run workflow → отметь
`publish_release` и укажи `release_tag`.
