# Java Booking Service

Учебное приложение для управления клиентами и бронированиями на Java 17, Spring Boot и PostgreSQL.

В репозитории представлены две лабораторные работы:

- [Лабораторная №3 — REST API, JSON, XML и XSL](docs/LR3.md)
- [Лабораторная №4 — JMS, журнал изменений и уведомления](docs/LR4.md)

## Запуск

Требуется установленный и запущенный Docker Desktop.

1. Создать файл `.env` по образцу `.env.example` (не добавлять `.env` в Git).
2. Запустить из корневой папки проекта:

   ```powershell
   docker compose up --build -d
   docker compose ps
   ```

3. Проверить приложение:

   - Клиенты: http://localhost:8080/api/clients
   - Бронирования: http://localhost:8080/api/bookings
   - ActiveMQ: http://localhost:8161/admin
   - MailHog: http://localhost:8025

Остановить контейнеры без удаления данных:

```powershell
docker compose down
```

Главная страница `http://localhost:8080/` не реализована: приложение предоставляет REST API.

Дополнительные инструкции, проверочные запросы и особенности каждой работы — в файлах `docs/LR3.md` и `docs/LR4.md`.
