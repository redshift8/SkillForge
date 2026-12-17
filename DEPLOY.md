# Деплой: фронт на Vercel, бэк на OCI-VM (132.145.230.127)

> ⚠️ Актуальная схема сейчас другая: **всё живёт на Oracle VM** (nginx :443 раздаёт SPA и проксирует `/api/` на Spring Boot :8080), см. раздел «🖥 Текущий прод» в конце файла. Инструкции про Vercel/Render ниже остаются как запасной вариант.

Схема: фронт — статический SPA на Vercel. Бэк — Spring Boot на VM (JVM), публично доступен по HTTPS.
Фронт ходит на бэк абсолютным URL (`VITE_API_URL`), токены — в localStorage (zustand persist), auth — Bearer.

## 1. Бэк на VM (подготовка)

На VM (opc, ключ `<путь-к-ключу>`):
1. Убедиться, что бэк слушает и доступен публично. Лучше — за reverse-proxy (nginx/caddy) с TLS, либо cloudflared tunnel.
   Пример (caddy): `api.example.com { reverse_proxy 127.0.0.1:8080 }`.
2. Переменные окружения запуска бэка (systemd unit / docker env):
   ```bash
   JWT_SECRET=<длинный случайный секрет, 32+ байта>
   INSTRUCTOR_INVITE_CODE_HASH=<bcrypt-хеш приглашения для инструктора>
   APP_DEMO_SEED=false                 # критично в проде: не засевать демо-аккаунты
   CORS_ALLOWED_ORIGINS=https://<vercel-app>.vercel.app,https://<custom-domain>
   ```
   - `JWT_SECRET` НЕ должен быть dev-дефолтом.
   - `APP_DEMO_SEED=false` — иначе на старте создастся `admin/student/teacher@skillforge.test`.
3. Перезапустить бэк и проверить: `curl -i https://api.example.com/api/courses` → ожидаем `401` (нужен токен), а не `404`/connection refused.

## 2. Фронт на Vercel

1. Import репозитория в Vercel. Root Directory = `frontend`.
   Build: `npm run build`, Output: `dist` (уже задано в `frontend/vercel.json`).
2. Environment variable (Production, и Preview при желании):
   `VITE_API_URL=https://api.example.com/api` (публичный HTTPS бэк, **со `/api`**).
3. Deploy. `vercel.json` делает SPA-fallback: прямые ссылки (`/dashboard`) отдадут `index.html`.

Локально всё работает как раньше: `VITE_API_URL` пусто → `/api` + Vite proxy на `localhost:8080`.

## 3. Проверка после деплоя

- Открыть `https://<vercel-app>.vercel.app/login`, войти `admin@skillforge.test` (если демо-сиды на бэке ещё включены) или создать аккаунт.
- В DevTools → Network: запросы идут на `api.example.com`, нет CORS-ошибок.
- `/api/admin/users` под админом → 200; под студентом → 403.

## Переменные: где что

| Где | Переменная | Значение (prod) |
|-----|-----------|-----------------|
| Бэк (VM) | `JWT_SECRET` | сильный случайный |
| Бэк (VM) | `INSTRUCTOR_INVITE_CODE_HASH` | bcrypt-хеш |
| Бэк (VM) | `APP_DEMO_SEED` | `false` |
| Бэк (VM) | `CORS_ALLOWED_ORIGINS` | домен Vercel (+ custom) |
| Vercel | `VITE_API_URL` | `https://api.example.com/api` |

## Замечания

- Хранилище: сейчас H2 **file** (`./data/skillforge`) на диске VM. Это работает, но нужны бэкап/диск. Для нагрузки/HA перейди на Postgres (Flyway магрируется на старте).
- CORS: `CORS_ALLOWED_ORIGINS` добавляет origin'ы к localhost-паттернам; `allowCredentials=true`, разрешённые заголовки — `Authorization`, `Content-Type`, `Accept`.
- Не коммить секреты; `JWT_SECRET`/invite — только в env/platform.
---

