# SYSREF

Офлайн-справочник команд системного администратора. Интерфейс на русском и английском (по языку системы) и выглядит как терминал: чёрный фон, моноширинный шрифт, зелёный и янтарный текст, строка запроса в виде `> _`.

Для работы справочника сеть не нужна: все 2079 команд лежат внутри APK. Сеть используется только для проверки обновлений (см. [Обновления](#обновления)). Нажатие на строку копирует команду в буфер обмена.

Идентификатор приложения: `com.sysref.commands`.

С версии 1.2.0 есть и десктопная версия для Windows и Linux с тем же интерфейсом, базой и избранным, см. [Десктоп (Windows/Linux)](#десктоп-windowslinux).

## Скриншоты

Список платформ. Сверху пункт "★ Избранное" со счётчиком сохранённых команд:

![Платформы SYSREF](docs/screenshots/platforms.png)

Раздел "Пакеты" для Debian/Ubuntu. Звёздочка справа добавляет команду в избранное (★ - уже в избранном, ☆ - нет):

![Пакеты Debian/Ubuntu](docs/screenshots/packages.png)

Поиск по фрагменту `nmap`. Совпадение подсвечено, точные и префиксные команды идут первыми:

![Поиск nmap](docs/screenshots/search-nmap.png)

Поиск по русскому слову `файрвол` с фильтром Debian/Ubuntu:

![Поиск файрвол](docs/screenshots/search-firewall.png)

Включён чип "★ избранное": без запроса показываются все избранные команды. Чип работает вместе с запросом и фильтром платформы:

![Избранное](docs/screenshots/search-favorites.png)

Десктопная версия (Linux): справочник со звёздочками и поиск с включённым чипом "★ избранное":

![SYSREF на Linux: пакеты](docs/screenshots/desktop-packages.png)
![SYSREF на Linux: избранное](docs/screenshots/desktop-favorites.png)

## Десктоп (Windows/Linux)

Десктопная версия собрана из того же кода, что и Android-приложение (Compose Multiplatform). Внутри та же база команд, тот же поиск, фильтры и избранное. Установщики лежат в [Releases](https://github.com/dalem-732/SYSREF/releases/latest). Внутри у каждого своя Java, поэтому отдельно ставить её не нужно. Размер 50-65 МБ.

**Windows 10/11:** скачайте `SYSREF-<версия>.msi` и запустите. Ставится для текущего пользователя, права администратора не нужны. Ярлык появится в меню "Пуск" и на рабочем столе. Установщик не подписан платным сертификатом, поэтому Windows SmartScreen может показать "Система Windows защитила ваш компьютер". Нажмите **Подробнее -> Выполнить в любом случае**. Новая версия ставится поверх старой.

**Debian/Ubuntu:**

```bash
sudo apt install ./sysref_*.deb
```

Пакет собран на Ubuntu 24.04 и ссылается на её библиотеки (`libasound2t64` и т. п.), поэтому нужна Ubuntu 24.04+, Debian 13+ или их производные. На более старых системах берите архив `.tar.gz` (ниже).

**Fedora/RHEL/openSUSE:**

```bash
sudo dnf install ./sysref-*.rpm      # Fedora, RHEL, Rocky
sudo zypper install ./sysref-*.rpm   # openSUSE
```

**Любой Linux x86_64 без установки:** распакуйте `sysref-v<версия>-linux-x64.tar.gz` и запустите `SYSREF/bin/SYSREF`.

После установки из пакета программа лежит в `/opt/sysref/` и есть в меню приложений, запуск из терминала: `/opt/sysref/bin/SYSREF`. Удаление: `sudo apt remove sysref` или `sudo dnf remove sysref`, на Windows через "Приложения".

Управление: мышь и клавиатура. **Ctrl+F** открывает поиск и ставит курсор в строку запроса. **Esc** очищает запрос, а если он пуст, возвращает на шаг назад. Щелчок по команде копирует её в буфер обмена, ☆ добавляет команду в избранное. В окне подстановки параметров **Tab** переходит к следующему полю, **Enter** в последнем поле копирует готовую строку, **Esc** закрывает окно.

Избранное хранится в файле пользователя: на Windows `%APPDATA%\SYSREF\favorites.json`, на Linux `~/.config/sysref/favorites.json` (или `$XDG_CONFIG_HOME/sysref/`). Рядом лежат `history.json` (последние запросы поиска) и `params.json` (последние значения параметров). С телефоном ничего из этого не синхронизируется.

## Возможности

- Справочник: платформа, затем раздел, затем список команд с описанием.
- Платформы: Debian/Ubuntu, RHEL/Fedora (Rocky и CentOS в том же наборе), openSUSE, Arch, команды общие для Linux, Windows cmd, PowerShell.
- У дистрибутива в списке также видны общие команды Linux: `grep` на Debian не дублируется отдельной записью.
- Разделы: пакеты, службы, файрвол, сеть, диагностика сети, пользователи, диски, LVM, файлы и каталоги, права, архивы, текст, процессы, systemd, планировщик, журналы и безопасность, оболочка, удалённый доступ, Git, Docker, Kubernetes, nginx, SELinux, система, загрузка и восстановление, задачи, реестр, AD/DNS/DHCP.
- Поиск по мере ввода. Ищет по тексту команды, описанию, названию раздела и платформы. Регистр не важен, `ё` совпадает с `е`, фрагмент ищется и внутри слова.
- Сначала идут точное совпадение команды, затем команда с таким началом, затем совпадение в отдельном слове команды, затем вхождение в команду, и только потом описание, раздел и платформа.
- Чипы фильтра: все, linux, deb, rhel, suse, arch, cmd, ps. Чип дистрибутива оставляет и его собственные команды, и общие для Linux.
- Опасные команды (форматирование, стирание разделов, удаление без подтверждения, сброс правил файрвола, отключение SELinux, `git reset --hard`, `git push --force`, `kubectl delete` и т. п.) помечены красной меткой "[!] опасная команда", а строка после копирования начинается с "скопировано, осторожно". Перед запуском такой команды проверьте аргументы.
- Нажатие копирует команду. Снизу появляется строка "скопировано". На Android 13 и новее система дополнительно показывает свою плашку буфера.
- Подстановка параметров. Параметры в командах записаны в угловых скобках (`ssh <пользователь>@<хост>`) и подсвечены голубым. Если у команды есть параметры, нажатие открывает окно с полем для каждого из них и строкой результата, которая обновляется по мере ввода. "[ копировать ]" копирует готовую строку, пустые поля остаются как `<имя>`. "[ как есть ]" копирует команду без подстановки. Последнее значение каждого параметра запоминается: в следующий раз `<хост>` уже заполнен. Команды без параметров копируются сразу, как раньше.
- Примеры. У 150 самых ходовых команд есть 301 пример с пояснением: Debian, RHEL, openSUSE, Arch, общие команды Linux (файлы, сеть, диагностика, systemd, git, Docker, Kubernetes, nginx), cmd и PowerShell (сеть, службы, AD). Строка "▸ примеры (N)" под командой раскрывает список. Пример копируется нажатием, параметры в нём тоже подставляются через окно. Опасные примеры отмечены красным `$` и после копирования дают "скопировано, осторожно". Флаг у примера свой: безопасный пример к опасной команде не помечается.
- История поиска. Под пустой строкой поиска видны последние 10 запросов. Нажатие повторяет запрос, × убирает его из истории, "[ очистить историю ]" стирает всё. Запрос сохраняется, когда вы нажимаете Enter (кнопку поиска на клавиатуре) или копируете либо добавляете в избранное команду из результатов. Одинаковые запросы с разным регистром или ё/е не дублируются.
- Избранное: звёздочка ☆ справа от команды добавляет её в избранное, повторное нажатие убирает. Чип "★ избранное" в поиске оставляет только избранные команды и работает вместе с запросом и чипом платформы; без запроса он показывает всё избранное. На главном экране есть пункт "★ Избранное". Список хранится только на устройстве (SharedPreferences, там же история поиска и значения параметров), ключ записи - `платформа/раздел/команда`, поэтому избранное не сбивается при изменении порядка команд в базе.

## Сколько команд

Всего **2079**.

| Платформа | Код в JSON | Записей |
| --- | --- | --- |
| Debian/Ubuntu | `debian` | 115 |
| RHEL/Fedora | `rhel` | 87 |
| openSUSE | `suse` | 69 |
| Arch | `arch` | 39 |
| Общие для Linux | `linux` | 991 |
| Termux (Android) | `termux` | 77 |
| Windows cmd | `cmd` | 362 |
| PowerShell | `ps` | 339 |

В карточке Debian/Ubuntu приложение показывает больше, чем 115: к дистрибутиву добавляются 991 общие команды. То же для RHEL, openSUSE и Arch.

## Стек

- Kotlin 2.4, Jetpack Compose / Compose Multiplatform 1.13, Material 3
- Модули: `shared` (Kotlin Multiplatform: Android + JVM desktop), `app` (Android), `desktop` (Windows/Linux)
- kotlinx.serialization для чтения базы, Compose Multiplatform Resources для базы, шрифта и строк интерфейса
- Android Gradle Plugin 9.5 (модуль `shared` подключает Android через `com.android.kotlin.multiplatform.library`), Gradle 9.9
- Версии плагинов и библиотек собраны в каталоге `gradle/libs.versions.toml`
- `minSdk` 24, `targetSdk` 36 (требование Google Play с 31 августа 2026), `compileSdk` 37.1 (его требуют библиотеки Compose 1.13)
- Байткод Java/Kotlin: 17
- JDK для сборки: 17 или 21
- Шрифт JetBrains Mono (лицензия OFL, текст в `third_party/jetbrains-mono/`)

## Структура

```text
shared/                             общий код Android и десктопа (Kotlin Multiplatform)
    src/commonMain/composeResources/files/commands.json   база команд
    src/commonMain/composeResources/font/                 JetBrains Mono
    src/commonMain/composeResources/values/strings.xml    строки интерфейса на английском (по умолчанию)
    src/commonMain/composeResources/values-ru/strings.xml строки интерфейса на русском
    src/commonMain/kotlin/com/sysref/commands/
        Model.kt                    платформы, разделы, ранжирование поиска
        Favorites.kt                избранное: фильтр и интерфейс хранилища
        Placeholders.kt             параметры <имя>: поиск, подстановка, запоминание значений
        History.kt                  история поиска и интерфейс её хранилища
        CommandRepository.kt        чтение commands.json
        ui/SysRefApp.kt             корневой экран: загрузка базы, состояние, копирование, избранное
        ui/Screen.kt                режимы экрана и проверка параметров запуска
        ui/BrowsePanes.kt           справочник: платформы, разделы, команды
        ui/SearchPane.kt            поиск, строка запроса, чипы фильтра
        ui/Components.kt            общие элементы: шапка, строка команды, звёздочка, метка опасной команды
        ui/Highlight.kt             подсветка совпадений и параметров
        ui/ParamsDialog.kt          окно подстановки параметров перед копированием
        ui/Labels.kt                строки названий платформ, разделов и чипа "все"
        ui/Clip.kt                  запись команды в буфер обмена (Android и десктоп)
        ui/Theme.kt                 цвета терминала и шрифт
        ui/Platform.kt              системная "назад" и горячие клавиши
    src/androidMain/                избранное и история в SharedPreferences, BackHandler
    src/desktopMain/                избранное, история и параметры в JSON-файлах пользователя
    src/commonTest/, src/desktopTest/   unit-тесты
app/                                Android-приложение (MainActivity, манифест, значок, подпись)
desktop/                            окно, Ctrl+F/Esc, упаковка MSI/DEB/RPM, значки
tools/entries_linux.py              исходные записи Linux
tools/entries_windows.py            исходные записи Windows
tools/entries_termux.py             исходные записи Termux (Android)
tools/examples.py                   примеры к командам
tools/build_commands.py             сборка JSON, проверка дублей, список опасных команд
gradle/libs.versions.toml           версии плагинов и библиотек
.github/workflows/ci.yml            проверки на каждый PR и push в main
.github/workflows/release.yml       сборка APK и десктопных пакетов по тегу v*
docs/screenshots/                   снимки экрана для README
fastlane/metadata/android/          тексты, значок и снимки для F-Droid
docs/fdroid-metadata.yml            черновик метаданных fdroiddata, в сборку не входит
docs/fdroid-inclusion.md            как повторить подготовку к F-Droid
```

Приложение не обращается к Python. Скрипт нужен только чтобы править базу и заново собрать JSON.

Формат `commands.json`:

```json
{
  "version": 1,
  "commands": [
    {
      "command": "apt update",
      "description": "Обновить списки пакетов из настроенных репозиториев.",
      "platform": "debian",
      "category": "packages"
    },
    {
      "command": "rm -rf <каталог>",
      "description": "Удалить каталог без вопросов. Вернуть содержимое штатной командой нельзя.",
      "platform": "linux",
      "category": "files",
      "danger": true
    }
  ]
}
```

`danger` необязателен. Он есть только у опасных команд, по умолчанию `false`.

`examples` тоже необязателен: список примеров `{"command": "...", "description": "..."}`, у опасного примера ещё `"danger": true`. Например:

```json
{
  "command": "find <каталог> -name '<шаблон>'",
  "description": "Найти файлы по маске имени.",
  "platform": "linux",
  "category": "files",
  "examples": [
    {"command": "find /etc -name '*.conf'", "description": "Все .conf в /etc и подкаталогах."},
    {"command": "find . -name '*.log' -mtime +7 -delete", "description": "Удалить .log старше 7 дней.", "danger": true}
  ]
}
```

`platform`: `debian`, `rhel`, `suse`, `arch`, `linux`, `cmd`, `ps`.

`category`: `packages`, `services`, `firewall`, `network`, `nettools`, `users`, `disks`, `lvm`, `files`, `perms`, `archive`, `text`, `process`, `systemd`, `cron`, `logs`, `shell`, `remote`, `git`, `docker`, `system`, `boot`, `tasks`, `registry`, `ad`.

Русские названия платформ и разделов заданы в `Model.kt`, не в JSON. Параметры вроде `<пакет>` остаются частью строки команды. Имя параметра начинается с буквы, внутри допустимы буквы, цифры, `_`, `.`, `-`, `\` и пробелы: `<архив.tar.gz>`, `<ДОМЕН\группа>`. Перенаправления вроде `</dev/null 2>` параметрами не считаются. Одинаковые имена в одной команде заполняются одним значением.

## Языки интерфейса

Строки интерфейса лежат в `shared/src/commonMain/composeResources/values/strings.xml` (английский, используется по умолчанию) и `values-ru/strings.xml` (русский). Язык выбирается по языку системы: при русском языке интерфейс русский, при любом другом - английский. На десктопе язык берётся из настроек ОС или из `-Duser.language=ru|en`.

Числа со словами (`база: 5 команд`, `3 matches`) сделаны через `plurals`: для русского нужны формы `one`, `few`, `many`, `other`, для английского `one` и `other`. Тест `LocalizationTest` проверяет, что у обоих языков одинаковые ключи и плейсхолдеры, а у каждой платформы и раздела есть название.

Чтобы добавить язык, создайте `values-<код>/strings.xml` с теми же ключами.

## Как править команды

1. Добавьте или измените пару "команда, описание" в `tools/entries_linux.py` или `tools/entries_windows.py`.
2. Платформа и раздел должны быть из списков выше. Скрипт иначе остановится.
3. Соберите JSON:

```bash
python3 tools/build_commands.py
```

Скрипт пишет `shared/src/commonMain/composeResources/files/commands.json`, не пускает пустые поля и одинаковые тройки платформа + раздел + команда. Общая команда Linux с тем же текстом, что и у дистрибутива, в выдаче дистрибутива остаётся один раз.

Примеры лежат в `tools/examples.py`: ключ - пара (платформа, команда) существующей записи, значение - список пар (пример, пояснение) или троек с `DANGER` для опасных примеров. Скрипт останавливается, если команды с таким ключом нет, примеров больше пяти, пример повторяет саму команду или другой пример, пояснение не заканчивается точкой или в строке есть незакрытый параметр вроде `<файл`.

Опасные команды перечислены в `DANGEROUS` в `tools/build_commands.py` парами (платформа, команда). Скрипт ставит им `"danger": true` и останавливается, если команда из списка пропала из базы.

Проверить, что JSON совпадает с Python-исходниками, ничего не записывая (так делает CI):

```bash
python3 tools/build_commands.py --check
```

JSON руками не правят: CI сверяет его с генератором, а следующий запуск генератора перезапишет ручную правку.

Тройка платформа + раздел + команда - ключ избранного. Если поменять команду или её раздел, у пользователей эта запись выпадет из избранного.

Флаги в описаниях должны быть настоящими. Если утилита не входит в минимальную установку, это лучше прямо сказать в описании.

## Сборка

Нужны JDK 17 или 21 и Android SDK: платформа Android 37 и Build-Tools 36.0.0 (версия по умолчанию для AGP 9.5). Переменная `ANDROID_HOME` указывает на SDK. Android Studio сама создаёт `local.properties` с `sdk.dir`. Этот файл в git не входит.

### Android Studio

Откройте каталог проекта. Дождитесь синхронизации Gradle. Конфигурация запуска - `app`. Сборка debug: **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**. Готовый файл:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Нужна Android Studio, которая понимает Android Gradle Plugin 9.5.

### Командная строка

```bash
export ANDROID_HOME="$HOME/Android/Sdk"   # или путь к вашему SDK
./gradlew :app:assembleGithubDebug     # debug с обновлением из приложения (GitHub)
./gradlew :app:assembleFdroidDebug     # debug без обновления (F-Droid)
./gradlew :app:assembleGithubRelease   # release для GitHub Releases (подпись из KEYSTORE_FILE)
./gradlew :app:assembleFdroidRelease   # release для F-Droid
./gradlew :shared:desktopTest :shared:testAndroidHostTest   # unit-тесты общего кода
./gradlew :app:lintGithubDebug :app:lintFdroidDebug        # Android lint
```

Android-модуль собирается в двух вариантах (product flavors): `github` — APK для GitHub Releases с проверкой
обновлений, `fdroid` — без неё. APK лежат в `app/build/outputs/apk/<github|fdroid>/<debug|release>/`. У обоих
вариантов один `applicationId` (`com.sysref.commands`), но подписи разные (GitHub Releases и F-Droid), поэтому
перейти с одного на другой можно только через удаление приложения.

Десктоп (нужен JDK 17+ с `jpackage`, например Temurin):

```bash
./gradlew :desktop:run                 # запустить окно
./gradlew :desktop:packageDeb          # Linux .deb (нужен fakeroot)
./gradlew :desktop:packageRpm          # Linux .rpm (нужен rpmbuild, пакет rpm)
./gradlew :desktop:packageMsi          # Windows .msi, только на Windows (WiX скачивается сам)
./gradlew :desktop:createDistributable # папка с программой без установщика
```

Готовые пакеты лежат в `desktop/build/compose/binaries/main/`. Установщик собирается только под ту ОС, на которой запущена сборка. В релизах их собирает GitHub Actions: Linux на `ubuntu-latest`, MSI на `windows-latest`.

На Windows те же задачи запускает `gradlew.bat`.

`assembleDebug` подписывает APK отладочным ключом. Его можно ставить на телефон.

`assembleRelease` собирает **неподписанный** APK, если не задана переменная `KEYSTORE_FILE`. Минификация выключена. Так собирает F-Droid: своих ключей у него нет, подпись ставит сам. Файл:

```text
app/build/outputs/apk/release/app-release-unsigned.apk
```

Его нельзя поставить, пока он не подписан. Своя подпись включается только вместе с переменными окружения. Те же имена использует `.github/workflows/release.yml`:

- `KEYSTORE_FILE` - путь к хранилищу `.jks` или `.keystore`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

```bash
export KEYSTORE_FILE=/абсолютный/путь/release.jks
export KEYSTORE_PASSWORD=...
export KEY_ALIAS=...
export KEY_PASSWORD=...
./gradlew assembleRelease
```

Без `KEYSTORE_FILE` блок `signingConfig` не создаётся. Пароли и файл хранилища в репозиторий не кладите: `*.jks`, `*.keystore` и `keystore.properties` уже в `.gitignore`.

Обёртка Gradle уже в репозитории: `gradlew`, `gradlew.bat`, `gradle/wrapper/`. Отдельно ставить Gradle не нужно.

### Версия

Версия задаётся в одном месте: `versionCode` и `versionName` в `app/build.gradle.kts`. Десктоп берёт `packageVersion` из того же `versionName`, а `fdroid checkupdates` читает эти строки из того же файла. Для выпуска поднимите обе строки, добавьте `fastlane/metadata/android/{ru,en-US}/changelogs/<versionCode>.txt` и поставьте тег `v<versionName>`.

`upgradeUuid` в `desktop/build.gradle.kts` менять нельзя: по нему Windows обновляет установленный SYSREF поверх старой версии.

### CI

`.github/workflows/ci.yml` запускается на каждый pull request и push в `main`. Он сверяет `commands.json` с генератором (`build_commands.py --check`), проверяет Gradle Wrapper, запускает unit-тесты, Android lint, debug-сборку APK и десктопную сборку без установщика. Права у workflow только на чтение.

`.github/workflows/release.yml` запускается на теги `v*` и вручную. Он собирает подписанный APK, DEB, RPM, tar.gz и MSI. Право на запись (`contents: write`) есть только у шага публикации релиза. Если секрет `KEYSTORE_BASE64` пуст, сборка APK останавливается с понятной ошибкой. Все actions закреплены по SHA коммита.

## Обновления

С версии 1.7.0 при запуске приложение проверяет последний релиз (`api.github.com/repos/dalem-732/SYSREF/releases/latest`;
по сети — не чаще раза в 6 часов, между проверками используется сохранённый ответ). Если версия новее установленной,
появляется окно с описанием изменений и кнопками «Обновить» / «Позже».

- Android: «Обновить» скачивает APK во внутреннюю папку приложения (с прогрессом) и открывает системный запрос установки.
  На Android 8+ при первом обновлении нужно разрешить SYSREF «Установку неизвестных приложений» — приложение откроет
  этот экран, после возврата установка продолжится. Для этого у варианта `github` есть разрешения `INTERNET` и `REQUEST_INSTALL_PACKAGES`.
- **Сборка для F-Droid (вариант `fdroid`) обновление не содержит**: она не проверяет релизы и не показывает окно,
  в её манифесте нет `INTERNET`, `REQUEST_INSTALL_PACKAGES` и FileProvider для обновлений. Обновляет приложение сам F-Droid.
- Windows: скачивается `.msi` и запускается `msiexec /i`.
- Linux: по `/etc/os-release` выбирается `.rpm` (openSUSE, Fedora, RHEL…) или `.deb` (Debian, Ubuntu…); установка идёт через
  `pkexec zypper|dnf|apt-get` (системный запрос пароля), без `pkexec` — через `xdg-open` (центр приложений).
- Если подходящего файла в релизе нет (macOS, tar.gz-установка), открывается страница релиза.
- Проверка работает только в установленной десктопной сборке (jpackage задаёт `jpackage.app-version`); при запуске из Gradle её нет.

Загрузки лежат в `filesDir/updates` (Android) и `<папка настроек>/updates` (десктоп).

## Установка APK

Файл для установки вручную - `app-debug.apk` (или подписанный release).

На телефоне разрешите установку из этого источника:

1. Откройте APK в "Файлах" или передайте его через `adb install -r app-debug.apk`.
2. Если система спросит разрешение, зайдите в настройки приложения, из которого ставите файл (файловый менеджер или браузер), и включите "Установку неизвестных приложений".
3. Подтвердите установку. Иконка на рабочем столе - **SYSREF**.

Обновление поверх старой сборки с той же подписью сохраняет обычную установку. Смена ключа подписи потребует сначала удалить приложение.

## Ограничения

- Описания короткие. Это карточка команды, а не страница руководства.
- Часть программ не стоит в минимальной системе: nmap, tcpdump, smartctl, fail2ban, Docker, Flatpak. В тексте это отмечено там, где без пакета команду не вызвать.
- Командлеты Active Directory, DNS и DHCP есть на контроллере домена или на машине с RSAT, не на домашней Windows.
- `wmic` устарел и в новых сборках Windows 11 удалён. Рядом есть те же сведения через CIM и PowerShell.
- Синтаксис `nc` зависит от сборки netcat. Для проверки порта в базе указан `ncat` из пакета nmap.
- Поиск - это подстрока, а не исправление опечаток.
- Release без переменной `KEYSTORE_FILE` не подписан и на телефон не ставится.
- Десктопные установщики не подписаны: на Windows возможно предупреждение SmartScreen. `.deb` рассчитан на Ubuntu 24.04+/Debian 13+, для старых систем есть `.tar.gz`. Сборок для macOS и ARM нет.
- Интерфейс только тёмный. Языки интерфейса: русский и английский. Описания команд в базе только на русском, при английском интерфейсе они остаются русскими.

## F-Droid

F-Droid собирает только Android-модуль `app` (`subdir: app`). Модули `shared` и `desktop` ему не мешают, все зависимости берутся из Google Maven и Maven Central. С версии 1.7.0 у Android-модуля два варианта сборки, и F-Droid должен собирать вариант без обновления:
в метаданных fdroiddata у новых сборок нужно указать `gradle: [fdroid]` (задача `assembleFdroidRelease`).
Если оставить `gradle: [yes]`, `assembleRelease` соберёт оба APK, включая вариант `github` с обновлением.
Сборка без `KEYSTORE_FILE` остаётся неподписанной: F-Droid собирает её сам и подписывает своим ключом. Тексты, значок и снимки карточки лежат в `fastlane/metadata/android/` (`ru` и `en-US`).

Черновик метаданных для репозитория [fdroiddata](https://gitlab.com/fdroid/fdroiddata) - `docs/fdroid-metadata.yml`. В сборку приложения он не входит. В fdroiddata его кладут как `metadata/com.sysref.commands.yml`. В нём строки `Builds` для опубликованных тегов `v1.0.0`-`v1.3.0`, новые теги `fdroid checkupdates` добавит сам (`AutoUpdateMode: Version`, `UpdateCheckMode: Tags`). Зависимости только из Google Maven и Maven Central, без сервисов Google, трекеров и разрешений. Как повторить подготовку: [docs/fdroid-inclusion.md](docs/fdroid-inclusion.md).

## Лицензия

Код и тексты команд - [MIT](LICENSE).

Шрифт JetBrains Mono распространяется по лицензии SIL Open Font License 1.1 (OFL). Текст лицензии и авторы: `third_party/jetbrains-mono/`.
