# SYSREF и F-Droid

Состояние на 8 декабря 2026 (версия 1.8.2, `versionCode` 12). Заявка в [fdroiddata](https://gitlab.com/fdroid/fdroiddata) пока не подана: политика F-Droid ждёт не менее 3 месяцев публичной разработки (репозиторий создан 23.11.2026, значит заявка возможна с конца февраля 2027).

Идентификатор приложения: `com.sysref.commands`. Корень Gradle — корень репозитория, модуль `app`, поэтому в метаданных `subdir: app`.

## Что лежит в репозитории

| Файл | Назначение |
|---|---|
| `docs/fdroid-metadata.yml` | итоговый рецепт для `metadata/com.sysref.commands.yml` в fdroiddata: 1.8.2, `versionCode` 12, полный хеш коммита тега `v1.8.2`, воспроизводимая сборка (`Binaries` + `AllowedAPKSigningKeys`). Проверен `fdroid lint`, `rewritemeta`, `checkupdates`, `scanner` и `fdroid build -l` со сверкой с опубликованным `.apk.bin` |
| `fastlane/metadata/android/{ru,en-US}/` | название, описания, значок, снимки, changelog по `versionCode`. F-Droid читает их из коммита сборки |

Файл `metadata/<applicationId>.yml` в этом репозитории не создают.

## Варианты сборки

- `github`: проверка обновлений, `INTERNET`, `REQUEST_INSTALL_PACKAGES`, FileProvider установщика. Релизы GitHub.
- `fdroid`: без обновления и без сетевых разрешений. `FlavorUpdaterSupport.create()` возвращает `null`, пункт «Проверить обновления» не показывается. В собранном APK нет `INTERNET`, `REQUEST_INSTALL_PACKAGES` и провайдера установщика; единственное `uses-permission` — служебное `com.sysref.commands.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` от AndroidX.

F-Droid собирает `gradle: [fdroid]`, то есть `assembleFdroidRelease`. Анти-функций (`AntiFeatures`) нет: сети нет, трекеров и несвободных библиотек нет, шрифт JetBrains Mono под OFL.

## Требования, которые уже выполнены

1. Подпись в `app/build.gradle.kts` создаётся только при заданной `KEYSTORE_FILE`. Без неё release неподписанный, F-Droid подписывает сам. Открывающая `{` стоит на одной строке с `signingConfigs`, присваивание `signingConfig` отдельной строкой: сканер F-Droid вырезает именно такие строки.
2. `versionCode` и `versionName` в `defaultConfig` литералами. `UpdateCheckMode: Tags` читает их регулярными выражениями.
3. `gradle/wrapper/gradle-wrapper.jar` совпадает с официальным 9.9.3 (в CI работает `gradle/actions/wrapper-validation`). F-Droid всё равно удаляет wrapper и берёт Gradle из своего журнала прозрачности, версия 9.9.3 там есть.
4. Предсобранных бинарников нет. Шрифты `.ttf` и `gradle-wrapper.jar` сканер пропускает.
5. Fastlane: `title.txt` до 50 символов, `short_description.txt` до 80, `full_description.txt` до 4000, `changelogs/<versionCode>.txt` до 500 байт (проверяйте для русского: кириллица — 2 байта), `images/icon.png` 512×512, снимки в `images/phoneScreenshots/`.

## Проверка перед заявкой

Нужны fdroidserver, JDK 17 и Android SDK. Установка:

```bash
python3 -m venv /tmp/fdroid-venv && /tmp/fdroid-venv/bin/pip install fdroidserver
# gradlew-fdroid в pip-пакете нет: https://gitlab.com/fdroid/gradlew-fdroid, файл gradlew.py
cp gradlew.py /tmp/fdroid-venv/lib/python3.13/site-packages/gradlew-fdroid && chmod +x /tmp/fdroid-venv/lib/python3.13/site-packages/gradlew-fdroid
```

Каталог-имитация fdroiddata: `metadata/com.sysref.commands.yml`, `config.yml` (`sdk_path`, `java_paths: {17: <JDK>}`), `config/categories.yml` из fdroiddata (без строк `icon:`, иначе lint ищет файлы значков). Затем:

```bash
fdroid readmeta
fdroid lint com.sysref.commands          # ничего не выводит
fdroid rewritemeta com.sysref.commands   # файл не должен измениться
fdroid checkupdates --allow-dirty com.sysref.commands
fdroid scanner com.sysref.commands       # 0 problems found
fdroid build -v -l com.sysref.commands   # success
```

Воспроизводимость: `fdroid build -l` скачивает `sysref-v1.8.2-fdroid.apk.bin` из релиза и сверяет его со своей сборкой (apksigcopier): «successfully verified», подписант разрешён. Кроме того, неподписанный `assembleFdroidRelease` одинаков побайтно при двух сборках, в разных каталогах и в сборке F-Droid.

## Воспроизводимая сборка (`Binaries`)

Выбрана воспроизводимая сборка с ключом проекта (F-Droid подписывает своим ключом, если её не включить, и включить позже нельзя). `release.yml` собирает ещё и `assembleFdroidRelease` тем же ключом и кладёт в релиз `sysref-<тег>-fdroid.apk.bin`. Расширение `.apk.bin` выбрано намеренно: встроенное обновление уже выпущенных github-сборок берёт первый `*.apk` из релиза и не должно подхватить сборку без обновления. Отпечаток сертификата проекта (SHA-256): `4b46f42df07f4b42adc14186b5a87a660c116e8b8f9368607ca33722920a7a29`.

Ключ тот же, поэтому APK из GitHub и из F-Droid подписаны одинаково, но у них разные варианты: поверх fdroid-сборки github-сборка с обновлением встаёт без удаления, и наоборот.

## Следующий выпуск

1. В `defaultConfig` увеличить `versionCode`, записать `versionName` литералом.
2. Добавить `changelogs/<versionCode>.txt` в `ru` и `en-US`. Текст должен быть верен для сборки F-Droid: не пишите про обновление из GitHub.
3. Обновить снимки, если изменился интерфейс.
4. PR, слияние в `main`, тег `v<versionName>`, пуш тега.
5. Релиз обязан содержать `sysref-<тег>-fdroid.apk.bin`: без него сверка `Binaries` в F-Droid не пройдёт. После включения в fdroiddata при `AutoUpdateMode: Version` новый тег подхватит `fdroid checkupdates`; если нет, обновите `Builds`, `CurrentVersion`, `CurrentVersionCode` и полный хеш коммита.

Не поднимайте `versionName`, оставляя прежний `versionCode`: F-Droid публикует код версии.
