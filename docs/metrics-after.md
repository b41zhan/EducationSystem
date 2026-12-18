# Метрики «после» реинжиниринга аутентификации (ветка `reengineering/auth`)

Дата замера: 2026-12-18. Команды те же, что в [metrics-before.md](metrics-before.md).

## Сравнение до / после

| Метрика | До (`v0-baseline`) | После | Изменение |
|---|---:|---:|---|
| Хранение/проверка паролей | открытый текст, `equals` | BCrypt (`spring-security-crypto`) + ленивая миграция | закрыта уязвимость №1–2 |
| Вход по настоящему паролю при BCrypt-хешах в БД | не работает (только ввод самого хеша) | работает; ввод хеша отклоняется | проверено вручную и тестом |
| Формат токена | UUID в `HashMap` в памяти | JWT (подпись HMAC-SHA, `exp`, `iss`) | stateless |
| Токен переживает рестарт / работает на 2+ инстансах | нет | да (общий `JWT_SECRET`) | готово к выносу auth-сервиса |
| Срок жизни токена | бесконечный | `JWT_EXPIRATION_MINUTES` (по умолч. 60) | |
| Захардкоженный админ | `admin@school.kz` / `admin` в коде | нет; `ADMIN_EMAIL`/`ADMIN_PASSWORD` из окружения | |
| Секреты в `application.properties` | пароль БД | всё через env (`DB_*`, `JWT_SECRET`, `ADMIN_*`); дефолт только для локальной БД | |
| Точка проверки токена | в каждом контроллере | **1** `AuthInterceptor` на `/api/**` + `@RequireRole` | |
| Эндпоинтов `/api/**`, доступных без токена | все, где контроллер забыл проверку (напр. `GET /api/users`, `POST /api/users/students`, `DELETE /api/schools/{id}`) | только `login`, `logout`, `files/download/**` | проверено: `GET /api/users` без токена → 401 |
| Вызовов `authService.isValidToken/getUserId/isAdmin/getUserRole` | 169 в 28 файлах | 136 в 23 файлах | −33 (−20 %) |
| …из них `isValidToken` | 76 | 61 | −15 |
| `@RequestHeader("Authorization")` | 139 | 120 | −19 |
| Копий `extractToken` | 20 | 16 | −4 |
| Ручных `status(401)` / `status(403)` | 70 / 48 | 55 / 39 | −15 / −9 |
| Контроллеров полностью на интерцепторе | 0 | 5 (Tag, Notification, Subject, Submission, Admin) | |
| `@RequireRole` / `@RequestAttribute(userId)` | 0 / 0 | 7 / 12 | |
| Тестов | 0 (1 пустой `contextLoads`, требует БД) | **39** проходят без БД + 1 DB smoke (по `RUN_DB_TESTS=true`) | |
| CI | нет | GitHub Actions: тесты + jar на push/PR | |
| Контейнеризация | нет | multi-stage `Dockerfile` + `docker-compose.yml` (app + postgres:16) | |
| `debug=true`, SQL в лог, токен в лог | да | нет (`debug=false`, `SHOW_SQL` по env, токен не логируется) | |
| `allow-circular-references` | `true` | `false` (приложение стартует, циклов нет) | |
| `hs_err_pid*.log` в репозитории | 5 файлов | удалены, в `.gitignore` | |
| Строк Java (`src/main`) | 18 010 в 218 файлах | 18 175 в 225 файлах | +165 (новый пакет `Security` 269 строк, контроллеры −190) |
| Строк тестов | 13 | 552 | |

Примечание по подсчёту: `grep` по `authService\.` даёт 137 / 24 файла, т.к. одно совпадение — в javadoc `RequireRole.java`; реальных вызовов 136 в 23 файлах.

## Состав тестов

| Класс | Тестов | Что проверяет |
|---|---:|---|
| `characterization/AuthCharacterizationTest` | 12 | поведение «как было»: логин ок/неверный/неизвестный, `/me`, `/validate`, защищённый эндпоинт с токеном / без / с неверным / с чужой ролью, logout. Написаны **до** изменений, проходят и до, и после |
| `Service/AuthServicePasswordTest` | 10 | BCrypt (`$2a`/`$2b`), ввод хеша вместо пароля отклоняется, ленивая миграция (ровно один раз, при неверном пароле — нет), методы `getUserId/isAdmin/getUserRole/isValidToken` на JWT |
| `Security/JwtServiceTest` | 8 | claims, валидность на другом инстансе с тем же секретом, чужой секрет, подмена payload, просрочка, старые UUID-токены, короткий секрет |
| `Security/AuthInterceptorTest` | 9 | 401 без токена, публичность `login`, `userId` берётся из JWT, `@RequireRole` на классе и методе, CORS preflight |

## Что осталось (не сделано в этой итерации)

* Ещё **22 контроллера** + `GamificationController` (лежит в пакете `Service`) продолжают сами вызывать `authService.*`. Они **уже защищены** интерцептором (без валидного JWT до них запрос не доходит), но код проверок в них дублируется: `GamificationController` (28 вызовов), `FriendshipController` (18), `MessageController`, `SurveyController` (по 10), `StatisticsController` (9), `ProfileController` (8), `ScheduleController` (7), `StudentQuizController`, `StudentController` (по 6), `TeacherTeachingAssignmentController`, `TeacherScheduleViewController`, `TeacherQuizController`, `TeacherJournalController`, `StudentJournalController`, `ParentController` (по 3), `TeacherAssignmentController`, `AdminTeacherClassSubjectController`, `AdminSchoolStructureController` (по 2), `WikipediaController`, `TeacherScheduleController`, `StudentAssignmentController`, `AssignmentController` (по 1). Перевод механический: убрать `@RequestHeader`, взять `@RequestAttribute(AuthInterceptor.USER_ID)`, роль — `@RequireRole`.
* Ролевые проверки отсутствуют в части эндпоинтов, где их не было и до (например, `/api/admin/structure/**`, `/api/users/**` требуют теперь токен, но не роль admin). Следующий шаг — `@RequireRole("admin")` на эти контроллеры после проверки фронтенда.
* Проверка владельца ресурса (IDOR): например, `POST /api/notifications/{id}/mark-read` не проверяет, что уведомление принадлежит пользователю — как и до реинжиниринга.
* Logout на JWT — клиентский (токен живёт до `exp`). Для мгновенного отзыва — denylist в Redis при выносе auth-сервиса.
* `/api/files/download/**` оставлен публичным (открывается через `window.open`, заголовок не передать) — кандидат на подписанные короткоживущие ссылки.
* CORS `*` не менялся.