## 🐘 Postgres (Neon) + 🐳 Render — обновление 2026-12-13

Бэк переведён на внешнюю БД через `DATABASE_URL` (H2 остаётся дефолтом для локалки):
- `spring.datasource.url=${DATABASE_URL:jdbc:h2:file:...}`, драйвер автоопределяется.
- Добавлен `flyway-database-postgresql` (Flyway 10 требует отдельный модуль для Postgres).
- `server.port=${PORT:8080}` — Render подставляет `PORT`.

**Валидация (сделано):** бэк поднят на реальном Postgres 16 (docker) → Flyway применил V1, созданы 16 таблиц, `Started`, Hibernate `validate` чист; тесты 12/12 green (H2-путь). Значит миграции Postgres-совместимы.

### Neon → DATABASE_URL (JDBC-формат)
Spring ждёт `jdbc:postgresql://...`, Neon даёт `postgresql://...`. Префикс меняем:
```
postgresql://user:pass@host:5432/neondb?sslmode=require&channel_binding=require
  →  jdbc:postgresql://host:5432/neondb?sslmode=require
```
(пароль/юзер/хост/бд — из Neon Console → Connection Details; если пароль имеет спецсимволы — URL-encode).

Render Web Service env (пример):
```
DATABASE_URL=jdbc:postgresql://...sslmode=require
DATABASE_USERNAME=<neon user>
DATABASE_PASSWORD=<neon pass>
JWT_SECRET=<32+ байта случайный>
INSTRUCTOR_INVITE_CODE_HASH=<bcrypt>
APP_DEMO_SEED=false
CORS_ALLOWED_ORIGINS=https://<vercel-app>.vercel.app
```
Build: `Dockerfile` (или buildpack: `./mvnw clean package`, start `java -jar target/*.jar`). Health: `/api/courses` (401 = живой).

### Порядок деплоя
1. Neon: создать free-проект → получить connection string.
2. Render: создать Web Service (Dockerfile, root=backend или repo с Dockerfile) → env выше → получить `https://<service>.onrender.com`.
3. Vercel: импорт фронта (Root=frontend) → env `VITE_API_URL=https://<render-service>/api` → Deploy.
4. Проверка: логин на Vercel-сайте → запросы к Render, `/api/admin/users` 200 (admin)/403 (student).

> Замечание: автоматизация через браузер/CLI в этом прогоне ограничена (браузерный инструмент не стартовал, CLIs/токены не были предоставлены). Развёртывание выполняется вручную/через CLI с учётом этого runbook.

---

## 🖥 Текущий прод: всё на Oracle VM (обновлено 2026-12-16)

**Адрес:** https://132.145.230.127/ (self-signed сертификат — принять предупреждение).
**SSH:** `ssh -i <путь-к-ключу> opc@132.145.230.127` (sudo доступен).

Схема: один сервер, один origin — CORS в проде не нужен, но браузер всё равно шлёт `Origin` на POST, поэтому `Origin` должен быть в `CORS_ALLOWED_ORIGINS` (см. ниже).

| Что | Где |
|---|---|
| Бэкенд jar | `/opt/skillforge/app.jar` (собирается локально: `cd backend && JAVA_HOME=/usr/lib/jvm/java-25 ./mvnw -o -q package -DskipTests`) |
| Фронт (SPA) | `/usr/share/nginx/html/skillforge/` (локально: `cd frontend && npm run build`, затем `dist/*` → туда) |
| БД (H2 file) | `/opt/skillforge/data/skillforge.mv.db` |
| Env | `/opt/skillforge/skillforge.env` (chmod 600) |
| systemd (user) | `skillforge.service` → `systemctl --user status/restart skillforge` (Enabled + linger, Restart=always) |
| nginx | `/etc/nginx/conf.d/autohh.conf`: `/ → SPA`, `/api/ → proxy_pass 127.0.0.1:8080`; бэкап — `autohh.conf.bak-skillforge` |
| JDK 21 | `/opt/java-21` (Temurin) |
| Судья | rootless `podman` + образ `docker.io/library/eclipse-temurin:21-jdk-jammy` |

