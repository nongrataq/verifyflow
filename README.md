# VerifyFlow

Платформа сдачи и проверки учебных работ с автоматической проверкой орфографии через LanguageTool API.

## Стек

- Java 17, Spring Boot 3.2, Spring MVC, Spring Security, Spring Data JPA
- Thymeleaf + Spring Security dialect, Bootstrap 5
- PostgreSQL (prod / docker) / H2 (tests)
- MongoDB — журнал действий (audit log)
- Spring Cache — кеш справочников
- Liquibase (YAML changelog)
- OkHttp + Jackson — клиент LanguageTool и вход через GitHub (без SDK, ручной HTTP)
- Apache POI (DOCX), PDFBox (PDF) — извлечение текста
- SpringDoc OpenAPI (Swagger UI)
- Docker + docker-compose

## Запуск

### Через Docker (рекомендуется)

```bash
docker-compose up --build
```

Приложение: http://localhost:8080  
Swagger: http://localhost:8080/swagger-ui.html

### Вход через GitHub (опционально)

«Войти через GitHub» работает, если задать данные OAuth-приложения. Заведи
приложение на https://github.com/settings/developers (Authorization callback
URL — `http://localhost:8080/oauth/github/callback`) и передай ключи через
переменные окружения:

```bash
export GITHUB_CLIENT_ID=...
export GITHUB_CLIENT_SECRET=...
```

Без этих переменных кнопка просто покажет сообщение, что вход через GitHub не
настроен — на остальной функционал это не влияет. Обмен кода на токен и запрос
профиля сделаны вручную на OkHttp, без готовых OAuth-библиотек.

### Локально

```bash
# 1. Поднять PostgreSQL
docker run -d -p 5432:5432 \
  -e POSTGRES_USER=verifyflow -e POSTGRES_PASSWORD=verifyflow -e POSTGRES_DB=verifyflow \
  --name verifyflow-db postgres:16-alpine

# 2. Запустить приложение
mvn spring-boot:run
```

### Тесты

```bash
mvn test
```

## Демо-пользователи

Пароль у всех — `password`:

| Логин     | Роль       |
|-----------|------------|
| `admin`   | ADMIN      |
| `teacher` | TEACHER    |
| `student` | STUDENT    |

## Соответствие требованиям ТЗ

### Обязательные требования
- **Spring MVC** — контроллеры с `@Controller`, `@RestController`
- **Аутентификация и авторизация** — Spring Security, роли STUDENT/TEACHER/ADMIN, CSRF через cookie
- **СУБД + Spring Data JPA + JPQL/Criteria** — PostgreSQL, 9 JPA-сущностей, `@Query` и `CriteriaBuilder`
- **9 JPA сущностей** — `User`, `Role`, `Subject`, `Task`, `Submission`, `Attachment`, `CheckResult`, `Comment`, `Group`
- **Связи M2M, O2M, O2O:**
  - M2M: `User` ↔ `Role`, `User` ↔ `Subject`
  - O2M: `Task` → `Submission`, `Submission` → `Attachment`, `Submission` → `Comment`, `Group` → `User`
  - O2O: `Submission` → `CheckResult`
- **Защита от атак** — CSRF (cookie-based), CORS, XSS (Thymeleaf escape), SQL injection (параметризация)
- **Шаблонизатор** — Thymeleaf 3 с fragment-наследованием (без Java-кода в шаблонах)
- **Работа с файлами** — загрузка через AJAX, multipart, UUID-хранение, path-traversal защита

### Дополнительные требования
- **AJAX + JSON ошибки** — `GlobalExceptionHandler` возвращает `ApiError` для AJAX, HTML-страницу для обычных запросов
- **Стороннее API (LanguageTool)** — `LanguageToolClient` на OkHttp, ручной парсинг JSON через Jackson DTO
- **Конвертеры** — `StringToSubjectConverter`, `StringToGroupConverter`, `MultipartFileToAttachmentConverter`
- **Логирование** — Logback: консоль + ротация, отдельный файл ошибок
- **CriteriaBuilder + Subquery** — `UserRepositoryCustomImpl.findStudentsWithAvgSpellingErrorsAbove` с подзапросом по роли, JOIN на CheckResult, GROUP BY, HAVING AVG > threshold
- **Миграции** — Liquibase (YAML)
- **NoSQL + работа с файлами** — журнал действий в MongoDB (`AuditEvent`): входы, сдачи работ, проверки пишутся в отдельную коллекцию, преподаватель/админ видит их в админке. Загрузка работ — multipart через AJAX.
- **Кеширование** — Spring Cache: справочники предметов и групп читаются часто, меняются редко, поэтому закешированы (`@Cacheable`), при добавлении кеш сбрасывается (`@CacheEvict`).
- **REST API + Swagger** — `/api/v1/submissions/{id}/status`, `/api/v1/stats/*`, документация на `/swagger-ui.html`, Postman-коллекция в `postman/VerifyFlow.postman_collection.json`
- **Тестирование** — Unit (Mockito) + integration (H2) + MockWebServer для LanguageTool
- **Docker** — `Dockerfile` + `docker-compose.yml` (app + postgres + mongo)
- **Доп. задание — вход через сторонний сервис (OAuth GitHub)** — реализован вручную на OkHttp: редирект на GitHub с `state`, обмен кода на токен, запрос профиля и email, поиск/создание пользователя. Готовые OAuth-библиотеки не используются.

## Ключевая фича

При загрузке работы система автоматически:
1. Сохраняет файл на диск (защита от path-traversal)
2. Извлекает текст (POI для DOCX, PDFBox для PDF, UTF-8 для TXT)
3. Отправляет в LanguageTool API через OkHttp
4. Сохраняет результат в `CheckResult` (количество орфографических / грамматических / стилистических ошибок)
5. Возвращает студенту JSON: *"Работа загружена. Найдено 15 ошибок (10 орфо)"*

Преподаватель на странице `/teacher/stats` видит список студентов со средним количеством ошибок выше порога (это и есть Criteria API + Subquery-запрос).

## Архитектура

```
com.verifyflow
├── config        # Security, Web, OpenApi, Cache, Mongo, Jpa
├── controller    # MVC (Home, Auth, Student, Teacher, Admin, File, OAuth)
├── rest          # REST API + Swagger
├── dto           # DTO с валидацией
├── entity        # 9 JPA-сущностей
├── mongo         # AuditEvent + репозиторий (журнал действий)
├── repository
│   └── custom    # CriteriaBuilder реализации
├── service
│   └── impl      # Интерфейсы + реализации
├── util
│   ├── api       # LanguageToolClient (OkHttp)
│   ├── oauth     # GitHubOAuthClient (OkHttp)
│   ├── extractor # POI / PDFBox / plain text
│   └── converter # Spring Converter'ы
├── security      # CustomUserDetails(Service), LoginAuditListener
└── exception     # GlobalExceptionHandler + custom exceptions
```

## API endpoints (highlights)

- `GET  /api/v1/submissions/{id}` — получить работу
- `GET  /api/v1/submissions/{id}/status` — статус проверки с сводкой ошибок
- `GET  /api/v1/submissions/search` — поиск с фильтрами (Criteria API)
- `GET  /api/v1/stats/students/high-errors?threshold=N` — киллер-запрос

## Конфигурация LanguageTool

В `application.yml`:
```yaml
verifyflow:
  languagetool:
    url: https://api.languagetool.org/v2/check
    language: ru-RU
    enabled: true
```

Отключить (для тестов без интернета): `LT_ENABLED=false`.
