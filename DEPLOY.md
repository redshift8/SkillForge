# Деплой: фронт на Vercel, бэк на OCI-VM (132.145.230.127)

Схема: фронт — статический SPA на Vercel. Бэк — Spring Boot на VM (JVM), публично доступен по HTTPS.
Фронт ходит на бэк абсолютным URL (`VITE_API_URL`), токены — в localStorage (zustand persist), auth — Bearer.

## 1. Бэк на VM (подготовка)

На VM (opc, ключ `~/Projects/ShelfLife/ssh-key-2026-09-29.key`):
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
- CORS: `CORS_ALLOWED_ORIGINS` добавляет origin'ы к localhost-паттернам; `allowCredentials=true`, `Authorization` разрешён (`allowedHeaders=*`).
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