**Обновление прода:**
```bash
# бэк
scp -i <путь-к-ключу> backend/target/lms-0.0.1-SNAPSHOT.jar opc@132.145.230.127:/opt/skillforge/app.jar
ssh -i <путь-к-ключу> opc@132.145.230.127 'systemctl --user restart skillforge'
# фронт
scp -r -i <путь-к-ключу> frontend/dist/* opc@132.145.230.127:/tmp/sf-dist/
ssh -i <путь-к-ключу> opc@132.145.230.127 'sudo cp -r /tmp/sf-dist/* /usr/share/nginx/html/skillforge/'
```
Старт бэка на micro-VM ~70 с (JVM-флаги `-Xmx210m -XX:TieredStopAtLevel=1 -XX:+UseSerialGC` обязательны — без них 20+ минут).

### ⚠️ Напоминание про CORS (причина 403 на логине)

Браузер на **каждый POST** добавляет `Origin: https://<адрес-сайта>`. Spring проверяет его через `CorsConfig`: пускает `http://localhost:*` / `127.0.0.1:*` + всё из env `CORS_ALLOWED_ORIGINS`.
Если **поменяется IP/домен** сайта, появится туннель cloudflared или фронт переедет на Vercel — **обязательно** добавить новый origin в `CORS_ALLOWED_ORIGINS` и перезапустить бэк, иначе вход/регистрация отдают `403 {"message":"Invalid CORS request"}` (в браузере выглядит как «неверные данные», хотя пароль верный).

Сейчас в `/opt/skillforge/skillforge.env`:
```env
PORT=8080
APP_JUDGE_MODE=container
APP_JUDGE_RUNTIME=podman
APP_JUDGE_COMPILE_TIMEOUT_SECONDS=60
APP_JUDGE_RUN_TIMEOUT_SECONDS=20
APP_DEMO_SEED=true                       # демо-аккаунты для защиты; для реального прода → false
CORS_ALLOWED_ORIGINS=https://132.145.230.127
INSTRUCTOR_INVITE_CODE_HASH=$2b$12$...
JWT_SECRET=<64+ символов, уникальный для VM>
```
**Проверка после смены домена/CORS:**
```bash
curl -sk -X POST https://132.145.230.127/api/auth/login \
  -H 'Content-Type: application/json' -H 'Origin: https://132.145.230.127' \
  -d '{"email":"student@skillforge.test","password":"Passw0rd!123"}' -o /dev/null -w '%{http_code}\n'
# 200 = ок; 403 = origin не в CORS_ALLOWED_ORIGINS
```

### Безопасность по умолчанию (после код-ревью 2026-12-16)

| Параметр | Дефолт | Смысл |
|---|---|---|
| `JWT_SECRET` | **обязателен** (>=32 байт), без дефолта | приложение не стартует, если секрет не задан |
| `APP_DEMO_SEED` | `false` | демо-аккаунты — только явным `APP_DEMO_SEED=true` (демо: `student@`, `teacher@`, `admin@skillforge.test` / `Passw0rd!123`) |
| `APP_JUDGE_MODE` | `container` | `local` (запуск кода студентов на хосте) запрещён, пока не задан `APP_JUDGE_ALLOW_LOCAL=true` (тесты/дев) |
| `APP_JUDGE_ALLOW_LOCAL` | `false` | разрешение на local-режим судьи |
| `H2_CONSOLE_ENABLED` | `false` | H2-консоль выключена и закрыта аутентификацией |
| `SPRINGDOC_ENABLED` | `true` | `false` — выключить Swagger/OpenAPI в проде (через nginx он и так не проксируется) |
| `CORS_ALLOWED_ORIGINS` | пусто (только localhost-паттерны) | перечислить через запятую все origin'ы фронта |

