# EducationSystem
This repository was created for FullStack project IITU.

## Аутентификация
Все `/api/**` (кроме `/api/auth/login`, `/api/auth/logout`, `/api/files/download/**`) требуют JWT в заголовке:

    Authorization: Bearer <jwt>

Токен выдаётся `POST /api/auth/login` (`{"email": "...", "password": "..."}`), подписан `JWT_SECRET`,
живёт `JWT_EXPIRATION_MINUTES` минут, содержит `sub` = userId, `email`, `role`.
Проверка — централизованно в `Security/AuthInterceptor` (401 без/с неверным токеном);
роль — аннотацией `@RequireRole("admin")` (403). Пароли хранятся как BCrypt.

## Запуск

### Локально (нужны JDK 21 и PostgreSQL)
Переменные окружения (у всех есть дефолты для локальной разработки, кроме секретов):

| Переменная | По умолчанию | Назначение |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/EducationSystem` | БД |
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` / `123` | только для локальной БД |
| `JWT_SECRET` | пусто → случайный ключ при старте (токены не переживут рестарт) | секрет подписи, ≥ 32 символа |
| `JWT_EXPIRATION_MINUTES` | `60` | срок жизни токена |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | пусто → не создаётся | первый админ, создаётся при старте, если его нет |
| `SHOW_SQL`, `DDL_AUTO` | `false`, `update` | отладка / схема |

```powershell
$env:JWT_SECRET = "замените-на-длинную-случайную-строку-минимум-32-символа"
./gradlew bootRun
```
Открыть http://localhost:8080/login.html

### Docker
```powershell
Copy-Item .env.example .env   # заполнить пароли и JWT_SECRET
docker compose up -d --build
```
Поднимается `app` (порт 8080) и `postgres:16` (на хосте порт 5433). В пустой БД при старте создаётся админ из `ADMIN_EMAIL`/`ADMIN_PASSWORD`.

## Тесты
```powershell
./gradlew test
```
Тесты не требуют БД (MockMvc + Mockito): characterization-тесты логина и защищённых эндпоинтов, тесты BCrypt/ленивой миграции, JWT и интерцептора. Отчёт: `build/reports/tests/test/index.html`.
Полный подъём контекста с живой БД: `$env:RUN_DB_TESTS="true"; ./gradlew test`.
CI: `.github/workflows/ci.yml` — тесты и сборка jar на каждый push и pull request.

## Процедура отката
Реинжиниринг меняет данные: при первом входе пользователя с паролем открытым текстом пароль перезаписывается BCrypt-хешем (ленивая миграция). Старый код (`v0-baseline`) сравнивает пароли через `equals` и по BCrypt-хешу пустить не сможет. Поэтому откат кода **после** того, как миграция затронула записи, требует восстановления БД из дампа.

1. **Перед развёртыванием** сделать дамп:
   ```powershell
   pg_dump -h localhost -U postgres -d EducationSystem -F c -f backup_before_auth.dump
   ```
2. **Откат кода** на базовую линию:
   ```powershell
   git checkout v0-baseline
   ./gradlew bootJar -x test
   ```
3. **Откат данных** (если после развёртывания были входы со старыми паролями или создавались/менялись пользователи — их пароли уже BCrypt):
   ```powershell
   pg_restore -h localhost -U postgres -d EducationSystem --clean --if-exists backup_before_auth.dump
   ```
   Данные, внесённые после дампа, при этом теряются — их нужно выгрузить отдельно до восстановления.
4. Выданные JWT после отката станут недействительны (старый код хранит токены в памяти) — пользователи просто входят заново.

Примечание: в текущей БД все 142 пароля уже BCrypt (из поздней версии проекта) — миграция их не меняет, а `v0-baseline` с ними и так не работает корректно (вход только вводом хеша).

Метрики до/после: [docs/metrics-before.md](docs/metrics-before.md), [docs/metrics-after.md](docs/metrics-after.md).

## API Endpoints
🔑 Аутентификация
POST /auth/login
Авторизация пользователя
------------------------
POST /auth/logout
Выход из системы
------------------------
GET /auth/me
Информация о текущем пользователе
------------------------

👨‍💼 Административные endpoints
POST /admin/register/teacher
Регистрация нового учителя (только для админов)
------------------------
POST /admin/register/student
Регистрация нового студента (только для админов)
------------------------
POST /admin/register/parent
Регистрация нового родителя (только для админов)
------------------------

📚 Работа с заданиями
GET /assignments
Получить все задания (для всех авторизованных пользователей)
------------------------
GET /assignments/{id}
Получить задание по ID
------------------------
GET /assignments/class/{classId}
Получить задания для конкретного класса
------------------------

👨‍🏫 Endpoints для учителей
POST /teacher/assignments
Создать новое задание (только для учителей)
------------------------
GET /teacher/assignments/my
Получить мои задания (только для учителей)
------------------------
PUT /teacher/assignments/{id}
Редактировать задание (только автор)
------------------------
DELETE /teacher/assignments/{id}
Удалить задание (только автор)

## Роли и права доступа
Роль	Доступные endpoints
Все	/api/auth/login, /api/auth/logout (без токена); остальное — с JWT
Учитель	/teacher/assignments/* (только свои задания)
Админ	/admin/register/*