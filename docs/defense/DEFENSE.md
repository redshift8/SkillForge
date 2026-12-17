# SkillForge — описание проекта и инструкция по защите

> Курсовой/сессионный проект, официально разделён на три части:
> **Зангар — архитектура**, **Ника — бэкенд**, **Дияр — фронтенд и сервер**.
> Репозиторий: `https://github.com/redshift8/SkillForge` · Прод: `https://132.145.230.127/` (self-signed сертификат).
> Демо-логины: `student@skillforge.test` · `teacher@skillforge.test` · `admin@skillforge.test`, пароль `Passw0rd!123`.
> Интерактивная интеллект-карта: `SkillForge_mindmap.html` (открыть в браузере, интернет не нужен).

---

## Часть 1. Проект глазами GitDiagram

**GitDiagram** ([ahmedkhaleel2004/gitdiagram](https://github.com/ahmedkhaleel2004/gitdiagram)) превращает любой GitHub-репозиторий в интерактивную архитектурную диаграмму (Mermaid), сгенерированный AI разбор компонентов и объяснение. Есть веб-версия, MCP-сервер (`https://gitdiagram.com/mcp`) и Markdown-версия диаграммы (`gitdiagram.com/owner/repo.md`).

**Как получить официальную картинку:** открыть [gitdiagram.com](https://gitdiagram.com/) → вставить `https://github.com/redshift8/SkillForge` → получить диаграмму с объяснением и ссылками на файлы; Markdown-вариант — `gitdiagram.com/redshift8/SkillForge.md`. Ниже — эквивалент такого разбора для нашего репозитория (Mermaid можно скопировать в [mermaid.live](https://mermaid.live) и показывать как схему).

### О проекте

**SkillForge — что это.** Веб-платформа обучения (LMS) с геймификацией и автопроверкой кода: студенты сдают лабораторные, получают XP и квесты, преподаватели создают задания и тесты, администратор меняет всё в системе. Стек: **Java 21 / Spring Boot 3.5.7** (бэкенд) + **React 18 / TypeScript / Vite** (фронтенд), деплой — **Oracle Cloud VM** (nginx + systemd + podman).

### Архитектурная диаграмма (Mermaid)

```mermaid
flowchart LR
    subgraph Client["Браузер"]
        UI["React 18 SPA<br/>Vite + TS + Tailwind<br/>TanStack Query, Zustand"]
    end

    subgraph Server["Oracle VM — nginx :443"]
        NGX["nginx<br/>/ → SPA, /api/ → :8080"]
        subgraph BE["Spring Boot :8080"]
            SEC["Spring Security<br/>JWT + RefreshToken<br/>@PreAuthorize роли"]
            CTL["REST Controllers<br/>auth, courses, assignments,<br/>submissions, dashboard, leaderboard,<br/>quests, groups, profile, admin"]
            SVC["Services<br/>Auth, Assignment, Submission,<br/>Judge, Gamification, QuestEngine,<br/>Leaderboard, Admin, Dashboard"]
            REPO["Spring Data JPA<br/>Repositories"]
            FLY["Flyway миграции<br/>V1 baseline, V2 autojudge"]
        end
        DB[("H2 файл ./data<br/>(prod: PostgreSQL)")]
        JUDGE["JudgeService<br/>sandbox: podman контейнер<br/>javac/java, stdin, таймауты"]
    end

    IMG["eclipse-temurin:21-jdk-jammy"]

    UI -->|"HTTPS /api + JWT"| NGX
    NGX --> SEC
    SEC --> CTL --> SVC --> REPO --> DB
    FLY --> DB
    SVC -->|"код сдачи + тест-кейсы"| JUDGE
    JUDGE -->|"podman run --network=none,<br/>read-only, cap-drop, memory limit"| IMG
    JUDGE -->|"passed/total → XP, GRADED/NEEDS_REVISION"| SVC
```

### Компоненты (по файлам репозитория)

| Компонент | Где | Что делает |
|---|---|---|
| REST-слой | `backend/.../controller/*.java` | 11 контроллеров: `/api/auth`, `/api/courses`, `/api/assignments`, `/api/submissions`, `/api/dashboard`, `/api/leaderboard`, `/api/quests`, `/api/groups`, `/api/profile`, `/api/notifications`, `/api/admin` |
| Бизнес-логика | `backend/.../service/*.java` | Auth (JWT/refresh), Assignment, Submission, **JudgeService**, Gamification, QuestEngine, Leaderboard, Admin, Dashboard, Notification, Profile, StudentGroup |
| Домен | `backend/.../entity/*.java` | User/UserRole (STUDENT, INSTRUCTOR, ADMIN), StudentProfile, Course, Assignment, Submission (+attachments), TestCase, Quest/QuestProgress, Badge/StudentBadge, XpTransaction, ActivityLog, Notification, RefreshToken |
| Доступ к данным | `backend/.../repository/` | Spring Data JPA, 16 репозиториев |
| Миграции | `db/migration/V1__baseline.sql`, `V2__autojudge.sql` | схема + поля автопроверки (`starter_code`, `submissions.code`, `test_cases`) |
| Безопасность | `config/SecurityConfig.java`, `security/*` | stateless JWT, refresh-токены, method security `@PreAuthorize` |
| Автопроверка | `service/JudgeService.java` | компиляция и запуск Java-кода студента по тест-кейсам; режимы `container` (podman) и `local` |
| Демо-данные | `config/DemoDataConfig.java` | идемпотентный сид: 3 пользователя, курс, 4 лабы, квесты; **лаба 4 FizzBuzz** со starter-кодом и 3 тестами (2 открытых + 1 скрытый) |
| Фронтенд | `frontend/src/` | SPA: Dashboard, Assignments, AssignmentDetail (редактор кода + результаты тестов + конструктор тестов для инструктора), Quests, Leaderboard, Profile, Instructor, Admin, Login/Register |
| API-клиент | `frontend/src/shared/api/endpoints.ts` | axios c `baseURL: '/api'` (dev — прокси Vite, prod — nginx) |
| Деплой | `DEPLOY.md`, `backend/Dockerfile`, nginx/systemd на VM | Oracle Cloud Free Tier VM |

### Ключевые потоки

1. **Аутентификация:** `POST /api/auth/login` → access JWT (30 мин) + refresh (30 дней) → axios interceptor → `GET /api/auth/me`.
2. **Сдача с автопроверкой:** студент шлёт `POST /api/submissions {assignmentId, code}` → `JudgeService` в контейнере компилирует `Main.java` и прогоняет тесты → XP = `passed/total × maxXp` → `GRADED` при 100% или `NEEDS_REVISION` (можно пересдать) → уведомление + запись в activity log.
3. **Конструктор тестов:** инструктор/админ `PUT /api/assignments/{id}/tests` — полная замена starter-кода и тест-кейсов.
4. **Геймификация:** квесты (`QuestEngineService`), XP-транзакции, бейджи, лидерборд с фильтром по группе и пагинацией.
5. **Админ:** CRUD пользователей/курсов/заданий/квестов, смена ролей, оценка сдач через `/api/admin/*`.

### Архитектурные решения (чем хвастаться)

- Слоистая архитектура controller → service → repository; DTO отделены от entity.
- Роль **ADMIN** добавлена как full-access поверх STUDENT/INSTRUCTOR (`hasRole('ADMIN')` на контроллере).
- Судья изолирован: одноразовый контейнер `--network=none --read-only --cap-drop=ALL --user=65534:65534 --memory=256m --pids-limit=64`, рабочая папка с `:z` (SELinux), hidden-тесты не отдают expected/actual.
- Тесты: **30** (интеграционные MockMvc: auth, courses/assignments, запись на курс, submission-gamification, leaderboard, admin, роли профиля/квестов/уведомлений/групп/дашбордов, security-регрессии; юнит-тесты судьи: 7 — компиляция, stdin, таймаут, усечение вывода, скрытые тесты, запрет local); демо-сид отключён в профиле `test`. Фронтенд — 7 тестов (Vitest + Testing Library: карточка записи студентов, форма регистрации).
- Единый origin через nginx-прокси — никакого CORS в прод-сборке.

---

## Часть 2. Инструкция по защите

**Сценарий на ~12–15 минут:** вступление и архитектура — Зангар (4–5 мин) → бэкенд — Ника (3–4 мин) → фронтенд и сервер — Дияр (3–4 мин) → живое демо (2–3 мин) → вопросы.

### Зангар — архитектура

**Что говорить:**
- **Проблема и решение, 30–40 сек:** «Учебная платформа с геймификацией и автопроверкой кода — студент решает лабу в браузере и сразу видит, сколько тестов прошло».
- **Схема (показать Mermaid/GitDiagram-диаграмму):** три слоя — SPA → nginx :443 → Spring Boot :8080 → H2/PostgreSQL; отдельно — судья в podman-контейнере. Пройтись по стрелкам, а не по файлам.
- **Доменная модель:** 16 сущностей; User 1—1 StudentProfile, StudentGroup → StudentProfile, Course 1—N Assignment, Assignment 1—N TestCase, Student→Assignment→Submission с историей сдач; SubmissionStatus: PENDING/GRADED/NEEDS_REVISION; XP: StudentProfile + XpTransaction.
- **Роли и доступы:** STUDENT / INSTRUCTOR / ADMIN; JWT stateless, `@PreAuthorize` на методах, админ-контроллер закрыт `hasRole('ADMIN')`.
- **Главные решения и компромиссы:** Flyway (V1 baseline → V2 autojudge), H2 в demo / PostgreSQL-профиль для прода, демо-сид идемпотентен и выключен в тестах, судья с двумя режимами (container по умолчанию; local — только при `APP_JUDGE_ALLOW_LOCAL=true`).
- **Честно про границы:** MVP — только Java (`public class Main`), судья синхронный, без очереди; `local`-режим судьи небезопасен и по умолчанию запрещён; `--cpus` в rootless podman не работает, CPU-лимита у контейнера нет.

**Вероятные вопросы Зангару:**
- *Почему не микросервисы?* — 3 слоя монолита, один деплой; легче поддерживать и дешевле на Free Tier; судья уже вынесен за интерфейс `JudgeService`.
- *Почему свой судья, а не Judge0?* — Judge0 — отдельный сервис/контейнеры с БД и очередью; для учебной защиты достаточно своего изолированного раннера, интерфейс позволяет заменить.
- *Что будет при 100 студентах?* — судья синхронный: нужен executor на потоки + очередь; БД перевести на Postgres (профиль готов); H2-файл — ограничение.
- *Как обеспечивается целостность XP?* — начисление в одном транзакционном `GamificationService`, есть история `XpTransaction`.

### Ника — бэкенд

**Что говорить:**
- **Стек:** Java 21, Spring Boot 3.5.7 (Web, Security, Data JPA, Validation, Flyway, springdoc OpenAPI на `/swagger-ui.html`), Maven wrapper, H2/PostgreSQL.
- **Структура пакетов:** `controller`, `service`, `repository`, `entity`, `dto/request|response`, `security`, `config`, `exception` (`GlobalExceptionHandler`).
- **Показать 2–3 файла:** `SubmissionService` (создание сдачи → `JudgeService.judge` → XP → статус), `JudgeService` (HARDENING-флаги, таймауты, нормализация вывода, hidden-тесты), `SecurityConfig` + `JwtAuthenticationFilter`.
- **API:** перечислить группы эндпоинтов; открыть Swagger и один запрос curl.
- **Тесты:** «30 тестов бэкенда зелёные» — `./mvnw test`; фронтенд — `cd frontend && npm test` (7 тестов, Vitest); база `ApiIntegrationTestBase` (MockMvc + H2 in-memory, профиль `test`: `app.demo-seed=false`, `app.judge.mode=local`, `app.judge.allow-local=true`).
- **Безопасность (после код-ревью):** JWT_SECRET обязателен (≥32 байт, без дефолта); refresh-токен не принимается как Bearer; скрытые тесты маскируются для студентов; H2-консоль выключена; демо-сид только по `APP_DEMO_SEED=true`; invite-код только bcrypt; лимиты размеров и попыток; блокировка строки задания при сдаче.
- **Демо-сид:** `DemoDataConfig` — `student@`, `teacher@`, `admin@skillforge.test` (пароль `Passw0rd!123`), курс, лабы, FizzBuzz с 3 тестами.

**Вероятные вопросы Нике:**
- *Как устроена авторизация?* — JWT (HS256, секрет из env), access 30 мин + refresh 30 дней, `JwtAuthenticationFilter` кладёт Authentication в SecurityContext, `@EnableMethodSecurity` + `@PreAuthorize`.
- *Как защищены тесты от утечки?* — для hidden-тестов expected/actual = null; правильный ответ хранится только в БД.
- *Откуда XP?* — `awardXp`: `passed/total × maxXp`, запись в `XpTransaction`, уведомление, квест-прогресс.
- *Как миграции попали в работу?* — Flyway при старте, `baseline-on-migrate=true`, V1 — схема, V2 — поля автопроверки.
- *Почему refresh-токен в БД?* — отзыв при logout и контроль срока.

### Дияр — фронтенд и сервер

**Что говорить:**
- **Фронт:** React 18 + TypeScript + Vite + Tailwind + React Router 6; данные — TanStack Query (hooks в `features/*`), авторизация — Zustand (`authStore`), UI-кит в `shared/ui` (Button, Card, Input, Badge, Pill, ProgressBar, Toaster, ErrorBoundary).
- **Показать страницы:** Dashboard (XP/квесты), AssignmentDetail (редактор кода → результаты тестов; инструктору — конструктор тестов), Quests, Leaderboard, Profile, Instructor, Admin.
- **Как ходит API:** axios `baseURL: import.meta.env.VITE_API_URL || '/api'`; dev — proxy Vite → localhost:8080, prod — nginx.
- **Сервер:** Oracle Cloud Always Free VM (Oracle Linux 9.8, 2 vCPU, ~500 МБ RAM, SELinux Enforcing):
  - Temurin JDK 21 в `/opt/java-21`, jar `/opt/skillforge/app.jar`, H2-файл `/opt/skillforge/data`, env `skillforge.env`;
  - `systemd --user skillforge.service` (enabled, linger, авто-рестарт), JVM-флаги `-Xmx210m -Xss512k -XX:MaxMetaspaceSize=110m -XX:TieredStopAtLevel=1 -XX:+UseSerialGC` → старт ~68 с (без флагов 20+ минут на micro-VM);
  - nginx :443 (self-signed): `/` → SPA из `/usr/share/nginx/html/skillforge`, `/api/` → `127.0.0.1:8080`;
  - судья: rootless `podman` + образ `eclipse-temurin:21-jdk-jammy`; из hardening убран `--cpus` (rootless не получает cpu-controller), остальное на месте;
  - URL: **https://132.145.230.127/**.
- **Честно про ограничения:** бесплатный тариф — медленно (~37 с автопроверка), self-signed TLS, один сервер без бэкапов; следующие шаги — домен + cloudflared named tunnel / Let's Encrypt, Neon/Postgres, план.

**Вероятные вопросы Дияру:**
- *Почему Vite, а не Next.js?* — SPA не нужен SSR; Vite быстрый, простая статика за nginx.
- *Почему nginx + systemd, а не Docker?* — судье нужен живой podman хоста; jar + systemd проще и экономнее по RAM на micro-VM.
- *Как фронт узнаёт о результате автопроверки?* — мутация `submit` возвращает `judgePassed/judgeTotal/judgeResults`, результат рисуется сразу; после перезагрузки остаются `instructorFeedback` и статус.
- *Как обновлять прод?* — собрать jar → `scp` в `/opt/skillforge/app.jar` → `systemctl --user restart skillforge`; фронт — `npm run build` → `dist` в `/usr/share/nginx/html/skillforge`.

### Живое демо (2–3 минуты)

1. Открыть **https://132.145.230.127/** → принять сертификат → войти `student@skillforge.test / Passw0rd!123`.
2. «Лабораторная 4: FizzBuzz (автопроверка)» → отправить неверный код → `NEEDS_REVISION 0/3` → вставить верный FizzBuzz → «Отправить» → подождать ~30–40 с → **GRADED 3/3, +300 XP** (тесты 1–2 показывают expected/actual, тест 3 — «скрытый»). XP на дашборде вырос.
3. Войти `teacher@skillforge.test` → та же лаба → карточка «Автопроверка задания» → добавить тест со «скрытым» флажком → «Сохранить».
4. (Опционально) `admin@skillforge.test` → `/admin`: пользователи, смена роли, статистика.
5. (Опционально, Ника) curl-логин и `GET /api/assignments/4` — показать `testCases` и `starterCode`.

### Чек-лист за 15 минут до защиты

- `curl -sk -o /dev/null -w "%{http_code}" https://132.145.230.127/` → `200` (если `000` — подождать до 90 с: бэк грузится).
- `ssh -i <путь-к-ключу> opc@132.145.230.127 'systemctl --user is-active skillforge; systemctl is-active nginx'` → `active active`.
- Прогреть страницу и один раз залогиниться.
- Fallback: локально бэк `localhost:8080`, фронт `npm run dev` на `127.0.0.1:3002` (локальная H2 — чистое демо, лаба 4 не сдана).
- Заранее открыть вкладку с Mermaid-диаграммой (mermaid.live) и страницей репозитория.
- Три «честных ограничения» сказать первыми: Java-only судья, медленная micro-VM, self-signed сертификат.

---

## Часть 3. Проблемы, с которыми столкнулись, и как решали

Эту часть удобно рассказывать после демо: преподаватели обычно хотят понять не только «что получилось», но и где были грабли и почему решение такое.

| # | Проблема | Как проявилась | Причина | Решение |
|---|---|---|---|---|
| 1 | **403 на логине с прода** | Вход на сайте: «неверные данные», хотя curl с теми же данными давал 200 | Браузер шлёт заголовок `Origin` на каждый POST; `CorsConfig` пускал только localhost. Ответ `403 Invalid CORS request`. Curl без `Origin` этого не воспроизводил | `CORS_ALLOWED_ORIGINS` в env на VM; проверка с `Origin` вынесена в `DEPLOY.md` |
| 2 | **Судья в контейнере не видел код** | `Main.java` не читался внутри контейнера | Каталог был `700`, контейнер работает под `nobody` (uid 65534) | Права 755 на каталог, файл `rw-r--r--`; классы в отдельном `classes` с правами 777 |
| 3 | **Классы терялись между шагами** | `error: file not found` / `exit 1` при запуске после успешной компиляции | `/tmp` в каждом контейнере свой (tmpfs). `javac` и `java` шли в разных контейнерах | Компиляция и запуск пишут в смонтированный `/work/classes` |
| 4 | **FizzBuzz давал 0 из 3** | Верный код не проходил ни один тест, `actual = 1` | Без `-i` podman не пробрасывает stdin, `Scanner` читал пустоту | Добавлен `-i` в параметры `podman run` |
| 5 | **Rootless podman не ставит `--cpus`** | `controller cpu is not available` | На Oracle Linux 9 cgroup-контроллер `cpu` не делегирован пользовательскому слайсу | Лимит CPU убран, остались память, pids, read-only, `--network=none`, `cap-drop=ALL`. Записано как ограничение |
| 6 | **Старт на VM занимал 20+ минут** | `Started` не появлялся, API не отвечал | На VM 2 vCPU и ~500 МБ RAM. Зависшие `dnf`-процессы от прерванных команд висели в D-state и съедали память и IO | Убил зависшие `dnf`. JVM-флаги `-Xmx210m -XX:TieredStopAtLevel=1 -XX:+UseSerialGC`: старт стал ~70 с |
| 7 | **Java 21 не ставилась через dnf** | `dnf list available` не показывал пакет нужной версии | Репозитории VM не содержали нужного тега | Temurin JDK 21 тарболом в `/opt/java-21` |
| 8 | **Сборка падала под JDK 25** | `release 21 not supported` / `--release` конфликты | Maven compiler plugin и JDK 25 | Сборка и тесты только через `JAVA_HOME=/usr/lib/jvm/java-25` |
| 9 | **Spring не поднимался после рефакторинга** | 12 упавших тестов, `ArrayIndexOutOfBounds` | Два конструктора у `JudgeService`, Spring не знал, какой брать | `@Autowired` на основном конструкторе, второй оставлен для юнит-тестов |
| 10 | **Рефакторинг режимов судьи сломал local** | Тесты падали на пустом `actual` | Команды разбивались `split(" ")`, `ThreadLocal` остался после правки | Команды разделены: `compileCommand` и `runCommand` для каждого режима |
| 11 | **Карта: узлы наезжали друг на друга** | При «Развернуть» третий уровень сжимался в одну колонку | Скрытые узлы имели `offsetHeight = 0`, высота считалась неверно | Перед замером высоты узел делается видимым (`display=''`). Проверено: 0 наложений на 162 узлах |
| 12 | **Код-ревью нашёл реальные дыры** | Студент видел `expectedOutput` скрытых тестов; refresh-токен работал как access; дефолтный JWT-секрет в репозитории; H2-консоль открыта | Код писался быстро, ревью проводилось после |  Исправлено: маскировка, `isAccessToken`, `JWT_SECRET` обязателен (≥32 байт), H2 выключена. Добавлены регрессионные тесты (16 → 21 → 29 → 30) |
| 15 | **Студент видел и сдавал чужие курсы** | Любой студент сдавал задание любого курса по ID | В модели не было записи студента на курс | Таблица `course_enrollments` (V3), запись и отписка в API инструктора и админа, проверка в списке, деталях и сдаче (403) |
| 16 | **Access-токен жил 24 часа** | Украденный токен работал весь день | Срок задан в конфиге | 30 минут (`JWT_EXPIRATION_MS`), сессию продлевает refresh-цикл фронта, проверено вживую |
| 13 | **Контейнер убивался не до конца** | Риск orphan-процессов после таймаута | `destroyForcibly()` убивает только клиент `podman`, не контейнер | `timeout` внутри контейнера, `--name`, `podman rm -f` при таймауте |
| 14 | **Пересдачи без ограничений** | Перебор скрытых тестов через много попыток | Не было лимита попыток и блокировки при параллельных сдачах | Лимит 20 попыток, `PESSIMISTIC_WRITE` на строку задания при сдаче |
| 17 | **Не было CSP и security-заголовков** | Страница и API не ограничивали источники скриптов и фреймы | Заголовки не настраивались | CSP, `X-Content-Type-Options`, `X-Frame-Options: DENY`, `Referrer-Policy`, `Permissions-Policy` в nginx (SPA) и `SecurityConfig` (API) |

### Что из этого честно остаётся открытым

- Судья работает только для Java (`public class Main`) и синхронный. Под нагрузкой нужна очередь.
- Лимит CPU у контейнера не работает в rootless-режиме на текущей ОС.
- Hidden-тесты можно частично восстановить перебором в пределах 20 попыток. Полностью это не закрыть без серверной генерации тестов.
- Демо-аккаунты с `Passw0rd!123` оставлены на VM для защиты. Для реального прода: `APP_DEMO_SEED=false`.
- Сдача с автопроверкой на VM занимает 17–37 секунд из-за слабого железа. Для группы студентов нужна более мощная VM или отдельный воркер.
- Запись студентов на курс — через карточку «Студенты курса» на странице задания (инструктор или админ); поиск по email или имени возвращает до 20 студентов.
- Фронтенд-тесты покрывают только карточку записи студентов и форму регистрации (7 тестов). Тесты на Profile, Quest, Notification, StudentGroup, Dashboard не написаны.

### Что сказать в двух фразах

«Главная проблема была не в коде, а в окружении: CORS-заголовок Origin, rootless podman без CPU-контроллера и micro-VM с 500 МБ памяти. Каждую из этих проблем мы разобрали, зафиксировали в DEPLOY.md и покрыли тестом или проверкой вживую.»