Остальные изменения из ревью: refresh-токен больше не принимается как access; скрытые тесты (`isHidden`) не отдают `expectedOutput`/`inputData` студентам; лимиты размера на `code`, `comment`, `testCases`, `starterCode`; лимит попыток пересдачи (20); дедлайн проверяется при сдаче; параллельные сдачи сериализуются блокировкой строки задания; вывод судьи читается с лимитом 100k символов и убивается `timeout` внутри контейнера; каталог судьи 755 (`classes` — 777); пароль при регистрации — от 8 символов; JWT/refresh в `localStorage` (осознанный компромисс для SPA без cookie — не класть `dangerouslySetInnerHTML`); sourcemap выключен в прод-сборке.

### Запись студентов на курс (миграция V3, 2026-12-16)

Студент видит задания курса и может сдавать только если записан на курс.

- `PUT /api/courses/{courseId}/students/{studentId}` — записать (204). Только владелец курса или ADMIN; записать можно только студента.
- `DELETE /api/courses/{courseId}/students/{studentId}` — отписать (204).
- `GET /api/courses/{courseId}/students` — список записанных (владелец или ADMIN).
- Студент без записи получает 403 на список заданий курса, детали задания и сдачу.

В интерфейсе преподавателя на странице задания есть карточка «Студенты курса»: список записанных, поиск по email или имени (от 2 символов, до 20 результатов) и кнопки «Записать»/«Убрать». Поиск отдаёт только студентов: `GET /api/courses/{courseId}/students/search?q=...` (владелец курса или ADMIN, иначе 403). Демо-студент `student@skillforge.test` записан сидом.

**Важно при обновлении:** миграция V3 создаёт таблицу, но демо-сид не переигрывается, если демо-данные уже есть. Поэтому на существующей базе демо-студент не будет записан, пока его не запишут через API или не пересоздадут базу.

### Срок access-токена

`jwt.expiration-ms=${JWT_EXPIRATION_MS:1800000}` — 30 минут (раньше 24 часа). Фронт продлевает сессию через `POST /api/auth/refresh` с `refreshToken` в теле: при перезагрузке (`AuthProvider`) и на 401 в процессе работы (interceptor в `shared/api/endpoints.ts`). Refresh-токен живёт 30 дней и ротируется.

### Security-заголовки (nginx + Spring, 2026-12-16)

SPA в nginx (`location /` в `/etc/nginx/conf.d/autohh.conf`):

```nginx
add_header Content-Security-Policy "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; font-src 'self' https://fonts.gstatic.com data:; img-src 'self' data: blob:; connect-src 'self'; object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'" always;
add_header X-Content-Type-Options "nosniff" always;
add_header X-Frame-Options "DENY" always;
add_header Referrer-Policy "strict-origin-when-cross-origin" always;
add_header Permissions-Policy "camera=(), microphone=(), geolocation=()" always;
```

API (Spring `SecurityConfig`) добавляет те же заголовки к ответам `/api/**`, CSP чуть мягче (`'unsafe-inline'` для Swagger UI). Бэкап старого конфига: `/etc/nginx/conf.d/autohh.conf.bak-csp-20261216`. Проверка:

```bash
curl -skI https://132.145.230.127/ | grep -iE 'content-security|x-frame|referrer|permissions'
curl -skI https://132.145.230.127/api/courses | grep -iE 'content-security|x-frame|referrer|permissions'
```

Если меняется шрифт/внешний ресурс, поправьте `style-src`/`font-src` в CSP nginx.

### Фронтенд-тесты

`cd frontend && npm test` — Vitest + jsdom + Testing Library, 7 тестов (карточка «Студенты курса»: список, поиск от 2 символов, запись, отписка; форма регистрации: обязательный код приглашения для преподавателя, успешная регистрация студента, клавиатурная навигация по ролям).
