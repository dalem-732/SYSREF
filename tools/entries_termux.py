"""Команды Termux (Android). Пометка «Требуется …» — нужно отдельное приложение-дополнение Termux."""

API = "Требуется приложение Termux:API и пакет termux-api."


def register(add, many):
    many("termux", "packages", [
        ("pkg update", "Обновить списки пакетов из настроенных репозиториев Termux."),
        ("pkg upgrade", "Обновить списки пакетов и поставить обновления всех установленных пакетов (pkg сам вызывает apt update)."),
        ("pkg install <пакет>", "Установить пакет и его зависимости; перед установкой pkg обновляет списки пакетов."),
        ("pkg uninstall <пакет>", "Удалить пакет."),
        ("pkg reinstall <пакет>", "Поставить установленный пакет заново."),
        ("pkg search <строка>", "Найти пакеты по имени или описанию."),
        ("pkg show <пакет>", "Показать версию, зависимости и описание пакета."),
        ("pkg list-installed", "Список установленных пакетов."),
        ("pkg list-all", "Список всех пакетов, доступных в репозиториях."),
        ("pkg files <пакет>", "Показать файлы, установленные пакетом."),
        ("pkg clean", "Удалить все скачанные .deb из кэша пакетов."),
        ("pkg autoclean", "Удалить из кэша устаревшие .deb."),
        ("pkg --check-mirror update", "Заново проверить доступность зеркал и обновить списки пакетов."),
        ("apt update", "Обновить индексы пакетов напрямую через apt (в Termux apt работает так же, как в Debian)."),
        ("apt install <пакет>", "Установить пакет напрямую через apt."),
        ("termux-change-repo", "Выбрать группу зеркал репозиториев Termux в интерактивном меню."),
        ("pkg install git", "Установить git в Termux."),
        ("pkg install python", "Установить Python 3 и pip в Termux."),
        ("pkg install nodejs", "Установить Node.js и npm в Termux."),
        ("pkg install x11-repo", "Подключить репозиторий графических пакетов Termux (нужен для Termux:X11 и рабочих столов)."),
    ])
    many("termux", "files", [
        ("termux-setup-storage", "Запросить доступ к памяти устройства и создать ссылки на неё в ~/storage."),
        ("ls ~/storage", "Показать ссылки на хранилище: shared, downloads, dcim, pictures, music, movies, external-1."),
        ("ls ~/storage/shared", "Корень общей памяти устройства (внутреннее хранилище)."),
        ("ls ~/storage/downloads", "Стандартная папка загрузок устройства."),
        ("ls ~/storage/dcim", "Стандартная папка фото и видео с камеры."),
        ("cp <файл> ~/storage/downloads/", "Скопировать файл из Termux в папку загрузок, чтобы его видели другие приложения."),
    ])
    many("termux", "system", [
        ("termux-info", "Сведения о Termux и системе (версия приложения, Android, архитектура, репозитории); полезно при обращении за помощью. Если установлен пакет termux-api, копирует вывод в буфер обмена (отключается --no-set-clipboard)."),
        ("termux-reload-settings", "Перечитать настройки после правки ~/.termux/termux.properties, colors.properties или font.ttf."),
        ("termux-fix-shebang <файлы>", "Переписать строку #! в скриптах под пути Termux (/data/data/com.termux/files/usr/bin/…)."),
        ("termux-backup <файл.tar.gz>", "Сохранить каталог установки $PREFIX в tar-архив (сжатие по расширению файла). Домашний каталог не сохраняется."),
        ("termux-restore <файл.tar.gz>", "Восстановить $PREFIX из архива termux-backup. Файлы в $PREFIX, которых нет в архиве, удаляются."),
        ("termux-reset", "После подтверждения стереть каталог установки $PREFIX (пакеты, настройки в $PREFIX). Домашний каталог и общая память не трогаются."),
        ("termux-wake-lock", "Запретить процессору засыпать (wake lock Termux), чтобы фоновые задачи продолжали работать."),
        ("termux-wake-unlock", "Снять wake lock и разрешить процессору засыпать."),
        ("nano ~/.termux/termux.properties", "Открыть файл настроек Termux, где задаётся extra-keys — ряд дополнительных клавиш над клавиатурой. После правки выполнить termux-reload-settings."),
    ])
    many("termux", "system", [
        ("termux-battery-status", f"Состояние батареи в JSON: заряд, статус, температура. {API}"),
        ("termux-clipboard-get", f"Вывести текст из системного буфера обмена Android. {API}"),
        ("termux-clipboard-set <текст>", f"Записать текст в системный буфер обмена Android; без аргумента читает stdin. {API}"),
        ("termux-notification --title <заголовок> --content <текст>", f"Показать уведомление Android. {API}"),
        ("termux-toast <текст>", f"Показать всплывающее сообщение (Toast). {API}"),
        ("termux-location", f"Координаты устройства в JSON (по умолчанию GPS, один запрос). {API}"),
        ("termux-sms-list", f"Список SMS в JSON; нужны разрешение на SMS и оболочка bash. {API}"),
        ("termux-camera-photo <файл.jpg>", f"Сделать снимок и сохранить его в JPEG. {API}"),
        ("termux-vibrate", f"Вибрация устройства на 1 секунду (длительность задаётся -d в миллисекундах). {API}"),
        ("termux-torch on", f"Включить фонарик (вспышку); выключить — termux-torch off. {API}"),
        ("termux-share <файл>", f"Открыть системное меню «Поделиться» для файла или текста из stdin. {API}"),
        ("termux-dialog <виджет>", f"Диалог ввода: text, confirm, checkbox, radio, spinner, sheet, counter, date, time, speech. {API}"),
        ("termux-tts-speak <текст>", f"Озвучить текст системным синтезатором речи (TTS). {API}"),
        ("termux-volume", f"Показать уровни громкости потоков (alarm, music, notification, ring, system, call). {API}"),
        ("termux-job-scheduler --script <скрипт>", f"Запланировать запуск скрипта через системный планировщик Android; периодичность — --period-ms (минимум 15 минут). {API}"),
    ])
    many("termux", "network", [
        ("termux-wifi-connectioninfo", f"Сведения о текущем подключении Wi-Fi в JSON. {API}"),
    ])
    many("termux", "files", [
        ("termux-open <файл>", "Открыть файл во внешнем приложении Android (по умолчанию для просмотра)."),
        ("termux-open-url <url>", "Открыть ссылку в браузере или другом приложении."),
    ])
    many("termux", "docker", [
        ("pkg install proot-distro", "Установить proot-distro — запуск дистрибутивов Linux внутри Termux через proot."),
        ("proot-distro search <строка>", "Найти образы на Docker Hub."),
        ("proot-distro install <образ>", "Установить контейнер из образа, например ubuntu:24.04."),
        ("proot-distro login <контейнер>", "Запустить оболочку внутри установленного контейнера (по умолчанию от root)."),
        ("proot-distro list", "Список установленных контейнеров."),
        ("proot-distro remove <контейнер>", "Удалить контейнер вместе со всеми его данными."),
        ("proot-distro reset <контейнер>", "Переустановить контейнер с нуля из его образа; данные внутри контейнера теряются."),
    ])
    many("termux", "services", [
        ("pkg install termux-services", "Установить управление службами через runit; демон служб стартует при следующем запуске оболочки."),
        ("sv up <служба>", "Запустить службу (например, sshd)."),
        ("sv down <служба>", "Остановить службу."),
        ("sv status <служба>", "Показать состояние службы."),
        ("sv-enable <служба>", "Включить автозапуск службы и запустить её."),
        ("sv-disable <служба>", "Выключить автозапуск службы."),
    ])
    many("termux", "remote", [
        ("pkg install openssh", "Установить клиент и сервер OpenSSH в Termux."),
        ("sshd", "Запустить SSH-сервер Termux. По умолчанию он слушает порт 8022."),
        ("pkill sshd", "Остановить SSH-сервер."),
        ("ssh -p 8022 <пользователь>@<телефон>", "Подключиться с компьютера к SSH-серверу Termux на телефоне (одна сеть Wi-Fi)."),
        ("whoami", "Имя текущего пользователя Termux (вида u0_a123); оно нужно для входа по SSH."),
    ])
    many("termux", "users", [
        ("passwd", "Задать пароль пользователя Termux — он нужен для входа по SSH по паролю."),
    ])
    many("termux", "boot", [
        ("mkdir -p ~/.termux/boot", "Создать папку, скрипты из которой выполняет дополнение Termux:Boot при загрузке устройства. Требуется приложение Termux:Boot."),
        ("nano ~/.termux/boot/start-sshd", "Создать скрипт автозапуска при загрузке (например, termux-wake-lock и sshd); сделать его исполняемым через chmod +x. Требуется приложение Termux:Boot."),
    ])
    many("termux", "system", [
        ("pkg install termux-x11-nightly", "Установить пакет-компаньон Termux:X11 из x11-repo. Требуется приложение Termux:X11 (APK с GitHub-релизов termux-x11)."),
        ("termux-x11 :1 -xstartup \"dbus-launch --exit-with-session xfce4-session\"", "Запустить X-сервер Termux:X11 на дисплее :1 и рабочий стол XFCE. Требуется приложение Termux:X11."),
        ("export DISPLAY=:1", "Направить графические программы на X-сервер Termux:X11. Требуется приложение Termux:X11."),
    ])
