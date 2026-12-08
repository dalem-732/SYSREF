"""Usage examples for the most used commands.

Key: (platform, command) of an existing entry. Value: list of (example command, description)
or (example command, description, DANGER) for destructive examples.
Examples use the same placeholder syntax as commands: <name>.
"""

DANGER = "danger"

EXAMPLES = {
    # ---------- Debian/Ubuntu ----------
    ("debian", "apt install <пакет>"): [
        ("apt install -y nginx", "Поставить nginx без вопроса о подтверждении, удобно в скриптах."),
        ("apt install --no-install-recommends curl", "Поставить curl без рекомендуемых пакетов."),
        ("apt install ./<файл.deb>", "Поставить локальный .deb и докачать его зависимости из репозиториев. Путь с ./ обязателен."),
    ],
    ("debian", "apt search <строка>"): [
        ("apt search --names-only '^python3-requests'", "Искать только по имени пакета, строка - регулярное выражение."),
    ],
    ("debian", "apt-mark hold <пакет>"): [
        ("apt-mark hold linux-image-amd64", "Зафиксировать метапакет ядра Debian: apt upgrade не будет его трогать."),
        ("apt-mark hold docker-ce docker-ce-cli", "Удержать сразу несколько пакетов от обновления."),
    ],
    ("debian", "dpkg -l"): [
        ("dpkg -l | grep nginx", "Проверить, установлен ли nginx и какой версии. Строка на ii - пакет установлен."),
        ("dpkg -l | awk '/^rc/ {print $2}'", "Пакеты, удалённые без purge: от них остались только конфиги."),
    ],
    ("debian", "dpkg -S <файл>"): [
        ("dpkg -S /usr/bin/dig", "Узнать, какой пакет поставил файл /usr/bin/dig."),
    ],
    ("debian", "ufw allow from 10.0.0.5 to any port 22 proto tcp"): [
        ("ufw allow from 192.168.1.0/24 to any port 3306 proto tcp", "Открыть MySQL только для локальной подсети."),
        ("ufw limit 22/tcp", "Разрешить SSH, но ограничить частые подключения с одного адреса (защита от перебора)."),
    ],
    ("debian", "ufw status numbered"): [
        ("ufw delete 3", "Удалить правило номер 3 из списка ufw status numbered."),
    ],
    # ---------- RHEL/Fedora ----------
    ("rhel", "dnf install <пакет>"): [
        ("dnf install -y httpd mod_ssl", "Поставить Apache с модулем TLS без подтверждения."),
        ("dnf install ./<файл.rpm>", "Поставить локальный .rpm с зависимостями из репозиториев."),
        ("dnf install epel-release", "Подключить репозиторий EPEL на Rocky Linux и AlmaLinux."),
    ],
    ("rhel", "dnf provides '*/<файл>'"): [
        ("dnf provides '*/bin/dig'", "Найти пакет, в котором есть команда dig (это bind-utils)."),
        ("dnf provides '*/semanage'", "Найти пакет с утилитой semanage."),
    ],
    ("rhel", "dnf history"): [
        ("dnf history info last", "Подробности последней транзакции: что поставлено и удалено."),
        ("dnf history undo last", "Откатить последнюю транзакцию dnf."),
    ],
    ("rhel", "rpm -qf <файл>"): [
        ("rpm -qf /etc/ssh/sshd_config", "Узнать, какой пакет владеет конфигом sshd."),
        ("rpm -qf $(which curl)", "Пакет, из которого установлена команда curl."),
    ],
    ("rhel", "rpm -qa"): [
        ("rpm -qa | grep -i kernel", "Все установленные пакеты ядра."),
        ("rpm -qa --last | head", "Десять пакетов, установленных последними."),
    ],
    ("rhel", "firewall-cmd --add-port=8080/tcp --permanent"): [
        ("firewall-cmd --permanent --add-port=30000-30100/tcp", "Открыть диапазон портов навсегда. Применится после firewall-cmd --reload."),
        ("firewall-cmd --permanent --zone=internal --add-source=10.0.0.0/24", "Отнести подсеть к зоне internal."),
    ],
    ("rhel", "firewall-cmd --add-service=http --permanent"): [
        ("firewall-cmd --permanent --add-service={http,https}", "Открыть HTTP и HTTPS одной командой (раскрытие скобок bash)."),
        ("firewall-cmd --permanent --add-rich-rule='rule family=ipv4 source address=10.0.0.5 service name=ssh accept'", "Пустить SSH только с одного адреса через rich rule."),
    ],
    # ---------- openSUSE ----------
    ("suse", "zypper install <пакет>"): [
        ("zypper install -y htop", "Поставить htop без вопросов."),
        ("zypper in -t pattern devel_basis", "Поставить шаблон (набор пакетов) для сборки программ."),
        ("zypper install ./<файл.rpm>", "Поставить локальный .rpm с зависимостями."),
    ],
    ("suse", "zypper search <строка>"): [
        ("zypper se -s nginx", "Показать все доступные версии и репозитории пакета nginx."),
        ("zypper se --provides /usr/bin/dig", "Найти пакет, который содержит файл /usr/bin/dig."),
    ],
    ("suse", "zypper addrepo <url> <псевдоним>"): [
        ("zypper addrepo -f https://download.opensuse.org/repositories/devel:/tools/openSUSE_Tumbleweed/devel:tools.repo", "Добавить репозиторий из .repo-файла с автообновлением (-f)."),
        ("zypper addrepo -p 90 <url> <псевдоним>", "Добавить репозиторий с приоритетом 90 (меньше число - выше приоритет, по умолчанию 99)."),
    ],
    ("suse", "zypper addlock <пакет>"): [
        ("zypper addlock 'kernel-default'", "Запретить обновление и удаление ядра."),
    ],
    # ---------- Arch ----------
    ("arch", "pacman -S <пакет>"): [
        ("pacman -S --needed base-devel git", "Поставить пакеты, пропуская уже установленные актуальные."),
        ("pacman -Syu nginx", "Обновить систему и сразу поставить пакет. На Arch не делают -Sy без -u."),
    ],
    ("arch", "pacman -Rns <пакет>"): [
        ("pacman -Rns $(pacman -Qdtq)", "Удалить все осиротевшие зависимости вместе с конфигами.", DANGER),
    ],
    ("arch", "pacman -Qo <файл>"): [
        ("pacman -Qo /usr/bin/ss", "Узнать, какой пакет поставил ss (iproute2)."),
    ],
    # ---------- systemd ----------
    ("linux", "systemctl status <юнит>"): [
        ("systemctl status nginx", "Состояние nginx: запущен ли, PID и последние строки журнала."),
        ("systemctl status sshd --no-pager -l", "Статус sshd без пейджера и без обрезки длинных строк."),
    ],
    ("linux", "systemctl restart <юнит>"): [
        ("systemctl restart nginx && systemctl is-active nginx", "Перезапустить nginx и сразу проверить, что он поднялся."),
        ("systemctl reload-or-restart sshd", "Перечитать конфиг, если служба умеет reload, иначе перезапустить."),
    ],
    ("linux", "systemctl enable --now <юнит>"): [
        ("systemctl enable --now chronyd", "Включить автозапуск chronyd и сразу его запустить."),
        ("systemctl disable --now cups", "Обратное действие: остановить и убрать из автозапуска."),
    ],
    ("linux", "journalctl -u <юнит>"): [
        ("journalctl -u nginx --since today", "Журнал nginx за сегодня."),
        ("journalctl -u sshd -n 50 --no-pager", "Последние 50 строк журнала sshd."),
        ("journalctl -u docker -p err -b", "Только ошибки docker с момента загрузки."),
    ],
    ("linux", "journalctl -u <юнит> --since \"1 hour ago\""): [
        ("journalctl --since \"2026-12-01 09:00\" --until \"2026-12-01 10:00\"", "Весь журнал за конкретный час."),
        ("journalctl -u <юнит> --since \"10 min ago\" -o short-iso", "Журнал службы за 10 минут с датами в формате ISO."),
    ],
    # ---------- network ----------
    ("linux", "ip a"): [
        ("ip -br a", "Кратко: интерфейс, состояние и адреса одной строкой."),
        ("ip -4 a show dev eth0", "Только IPv4-адреса интерфейса eth0."),
    ],
    ("linux", "ip route"): [
        ("ip route get 8.8.8.8", "Через какой интерфейс и шлюз пойдёт пакет к 8.8.8.8."),
        ("ip route add 10.10.0.0/16 via 192.168.1.1 dev eth0", "Временный маршрут в сеть 10.10.0.0/16 через шлюз 192.168.1.1. Пропадёт после перезагрузки."),
    ],
    ("linux", "ss -tulpn"): [
        ("ss -tlnp | grep :443", "Какой процесс слушает порт 443."),
        ("ss -tlnp 'sport = :22'", "То же через фильтр ss: кто слушает порт 22."),
    ],
    ("linux", "nmcli connection modify <имя> ipv4.method manual ipv4.addresses 192.168.1.20/24 ipv4.gateway 192.168.1.1"): [
        ("nmcli con mod \"Wired connection 1\" ipv4.method manual ipv4.addresses 10.0.0.20/24 ipv4.gateway 10.0.0.1 ipv4.dns \"10.0.0.1 8.8.8.8\"", "Статический адрес, шлюз и два DNS для подключения. Затем nmcli con up с тем же именем."),
        ("nmcli con mod <имя> ipv4.method auto ipv4.addresses \"\" ipv4.gateway \"\"", "Вернуть подключение на DHCP и очистить статические настройки."),
    ],
    ("linux", "resolvectl query <имя>"): [
        ("resolvectl query ya.ru", "Разрешить имя через systemd-resolved и показать, какой интерфейс ответил."),
    ],
    # ---------- network diagnostics ----------
    ("linux", "ping -c 20 -i 0.2 <хост>"): [
        ("ping -c 4 8.8.8.8", "Четыре пакета до 8.8.8.8: есть ли связь с интернетом без участия DNS."),
        ("ping -c 3 -M do -s 1472 <хост>", "Проверить, проходит ли пакет 1500 байт без фрагментации (поиск проблем с MTU)."),
    ],
    ("linux", "dig +short -x <ip>"): [
        ("dig +short -x 8.8.8.8", "Обратная запись: какое имя у адреса 8.8.8.8."),
    ],
    ("linux", "dig +noall +answer <имя>"): [
        ("dig +short ya.ru", "Только IP-адреса имени, без лишнего вывода."),
        ("dig @1.1.1.1 example.com MX +short", "Почтовые серверы домена, спросив конкретный DNS 1.1.1.1."),
        ("dig +trace example.com", "Пройти цепочку от корневых серверов: где ломается разрешение."),
    ],
    ("linux", "curl -sS -o /dev/null -w '%{http_code}\\n' <url>"): [
        ("curl -sS -o /dev/null -w '%{http_code}\\n' https://example.com", "Только HTTP-код ответа сайта."),
    ],
    ("linux", "nc -zv <хост> <порт>"): [
        ("nc -zv 10.0.0.5 22", "Проверить, открыт ли SSH на 10.0.0.5."),
        ("nc -zv -w 2 db.local 5432", "Проверить порт PostgreSQL с тайм-аутом 2 секунды."),
    ],
    ("linux", "nmap -p- <хост>"): [
        ("nmap -p 22,80,443 192.168.1.0/24", "Проверить три порта на всей подсети."),
        ("nmap -sn 192.168.1.0/24", "Только найти живые хосты в подсети, без сканирования портов."),
        ("nmap -sV -p 22,80 <хост>", "Определить версии служб на портах 22 и 80."),
    ],
    ("linux", "mtr -T -P 443 <хост>"): [
        ("mtr -rwc 50 8.8.8.8", "Отчёт по 50 пакетам до 8.8.8.8: потери и задержки на каждом узле."),
    ],
    ("linux", "openssl s_client -connect <хост>:443 -servername <хост>"): [
        ("openssl s_client -connect example.com:443 -servername example.com -showcerts </dev/null", "Показать всю цепочку сертификатов сайта и сразу выйти."),
    ],
    ("linux", "openssl x509 -in <файл.pem> -noout -text"): [
        ("openssl x509 -in cert.pem -noout -enddate", "Только дата окончания сертификата."),
        ("openssl x509 -in cert.pem -noout -ext subjectAltName", "Для каких имён выпущен сертификат (SAN). Нужен OpenSSL 1.1.1+."),
    ],
    # ---------- users ----------
    ("linux", "usermod -aG <группа> <пользователь>"): [
        ("usermod -aG sudo ivan", "Дать ivan права sudo на Debian/Ubuntu. Без -a пользователь выпадет из остальных групп."),
        ("usermod -aG wheel ivan", "То же на RHEL, Fedora и openSUSE: группа wheel."),
        ("usermod -aG docker $USER", "Разрешить себе docker без sudo. Сработает после нового входа в систему."),
    ],
    ("linux", "useradd -m -s /bin/bash <пользователь>"): [
        ("useradd -m -s /bin/bash -c \"Иван Петров\" ivan && passwd ivan", "Создать пользователя с домашним каталогом и комментарием, затем задать пароль."),
        ("useradd -r -s /usr/sbin/nologin -d /opt/app app", "Системная учётка для службы: без входа в оболочку."),
    ],
    ("linux", "passwd <пользователь>"): [
        ("passwd -e ivan", "Сделать пароль ivan просроченным: при входе система потребует сменить его."),
        ("echo 'ivan:Temp#2026' | chpasswd", "Задать пароль без вопросов, удобно в скриптах. Пароль попадёт в историю оболочки."),
    ],
    ("linux", "chage -l <пользователь>"): [
        ("chage -l ivan", "Когда ivan менял пароль и когда он истечёт."),
    ],
    # ---------- disks ----------
    ("linux", "df -h"): [
        ("df -h /var", "Свободное место на разделе, где лежит /var."),
        ("df -hT -x tmpfs -x devtmpfs", "Только настоящие файловые системы, без tmpfs, с типом ФС."),
    ],
    ("linux", "du -sh <каталог>"): [
        ("du -sh /var/log", "Сколько занимают журналы."),
        ("du -sh /home/* 2>/dev/null | sort -rh | head", "Десять самых больших домашних каталогов."),
    ],
    ("linux", "du -h --max-depth=1 <каталог>"): [
        ("du -h --max-depth=1 /var | sort -rh | head", "Какие подкаталоги /var занимают больше всего места."),
    ],
    ("linux", "lsblk -f"): [
        ("lsblk -o NAME,SIZE,TYPE,FSTYPE,MOUNTPOINT", "Диски и разделы с размером, ФС и точкой монтирования."),
    ],
    ("linux", "mount -a"): [
        ("findmnt --verify && mount -a", "Проверить /etc/fstab и смонтировать всё. Ошибка в fstab может помешать загрузке."),
    ],
    ("linux", "lvextend -r -L +10G /dev/<vg>/<lv>"): [
        ("lvextend -r -l +100%FREE /dev/vg0/root", "Отдать логическому тому всё свободное место группы и сразу расширить ФС."),
        ("lvextend -r -L +5G /dev/mapper/vg0-var", "Увеличить /var на 5 ГБ, путь через /dev/mapper тоже работает."),
    ],
    # ---------- files ----------
    ("linux", "find <каталог> -name '<шаблон>'"): [
        ("find /etc -name '*.conf'", "Все .conf в /etc и подкаталогах."),
        ("find . -name '*.log' -mtime +7 -delete", "Удалить .log старше 7 дней. Сначала запустите без -delete и проверьте список.", DANGER),
        ("find / -xdev -name 'sshd_config' 2>/dev/null", "Искать по всему корню, не заходя в другие ФС и без ошибок доступа."),
    ],
    ("linux", "find <каталог> -size +100M"): [
        ("find / -xdev -type f -size +1G -exec ls -lh {} \\; 2>/dev/null", "Файлы больше 1 ГБ на корневой ФС с размерами."),
        ("find /var -type f -size +100M -printf '%s %p\\n' | sort -rn | head", "Самые большие файлы в /var, размер в байтах."),
    ],
    ("linux", "find <каталог> -mtime -7"): [
        ("find /etc -type f -mmin -60", "Файлы в /etc, изменённые за последний час."),
        ("find /srv -type f -newer /tmp/marker", "Файлы новее файла-метки (удобно после деплоя)."),
    ],
    ("linux", "find <каталог> -perm -4000"): [
        ("find / -xdev -perm -4000 -type f 2>/dev/null", "Все SUID-файлы системы: стоит проверять при аудите."),
    ],
    ("linux", "cp -a <источник> <назначение>"): [
        ("cp -a /etc/nginx /etc/nginx.bak", "Резервная копия каталога с правами, владельцами и датами."),
        ("cp /etc/ssh/sshd_config{,.bak}", "Быстрая копия файла рядом с суффиксом .bak (раскрытие скобок bash)."),
    ],
    ("linux", "ln -s <цель> <ссылка>"): [
        ("ln -s /etc/nginx/sites-available/site.conf /etc/nginx/sites-enabled/", "Включить сайт nginx на Debian/Ubuntu."),
        ("ln -sfn /opt/app/releases/v2 /opt/app/current", "Переключить ссылку current на новую версию (заменить существующую)."),
    ],
    ("linux", "ls -la"): [
        ("ls -lah /var/log", "Все файлы журнала с размерами в КБ и МБ."),
        ("ls -lt | head", "Десять последних изменённых файлов в каталоге."),
    ],
    # ---------- permissions ----------
    ("linux", "chmod 755 <файл>"): [
        ("chmod 600 ~/.ssh/id_ed25519", "Закрытый ключ SSH должен быть доступен только владельцу, иначе ssh его не примет."),
        ("chmod 700 ~/.ssh && chmod 644 ~/.ssh/authorized_keys", "Правильные права на каталог .ssh и authorized_keys."),
    ],
    ("linux", "chmod -R g+w <каталог>"): [
        ("find /srv/www -type d -exec chmod 755 {} + -o -type f -exec chmod 644 {} +", "Каталогам 755, файлам 644: типичные права для сайта."),
        ("chmod -R u=rwX,g=rX,o= /srv/share", "Рекурсивно: X ставит выполнение только каталогам и уже исполняемым файлам."),
    ],
    ("linux", "chown -R <пользователь>:<группа> <каталог>"): [
        ("chown -R www-data:www-data /var/www/site", "Отдать сайт пользователю nginx/apache на Debian и Ubuntu."),
        ("chown -R nginx:nginx /usr/share/nginx/html", "То же на RHEL и Fedora, там пользователь nginx."),
    ],
    ("linux", "setfacl -m u:<пользователь>:rw <файл>"): [
        ("setfacl -m u:ivan:rwx /srv/project", "Дать ivan полный доступ к каталогу, не меняя владельца и группу."),
        ("setfacl -R -m g:devops:rX /var/log/app", "Дать группе devops чтение журналов приложения рекурсивно."),
    ],
    # ---------- archives ----------
    ("linux", "tar -czf <архив.tar.gz> <каталог>"): [
        ("tar -czf etc-$(date +%F).tar.gz /etc", "Архив /etc с датой в имени, например etc-2026-12-06.tar.gz."),
        ("tar -czf backup.tar.gz -C /var/www site", "Архивировать каталог site без полного пути /var/www внутри архива."),
    ],
    ("linux", "tar -xzf <архив.tar.gz>"): [
        ("tar -xzf backup.tar.gz -C /tmp/restore", "Распаковать в указанный каталог (он должен существовать)."),
        ("tar -xzf backup.tar.gz site/index.html", "Достать из архива один файл."),
    ],
    ("linux", "rsync -avh --progress <источник>/ <назначение>/"): [
        ("rsync -avh --delete /srv/data/ /mnt/backup/data/", "Точное зеркало: удалить в копии то, чего нет в источнике. Проверяйте с -n.", DANGER),
        ("rsync -avhz -e ssh /srv/www/ user@10.0.0.5:/srv/www/", "Синхронизировать каталог на другой сервер по SSH со сжатием."),
        ("rsync -avhn --delete /srv/data/ /mnt/backup/data/", "Пробный прогон (-n): показать, что изменится, ничего не делая."),
    ],
    # ---------- text ----------
    ("linux", "grep -r --include='*.conf' '<шаблон>' <каталог>"): [
        ("grep -rn 'listen' /etc/nginx/", "Найти все директивы listen в конфигах nginx с номерами строк."),
        ("grep -rl 'old.example.com' /etc", "Только имена файлов, где встречается строка."),
    ],
    ("linux", "grep -i '<шаблон>' <файл>"): [
        ("grep -i 'error' /var/log/syslog | tail -n 20", "Последние 20 строк с ошибками без учёта регистра."),
        ("grep -v '^#' /etc/ssh/sshd_config | grep -v '^$'", "Конфиг без комментариев и пустых строк."),
        ("grep -E 'Failed|Invalid' /var/log/auth.log", "Строки с любым из двух слов (расширенный regex)."),
    ],
    ("linux", "sed -i.bak 's/старое/новое/g' <файл>"): [
        ("sed -i.bak 's/^#Port 22/Port 2222/' /etc/ssh/sshd_config", "Заменить строку и сохранить оригинал в sshd_config.bak."),
        ("sed -n '10,20p' <файл>", "Вывести только строки с 10 по 20."),
        ("sed -i '/^$/d' <файл>", "Удалить из файла пустые строки."),
    ],
    ("linux", "awk '{print $1}' <файл>"): [
        ("awk '{print $1}' /var/log/nginx/access.log | sort | uniq -c | sort -rn | head", "Десять IP с наибольшим числом запросов к nginx."),
        ("awk -F: '$3 >= 1000 {print $1}' /etc/passwd", "Обычные пользователи (UID от 1000)."),
    ],
    ("linux", "tail -f <файл>"): [
        ("tail -f /var/log/nginx/error.log", "Следить за ошибками nginx в реальном времени. Выход: Ctrl+C."),
        ("tail -n 100 -f /var/log/syslog | grep --line-buffered -i error", "Следить только за строками с error."),
    ],
    ("linux", "uniq -c"): [
        ("cut -d: -f7 /etc/passwd | sort | uniq -c", "Сколько пользователей у каждой оболочки."),
    ],
    # ---------- processes ----------
    ("linux", "ps aux"): [
        ("ps aux --sort=-%mem | head", "Десять процессов, которые больше всего едят память."),
        ("ps aux --sort=-%cpu | head", "Самые загруженные процессором процессы."),
        ("ps -ef | grep [n]ginx", "Процессы nginx. Скобки убирают из вывода сам grep."),
    ],
    ("linux", "kill <pid>"): [
        ("kill -9 1234", "Принудительно завершить процесс 1234, если обычный kill не помог."),
        ("kill -HUP $(cat /run/nginx.pid)", "Отправить nginx сигнал HUP: перечитать конфиг."),
    ],
    ("linux", "pkill -f <шаблон>"): [
        ("pkill -u ivan", "Завершить все процессы пользователя ivan."),
        ("pkill -f 'python3 app.py'", "Завершить процесс по полной командной строке."),
    ],
    ("linux", "lsof -i :22"): [
        ("lsof -i :80", "Какой процесс держит порт 80."),
        ("lsof +L1", "Удалённые, но ещё открытые файлы: из-за них df показывает занятое место."),
    ],
    # ---------- cron ----------
    ("linux", "crontab -e"): [
        ("*/5 * * * * /opt/scripts/check.sh", "Строка для crontab: запуск каждые 5 минут."),
        ("0 3 * * 1-5 /opt/scripts/backup.sh >> /var/log/backup.log 2>&1", "В 03:00 по будням, вывод и ошибки в журнал."),
        ("@reboot /opt/scripts/start.sh", "Запуск один раз после загрузки системы."),
    ],
    # ---------- remote ----------
    ("linux", "ssh <пользователь>@<хост>"): [
        ("ssh -p 2222 admin@10.0.0.5", "Подключиться на нестандартный порт 2222."),
        ("ssh -J admin@bastion.example.com admin@10.0.0.5", "Подключиться через промежуточный хост (jump host)."),
        ("ssh -L 8080:localhost:80 admin@10.0.0.5", "Пробросить порт: localhost:8080 у вас ведёт на порт 80 сервера."),
        ("ssh admin@10.0.0.5 'df -h /'", "Выполнить одну команду на сервере и вернуть вывод."),
    ],
    ("linux", "ssh-keygen -t ed25519"): [
        ("ssh-keygen -t ed25519 -C \"ivan@work\"", "Создать ключ ed25519 с комментарием, чтобы потом узнать его в authorized_keys."),
        ("ssh-keygen -R 10.0.0.5", "Удалить старый ключ хоста из known_hosts после переустановки сервера."),
    ],
    ("linux", "ssh-copy-id <пользователь>@<хост>"): [
        ("ssh-copy-id -i ~/.ssh/id_ed25519.pub admin@10.0.0.5", "Положить конкретный публичный ключ на сервер."),
    ],
    ("linux", "scp <файл> <пользователь>@<хост>:<путь>"): [
        ("scp backup.tar.gz admin@10.0.0.5:/tmp/", "Скопировать архив на сервер в /tmp."),
        ("scp admin@10.0.0.5:/var/log/syslog ./", "Забрать файл с сервера в текущий каталог."),
        ("scp -P 2222 -r ./site admin@10.0.0.5:/srv/", "Скопировать каталог на сервер с SSH на порту 2222. У scp порт задаётся заглавной -P."),
    ],
    # ---------- git ----------
    ("linux", "git log --oneline"): [
        ("git log --oneline -n 10", "Десять последних коммитов, по строке на коммит."),
        ("git log --author=\"Ivan\" --since=\"2 weeks ago\" --oneline", "Коммиты автора за две недели."),
        ("git log -p -- <файл>", "История изменений одного файла с диффами."),
    ],
    ("linux", "git commit -m '<сообщение>'"): [
        ("git commit -am 'fix: опечатка в README'", "Закоммитить все изменения отслеживаемых файлов, без git add."),
        ("git commit --amend --no-edit", "Добавить проиндексированные изменения в последний коммит, не меняя сообщение. Только до push."),
    ],
    ("linux", "git switch -c <ветка>"): [
        ("git switch -c feature/login", "Создать ветку и перейти в неё, современная форма."),
        ("git switch -c hotfix origin/release", "Создать локальную ветку от удалённой origin/release."),
    ],
    ("linux", "git stash"): [
        ("git stash push -m 'wip: форма входа'", "Спрятать изменения с подписью, чтобы потом найти в git stash list."),
        ("git stash pop", "Вернуть последние спрятанные изменения и убрать их из списка."),
        ("git stash -u", "Спрятать и неотслеживаемые файлы."),
    ],
    ("linux", "git rebase -i HEAD~3"): [
        ("git rebase -i --autosquash main", "Перебазировать ветку на main и сразу склеить коммиты fixup! с их исходными."),
        ("git rebase --abort", "Прервать неудачный rebase и вернуть ветку как было."),
    ],
    ("linux", "git reset --soft HEAD~1"): [
        ("git reset --soft HEAD~3 && git commit -m 'feat: форма входа'", "Склеить три последних коммита в один с новым сообщением."),
    ],
    ("linux", "git cherry-pick <коммит>"): [
        ("git cherry-pick a1b2c3d", "Перенести коммит a1b2c3d в текущую ветку."),
        ("git cherry-pick -x a1b2c3d", "То же, с пометкой в сообщении, откуда взят коммит."),
    ],
    ("linux", "git push -u origin <ветка>"): [
        ("git push -u origin feature/login", "Отправить новую ветку и связать её с удалённой."),
        ("git push --force-with-lease", "Безопасный force push: не затрёт чужие коммиты, которых у вас нет."),
    ],
    ("linux", "git diff"): [
        ("git diff --staged", "Изменения, уже добавленные в индекс."),
        ("git diff main..feature --stat", "Какие файлы и сколько строк отличаются между ветками."),
    ],
    ("linux", "git clone <url>"): [
        ("git clone --depth 1 https://github.com/dalem-732/SYSREF.git", "Склонировать только последний коммит: быстро и мало места."),
        ("git clone -b develop <url> <каталог>", "Склонировать сразу ветку develop в заданный каталог."),
    ],
    # ---------- docker ----------
    ("linux", "docker run -d --name <имя> -p 8080:80 <образ>"): [
        ("docker run -d --name web -p 8080:80 nginx:alpine", "Запустить nginx в фоне, порт 8080 хоста на 80 контейнера."),
        ("docker run -d --name db -e POSTGRES_PASSWORD=secret -v pgdata:/var/lib/postgresql/data postgres:16", "PostgreSQL 16 с паролем и данными в именованном томе."),
        ("docker run --rm -it ubuntu:24.04 bash", "Временный контейнер с оболочкой, удалится после выхода."),
    ],
    ("linux", "docker exec -it <имя> sh"): [
        ("docker exec -it web sh", "Открыть оболочку внутри контейнера web."),
        ("docker exec db psql -U postgres -c 'select version();'", "Выполнить одну команду в контейнере без интерактива."),
    ],
    ("linux", "docker logs -f --tail 100 <имя>"): [
        ("docker logs -t --tail 50 web", "Последние 50 строк журнала с метками времени."),
        ("docker logs --since 10m web", "Журнал контейнера за последние 10 минут."),
    ],
    ("linux", "docker ps -a"): [
        ("docker ps --format 'table {{.Names}}\\t{{.Status}}\\t{{.Ports}}'", "Компактная таблица: имя, статус, порты."),
        ("docker ps -a --filter status=exited", "Только остановленные контейнеры."),
    ],
    ("linux", "docker compose up -d"): [
        ("docker compose up -d --build", "Пересобрать образы и поднять сервисы в фоне."),
        ("docker compose logs -f app", "Следить за журналом сервиса app."),
        ("docker compose -f docker-compose.prod.yml up -d", "Поднять стек из другого compose-файла."),
    ],
    ("linux", "docker system prune"): [
        ("docker system df", "Сколько места занимают образы, контейнеры и тома."),
        ("docker image prune -a --filter 'until=168h'", "Удалить неиспользуемые образы старше недели.", DANGER),
    ],
    # ---------- kubernetes ----------
    ("linux", "kubectl get pods"): [
        ("kubectl get pods -A", "Поды во всех пространствах имён."),
        ("kubectl get pods -n kube-system -o wide", "Поды kube-system с узлами и IP."),
        ("kubectl get pods --field-selector=status.phase!=Running -A", "Поды, которые не в состоянии Running."),
    ],
    ("linux", "kubectl logs <под>"): [
        ("kubectl logs -f deploy/web", "Следить за журналом одного пода деплоймента web."),
        ("kubectl logs <под> --previous", "Журнал прошлого запуска контейнера: полезно при CrashLoopBackOff."),
        ("kubectl logs <под> -c sidecar --since=15m", "Журнал контейнера sidecar за 15 минут."),
    ],
    ("linux", "kubectl describe pod <под>"): [
        ("kubectl describe pod web-6d4cf56db6-xk2p9 -n prod", "События и состояние пода: почему он не стартует."),
    ],
    ("linux", "kubectl exec -it <под> -- sh"): [
        ("kubectl exec -it deploy/web -- sh", "Оболочка в поде деплоймента web без поиска имени пода."),
        ("kubectl exec <под> -- env", "Переменные окружения контейнера."),
    ],
    ("linux", "kubectl apply -f <файл.yaml>"): [
        ("kubectl apply -f k8s/", "Применить все манифесты из каталога."),
        ("kubectl diff -f deployment.yaml", "Сначала посмотреть, что изменится в кластере."),
    ],
    ("linux", "kubectl rollout restart deployment/<имя>"): [
        ("kubectl rollout restart deployment web -n prod", "Перезапустить поды деплоймента web по очереди."),
        ("kubectl rollout status deployment web -n prod", "Дождаться окончания выката."),
        ("kubectl rollout undo deployment web -n prod", "Откатить деплоймент на прошлую ревизию."),
    ],
    ("linux", "kubectl scale deployment <имя> --replicas=3"): [
        ("kubectl scale deployment web --replicas=0 -n prod", "Остановить все поды web, не удаляя сам деплоймент."),
    ],
    ("linux", "kubectl port-forward <под> 8080:80"): [
        ("kubectl port-forward svc/web 8080:80", "Открыть сервис web на localhost:8080 без Ingress."),
    ],
    ("linux", "helm upgrade --install <релиз> <чарт> -f <values.yaml>"): [
        ("helm upgrade --install web bitnami/nginx -n web --create-namespace", "Поставить или обновить релиз web, создав namespace."),
        ("helm upgrade --install web ./chart -f values.prod.yaml", "Релиз из локального чарта со своими значениями."),
    ],
    # ---------- nginx ----------
    ("linux", "nginx -t"): [
        ("nginx -t && systemctl reload nginx", "Применить конфиг, только если он без ошибок."),
        ("nginx -T | grep server_name", "Все server_name из итогового конфига со всеми include."),
    ],
    ("linux", "certbot --nginx -d example.com"): [
        ("certbot --nginx -d example.com -d www.example.com", "Сертификат Let's Encrypt на два имени, certbot сам поправит конфиг nginx."),
        ("certbot certificates", "Список выпущенных сертификатов с датами окончания."),
    ],
    # ---------- SELinux ----------
    ("linux", "restorecon -Rv <путь>"): [
        ("restorecon -Rv /var/www/html", "Вернуть правильные контексты файлам сайта после копирования."),
    ],
    ("linux", "ausearch -m avc -ts recent"): [
        ("ausearch -m avc -ts today | audit2why", "Сегодняшние отказы SELinux с объяснением причин."),
    ],
    # ---------- Windows cmd ----------
    ("cmd", "ipconfig /all"): [
        ("ipconfig /all | findstr /i \"IPv4 DNS\"", "Только строки с IPv4-адресом и DNS-серверами из длинного вывода."),
        ("ipconfig /release && ipconfig /renew", "Отпустить и заново получить адрес по DHCP."),
        ("ipconfig /flushdns", "Очистить кэш DNS, когда имя резолвится в старый адрес."),
    ],
    ("cmd", "ping <хост>"): [
        ("ping -n 10 8.8.8.8", "Десять пакетов до 8.8.8.8: есть ли интернет без участия DNS."),
        ("ping -t 192.168.1.1", "Пинговать шлюз без остановки, выход Ctrl+C."),
        ("ping -4 ya.ru", "Принудительно по IPv4."),
    ],
    ("cmd", "tracert <хост>"): [
        ("tracert -d 8.8.8.8", "Маршрут до 8.8.8.8 без разрешения имён, так быстрее."),
    ],
    ("cmd", "nslookup <имя>"): [
        ("nslookup ya.ru 8.8.8.8", "Спросить имя у конкретного DNS-сервера 8.8.8.8."),
        ("nslookup -type=mx example.com", "Почтовые серверы домена."),
        ("nslookup -type=srv _ldap._tcp.dc._msdcs.corp.local", "Найти контроллеры домена corp.local через SRV-записи."),
    ],
    ("cmd", "netstat -ano"): [
        ("netstat -ano | findstr :3389", "Кто слушает или подключён к порту RDP 3389. Последний столбец - PID."),
        ("netstat -ano | findstr LISTENING", "Только слушающие порты."),
    ],
    ("cmd", "tasklist"): [
        ("tasklist /fi \"pid eq 4321\"", "Какой процесс у PID 4321 (например, из netstat -ano)."),
        ("tasklist /svc /fi \"imagename eq svchost.exe\"", "Какие службы работают внутри svchost."),
    ],
    ("cmd", "taskkill /pid 1234 /f"): [
        ("taskkill /f /fi \"status eq not responding\"", "Завершить все зависшие программы.", DANGER),
        ("taskkill /f /im chrome.exe /t", "Завершить все процессы chrome.exe вместе с дочерними."),
    ],
    ("cmd", "sc query"): [
        ("sc query spooler", "Состояние диспетчера печати."),
        ("sc qc spooler", "Настройки службы: тип запуска, путь к exe, зависимости."),
        ("sc config spooler start= auto", "Автозапуск службы. Пробел после start= обязателен."),
    ],
    ("cmd", "net user <пользователь>"): [
        ("net user ivan", "Сведения о локальном пользователе ivan: активен ли, когда менял пароль, группы."),
        ("net user ivan *", "Сменить пароль ivan, система спросит его без отображения."),
        ("net user ivan /domain", "Сведения о доменной учётке: блокировка, срок пароля, группы."),
    ],
    ("cmd", "net localgroup Administrators <пользователь> /add"): [
        ("net localgroup Administrators CORP\\ivan /add", "Добавить доменного пользователя в локальные администраторы."),
        ("net localgroup \"Remote Desktop Users\" ivan /add", "Разрешить ivan входить по RDP. В русской Windows группа называется \"Пользователи удаленного рабочего стола\"."),
    ],
    ("cmd", "net stop wuauserv"): [
        ("net stop spooler && del /q /f %systemroot%\\System32\\spool\\PRINTERS\\* && net start spooler", "Очистить зависшую очередь печати."),
    ],
    ("cmd", "robocopy <источник> <назначение> /E"): [
        ("robocopy D:\\Data \\\\nas\\backup\\Data /e /z /r:2 /w:5 /log:C:\\temp\\robocopy.log", "Копия с подкаталогами, докачкой и журналом, 2 повтора по 5 секунд."),
        ("robocopy C:\\Users\\ivan D:\\ivan /mir /xj /mt:8", "Зеркало профиля в 8 потоков, без точек соединения. /mir удаляет лишнее в назначении.", DANGER),
    ],
    ("cmd", "sfc /scannow"): [
        ("DISM /Online /Cleanup-Image /RestoreHealth && sfc /scannow", "Сначала починить хранилище компонентов, затем системные файлы. Нужны права администратора."),
    ],
    ("cmd", "chkdsk C: /f"): [
        ("chkdsk D: /f /r", "Исправить ошибки и найти повреждённые сектора на D:. Это долго."),
        ("chkdsk D: /f /x", "Сначала принудительно отключить том D:, затем проверить и исправить."),
    ],
    ("cmd", "shutdown /r /t 0"): [
        ("shutdown /r /t 600 /c \"Перезагрузка для обновлений\"", "Перезагрузка через 10 минут с сообщением пользователю."),
        ("shutdown /a", "Отменить запланированное выключение."),
        ("shutdown /r /m \\\\PC-042 /t 60", "Перезагрузить удалённый компьютер PC-042 через минуту."),
    ],
    ("cmd", "gpupdate /force"): [
        ("gpupdate /target:computer /force", "Применить только политики компьютера."),
    ],
    ("cmd", "gpresult /r"): [
        ("gpresult /user CORP\\ivan /r", "Политики для конкретного пользователя на этом компьютере."),
    ],
    ("cmd", "icacls <файл>"): [
        ("icacls D:\\Share /grant \"CORP\\Бухгалтерия\":(OI)(CI)M", "Дать группе право изменения с наследованием на подпапки и файлы."),
        ("icacls D:\\Share /remove \"CORP\\ivan\"", "Убрать все разрешения пользователя ivan."),
        ("icacls D:\\Share /save C:\\temp\\acl.txt /t", "Сохранить права всего дерева в файл для отката."),
    ],
    ("cmd", "schtasks /query"): [
        ("schtasks /create /tn \"Backup\" /tr \"C:\\scripts\\backup.cmd\" /sc daily /st 02:00 /ru SYSTEM", "Ежедневная задача в 02:00 от имени SYSTEM."),
        ("schtasks /run /tn \"Backup\"", "Запустить задачу немедленно."),
        ("schtasks /query /tn \"Backup\" /v /fo list", "Подробности задачи: последний запуск и результат."),
    ],
    ("cmd", "reg query HKCU\\Environment"): [
        ("reg query HKLM\\SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\Run", "Программы в автозагрузке для всех пользователей."),
        ("reg export HKCU\\Software\\MyApp C:\\temp\\myapp.reg", "Сохранить ветку реестра в .reg перед изменениями."),
    ],
    ("cmd", "netsh advfirewall firewall add rule name=\"Allow 8080\" dir=in action=allow protocol=TCP localport=8080"): [
        ("netsh advfirewall firewall add rule name=\"RDP 3389\" dir=in action=allow protocol=TCP localport=3389", "Разрешить входящий RDP."),
        ("netsh advfirewall firewall add rule name=\"Block Telnet\" dir=in action=block protocol=TCP localport=23", "Запретить входящий Telnet."),
    ],
    ("cmd", "netsh wlan show profiles"): [
        ("netsh wlan show profile name=\"Office\" key=clear", "Показать сохранённый пароль Wi-Fi сети Office (строка Key Content). Нужны права администратора."),
    ],
    ("cmd", "systeminfo"): [
        ("systeminfo | findstr /b /c:\"OS Name\" /c:\"OS Version\" /c:\"System Boot Time\"", "Версия Windows и время загрузки (в английской Windows)."),
        ("systeminfo /s PC-042", "Сведения об удалённом компьютере."),
    ],
    ("cmd", "whoami /groups"): [
        ("whoami /upn", "Имя входа в формате ivan@corp.local."),
        ("whoami /priv", "Привилегии текущего сеанса: видно, запущено ли окно от администратора."),
    ],
    # ---------- PowerShell ----------
    ("ps", "Get-Process"): [
        ("Get-Process -IncludeUserName | Where-Object UserName -like '*ivan*'", "Процессы пользователя ivan. Нужен запуск от администратора."),
        ("Get-Process -Name chrome | Stop-Process -Force", "Завершить все процессы chrome."),
        ("Get-Process -Id (Get-NetTCPConnection -LocalPort 443).OwningProcess", "Какой процесс использует локальный порт 443."),
    ],
    ("ps", "Get-Service"): [
        ("Get-Service | Where-Object Status -eq 'Stopped'", "Остановленные службы."),
        ("Get-Service -Name Spooler | Restart-Service", "Перезапустить диспетчер печати."),
        ("Get-Service -ComputerName PC-042 -Name WinRM", "Состояние службы на удалённом компьютере (Windows PowerShell 5.1)."),
    ],
    ("ps", "Get-ChildItem"): [
        ("Get-ChildItem C:\\Logs -Recurse -Filter *.log", "Все .log в каталоге и подкаталогах."),
        ("Get-ChildItem C:\\Temp -Recurse -File | Where-Object LastWriteTime -lt (Get-Date).AddDays(-30) | Remove-Item -WhatIf", "Что будет удалено: файлы старше 30 дней. Уберите -WhatIf, чтобы удалить."),
        ("(Get-ChildItem D:\\Share -Recurse -File | Measure-Object Length -Sum).Sum / 1GB", "Размер каталога в гигабайтах."),
    ],
    ("ps", "Get-Content <файл> -Tail 50 -Wait"): [
        ("Get-Content C:\\Logs\\app.log -Tail 50 -Wait", "Следить за журналом app.log, аналог tail -f. Выход: Ctrl+C."),
        ("Get-Content <файл> -Wait | Select-String error", "Следить только за строками с error."),
    ],
    ("ps", "Select-String -Path *.log -Pattern error"): [
        ("Select-String -Path C:\\Logs\\*.log -Pattern 'timeout' -Context 2", "Найти timeout и показать по две строки до и после совпадения."),
        ("Get-ChildItem -Recurse -Filter *.config | Select-String -Pattern 'connectionString'", "Искать строку во всех .config в подкаталогах, аналог grep -r."),
    ],
    ("ps", "Test-NetConnection example.com -Port 443"): [
        ("Test-NetConnection srv01 -Port 3389", "Открыт ли RDP на srv01. Смотрите TcpTestSucceeded."),
        ("Test-NetConnection fs01 -Port 445", "Доступен ли SMB (общие папки) на сервере fs01."),
    ],
    ("ps", "Resolve-DnsName example.com"): [
        ("Resolve-DnsName 10.0.0.5", "Обратный запрос: какое имя у адреса 10.0.0.5 (PTR)."),
        ("Resolve-DnsName _ldap._tcp.dc._msdcs.corp.local -Type SRV", "Найти контроллеры домена corp.local через SRV-записи."),
    ],
    ("ps", "Get-NetIPAddress -AddressFamily IPv4"): [
        ("Get-NetIPAddress -AddressFamily IPv4 | Select-Object InterfaceAlias,IPAddress,PrefixLength", "Компактно: интерфейс, адрес и длина маски."),
        ("Get-NetIPAddress -AddressFamily IPv4 | Where-Object PrefixOrigin -eq 'Dhcp'", "Адреса, полученные по DHCP."),
    ],
    ("ps", "Get-WinEvent -LogName System -MaxEvents 30"): [
        ("Get-WinEvent -LogName Application -MaxEvents 200 | Where-Object Level -eq 2", "Ошибки среди последних 200 событий журнала Application."),
        ("Get-WinEvent -FilterHashtable @{LogName='System'; Id=41} -MaxEvents 5", "Последние неожиданные перезагрузки (событие 41, Kernel-Power)."),
    ],
    ("ps", "Get-ADUser -Identity <пользователь> -Properties *"): [
        ("Get-ADUser ivan -Properties LockedOut,PasswordLastSet,LastLogonDate", "Заблокирована ли учётка, когда меняли пароль и входили."),
        ("Get-ADUser -Filter * -Properties LastLogonDate | Where-Object LastLogonDate -lt (Get-Date).AddDays(-90) | Select-Object Name,LastLogonDate", "Учётки, которые не входили больше 90 дней."),
    ],
    ("ps", "Set-ADAccountPassword -Identity <пользователь> -Reset -NewPassword (Read-Host -AsSecureString)"): [
        ("Set-ADAccountPassword ivan -Reset -NewPassword (Read-Host -AsSecureString 'Новый пароль'); Set-ADUser ivan -ChangePasswordAtLogon $true", "Сбросить пароль и потребовать сменить его при входе."),
    ],
    ("ps", "Unlock-ADAccount -Identity <пользователь>"): [
        ("Unlock-ADAccount -Identity ivan", "Снять блокировку с ivan после неудачных попыток входа."),
        ("Get-ADUser ivan -Properties LockedOut,BadLogonCount | Select-Object Name,LockedOut,BadLogonCount", "Проверить, заблокирован ли ivan и сколько было неудачных попыток."),
    ],
    ("ps", "Get-ADGroupMember -Identity 'Domain Admins'"): [
        ("Get-ADGroupMember -Identity 'VPN Users' | Select-Object Name,SamAccountName", "Участники группы VPN Users с логинами."),
        ("Get-ADPrincipalGroupMembership ivan | Select-Object Name", "Обратная задача: в каких группах состоит ivan."),
    ],
    ("ps", "Get-CimInstance Win32_OperatingSystem | Select-Object Caption,Version,BuildNumber,LastBootUpTime"): [
        ("Get-CimInstance Win32_ComputerSystem | Select-Object Manufacturer,Model,TotalPhysicalMemory", "Производитель, модель и объём памяти в байтах."),
        ("Get-CimInstance Win32_BIOS | Select-Object SerialNumber", "Серийный номер компьютера из BIOS, нужен для учёта."),
    ],
    ("ps", "Get-HotFix"): [
        ("Get-HotFix -ComputerName PC-042", "Обновления на удалённом компьютере."),
        ("Get-HotFix -Id KB5048685", "Установлено ли конкретное обновление."),
    ],
    ("ps", "Restart-Computer"): [
        ("Restart-Computer -ComputerName PC-042 -Force", "Перезагрузить удалённый компьютер, даже если там кто-то работает.", DANGER),
    ],
    ("ps", "Compress-Archive -Path C:\\data -DestinationPath C:\\data.zip"): [
        ("Compress-Archive -Path C:\\Logs\\* -DestinationPath C:\\temp\\logs.zip -Force", "Упаковать журналы в zip, перезаписав старый архив."),
        ("Expand-Archive C:\\temp\\logs.zip -DestinationPath C:\\temp\\logs", "Распаковать zip в каталог."),
    ],
    ("ps", "Invoke-Command -ComputerName <компьютер> -ScriptBlock { hostname }"): [
        ("Invoke-Command -ComputerName PC-042,PC-043 -ScriptBlock { Get-Service Spooler }", "Выполнить команду на двух компьютерах через WinRM."),
    ],

    # ---------- Termux (Android) ----------
    ("termux", "pkg install <пакет>"): [
        ("pkg install git python nodejs", "Поставить git, Python и Node.js одной командой."),
        ("pkg install openssh termux-services", "Поставить SSH-сервер и управление службами через runit."),
    ],
    ("termux", "pkg search <строка>"): [
        ("pkg search termux-api", "Найти пакет с командами Termux:API."),
    ],
    ("termux", "termux-setup-storage"): [
        ("ls -l ~/storage", "Проверить, что ссылки на память устройства созданы."),
    ],
    ("termux", "termux-clipboard-set <текст>"): [
        ("echo 'текст' | termux-clipboard-set", "Записать в буфер обмена текст из stdin."),
        ("termux-clipboard-get", "Прочитать текст из буфера обмена."),
    ],
    ("termux", "termux-notification --title <заголовок> --content <текст>"): [
        ("termux-notification --title 'Готово' --content 'Сборка завершена' --sound", "Уведомление со звуком."),
        ("termux-notification --id backup --title 'Бэкап' --ongoing", "Закреплённое уведомление с id: повторный вызов с тем же id заменит его."),
    ],
    ("termux", "termux-toast <текст>"): [
        ("termux-toast -g bottom -s 'Сохранено'", "Короткое сообщение внизу экрана."),
    ],
    ("termux", "termux-location"): [
        ("termux-location -p network -r last", "Последнее известное местоположение по сети."),
    ],
    ("termux", "termux-sms-list"): [
        ("termux-sms-list -l 5", "Последние 5 SMS (лимит сообщений)."),
        ("termux-sms-list -c", "Список SMS-переписок вместо отдельных сообщений."),
    ],
    ("termux", "termux-camera-photo <файл.jpg>"): [
        ("termux-camera-photo -c 1 ~/storage/dcim/photo.jpg", "Снимок камерой с id 1 в папку камеры устройства."),
    ],
    ("termux", "termux-vibrate"): [
        ("termux-vibrate -d 500 -f", "Вибрация на полсекунды даже в беззвучном режиме."),
    ],
    ("termux", "termux-share <файл>"): [
        ("echo 'привет' | termux-share -a send", "Поделиться текстом из stdin через действие «отправить»."),
    ],
    ("termux", "termux-dialog <виджет>"): [
        ("termux-dialog confirm -t 'Продолжить?'", "Диалог подтверждения; ответ приходит в JSON."),
        ("termux-dialog radio -v 'a,b,c' -t 'Выбор'", "Выбор одного значения переключателями."),
    ],
    ("termux", "termux-tts-speak <текст>"): [
        ("termux-tts-speak -l ru 'Сервер запущен'", "Озвучить текст по-русски."),
    ],
    ("termux", "termux-volume"): [
        ("termux-volume music 5", "Выставить громкость музыки на 5."),
    ],
    ("termux", "termux-job-scheduler --script <скрипт>"): [
        ("termux-job-scheduler --script ~/bin/sync.sh --job-id 1 --period-ms 900000 --persisted true", "Запускать скрипт примерно раз в 15 минут, в том числе после перезагрузки."),
        ("termux-job-scheduler --pending", "Список запланированных задач."),
        ("termux-job-scheduler --cancel --job-id 1", "Отменить задачу с id 1."),
    ],
    ("termux", "termux-info"): [
        ("termux-info --no-set-clipboard", "Вывести сведения, не копируя их в буфер обмена."),
    ],
    ("termux", "termux-backup <файл.tar.gz>"): [
        ("termux-backup ~/storage/downloads/termux-prefix.tar.gz", "Сохранить $PREFIX в папку загрузок, чтобы архив пережил удаление Termux."),
    ],
    ("termux", "proot-distro install <образ>"): [
        ("proot-distro install ubuntu:24.04", "Установить Ubuntu 24.04 из Docker Hub."),
    ],
    ("termux", "proot-distro login <контейнер>"): [
        ("proot-distro login ubuntu --user myuser", "Войти в контейнер от имени пользователя myuser."),
        ("proot-distro login ubuntu -- /bin/uname -a", "Выполнить одну команду в контейнере и выйти."),
    ],
    ("termux", "sv up <служба>"): [
        ("sv up sshd", "Запустить SSH-сервер через runit."),
        ("sv status sshd", "Проверить, работает ли SSH-сервер."),
    ],
    ("termux", "sv-enable <служба>"): [
        ("sv-enable sshd", "Включить автозапуск SSH-сервера при старте Termux."),
    ],
    ("termux", "sshd"): [
        ("sshd -p 8022", "Запустить SSH-сервер явно на порту 8022."),
    ],
    ("termux", "nano ~/.termux/termux.properties"): [
        ("extra-keys = [['ESC','/','-','HOME','UP','END','PGUP'], ['TAB','CTRL','ALT','LEFT','DOWN','RIGHT','PGDN']]", "Строка в termux.properties: два ряда дополнительных клавиш."),
    ],
    ("termux", "mkdir -p ~/.termux/boot"): [
        ("ls ~/.termux/boot", "Посмотреть скрипты, которые Termux:Boot выполнит при загрузке."),
    ],
    ("termux", "pkg install termux-x11-nightly"): [
        ("pkg install x11-repo && pkg install termux-x11-nightly xfce", "Подключить x11-repo и поставить Termux:X11 вместе с рабочим столом XFCE."),
    ],
}
