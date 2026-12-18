# Метрики «до» реинжиниринга (тег `v0-baseline`)

Дата замера: 2026-12-18. Ветка/коммит: `main` @ `v0-baseline`.

## 1. Строки кода по слоям (`src/main/java`)

| Слой (пакет) | Файлов | Строк |
|---|---:|---:|
| Controller | 32 | 4 508 |
| Service (вкл. `GamificationController`, лежащий в Service) | 29 | 6 207 |
| Repository | 40 | 944 |
| Entity | 44 | 3 086 |
| DTO | 70 | 3 211 |
| Config | 1 | 26 |
| Enum | 2 | 15 |
| **Итого Java** | **218** | **18 010** |
| Фронтенд `static/js` | — | 11 419 |
| Фронтенд `static/*.html` | — | 4 161 |

Команда:
```bash
B=src/main/java/com/springdemo/educationsystem
for d in Controller Service Repository Entity DTO Config Enum; do
  echo $d $(ls $B/$d | wc -l) $(cat $B/$d/*.java | wc -l); done
```

## 2. Дублированная проверка токена

Каждый контроллер сам достаёт заголовок `Authorization`, режет `Bearer `, вызывает `authService.isValidToken/getUserId/isAdmin/getUserRole` и сам формирует 401/403.

| Что считаем | Значение | Команда |
|---|---:|---|
| Вызовов `authService.isValidToken/getUserId/isAdmin/getUserRole` | **169** | `grep -rnE 'authService\.(isValidToken\|getUserId\|isAdmin\|getUserRole)\(' $B \| wc -l` |
| …в скольких файлах | **28** (27 контроллеров + `AuthController`) | то же с `grep -rlE` |
| Из них именно `isValidToken(...)` (проверок «залогинен ли») | 76 | `grep -rnE 'authService\.isValidToken\(' $B \| wc -l` |
| Параметров `@RequestHeader("Authorization")` в эндпоинтах | 139 | `grep -rn '@RequestHeader(.*"Authorization"' $B \| wc -l` |
| Копий приватного метода `extractToken` | 20 | `grep -rln 'private String extractToken' $B \| wc -l` |
| Ручных `return ...status(401)` | 70 | `grep -rn 'status(401)\|HttpStatus.UNAUTHORIZED' $B \| wc -l` |
| Ручных `return ...status(403)` | 48 | `grep -rn 'status(403)\|HttpStatus.FORBIDDEN' $B \| wc -l` |
| Всего HTTP-эндпоинтов (`@*Mapping`) | 162 | `grep -rn '@\(Get\|Post\|Put\|Delete\|Patch\)Mapping' $B \| wc -l` |

Топ по числу вызовов: `GamificationController` 28, `FriendshipController` 18, `Tag/Survey/Submission/Notification/MessageController` по 10, `StatisticsController` 9, `ProfileController` 8.

## 3. Тесты

| Метрика | Значение |
|---|---:|
| Тестов с проверками | **0** |
| Тестовых классов | 1 (`EducationSystemApplicationTests.contextLoads` — пустой, требует живую PostgreSQL, в CI не запустится) |
| CI | нет |

## 4. Крупнейшие классы (строк)

| Класс | Строк |
|---|---:|
| Service/GamificationService | 1 027 |
| Service/TeacherJournalService | 901 |
| Service/AdminSchoolStructureService | 470 |
| Controller/ScheduleController | 389 |
| Service/GamificationController | 376 |
| Controller/TeacherScheduleController | 340 |
| Controller/AdminSchoolStructureController | 307 |
| Service/FriendshipService | 305 |
| Service/TeacherClassSubjectService | 288 |
| Service/UserService | 273 |

Команда: `find src/main/java -name '*.java' -exec wc -l {} + | sort -rn | head`

## 5. Найденные уязвимости и проблемы

| # | Проблема | Где | Риск |
|---|---|---|---|
| 1 | Пароль сравнивается открытым текстом: `user.getPasswordHash().equals(password)` | `AuthService.login` | В БД уже лежат BCrypt-хеши → вход работает только если ввести сам хеш (хеш = пароль). Утечка БД = утечка паролей |
| 2 | Пароли при создании/изменении пользователя пишутся в БД как есть | `UserService.registerParent`, `UserService.updateUser` | Хранение паролей открытым текстом |
| 3 | Токены — `UUID` в `HashMap` в памяти процесса | `AuthService.activeTokens` | Пропадают при рестарте; не работает при 2+ инстансах; другой сервис не может проверить токен → блокирует вынос микросервисов. `HashMap` не потокобезопасен. Срок жизни токена бесконечный |
| 4 | README обещает JWT, в коде его нет | `README.md` | Документация не соответствует системе |
| 5 | Захардкожен админ `admin@school.kz` / `admin` | `AuthService.ADMIN_EMAIL/ADMIN_PASSWORD` | Секрет в исходниках |
| 6 | Проверка токена продублирована (см. п. 2) | 28 файлов, 169 вызовов | Легко забыть проверку в новом эндпоинте; разное поведение (`extractToken` принимает токен и без `Bearer`) |
| 7 | Пароль БД `123` в `application.properties` | config | Секрет в репозитории (на шаге 0 вынесен в `DB_PASSWORD`, дефолт оставлен только для локальной разработки) |
| 8 | `spring.main.allow-circular-references=true` | config | Маскирует циклические зависимости бинов |
| 9 | `debug=true`, `show-sql=true` | config | Лишние логи, в лог пишется токен при логине |
| 10 | В репозитории лежат `hs_err_pid*.log` (5 файлов, ~340 КБ) | корень | Мусор, могут содержать пути/окружение |
| 11 | Токен логируется целиком (`logger.info(... token: {})`) | `AuthService.login/logout` | Токен в логах = возможность угона сессии |
| 12 | `@CrossOrigin("*")` и `allowed-origins=*` | контроллеры, config | Широкий CORS (вне рамок этого этапа) |
