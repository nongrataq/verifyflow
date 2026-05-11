# VerifyFlow

Платформа для сдачи и проверки учебных работ. Студент загружает работу,
система прогоняет её через проверку орфографии (LanguageTool) и показывает
преподавателю результат вместе с количеством ошибок.

## Стек

- Spring Boot 3.2, Spring MVC, Spring Security
- PostgreSQL + Liquibase
- Thymeleaf
- OkHttp для запросов к LanguageTool

## Запуск через Docker

```
docker compose up --build
```

Приложение поднимется на 8080, база — в отдельном контейнере.

## Локальный запуск

Нужна установленная PostgreSQL и JDK 17. Настройки подключения — в
`application.yml`. Запуск обычный: `mvn spring-boot:run`.
