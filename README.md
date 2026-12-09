# Java Booking Service

Учебное приложение для управления клиентами и бронированиями на Java 17, Spring Boot и PostgreSQL.

В репозитории представлены две лабораторные работы:

- [Лабораторная №3 — REST API, JSON, XML и XSL](docs/LR3.md)
- [Лабораторная №4 — JMS, журнал изменений и уведомления](docs/LR4.md)

## Запуск

Требуется установленный и запущенный Docker Desktop.

1. Создать файл `.env` по образцу `.env.example` (не добавлять `.env` в Git).
2. Из корневой папки проекта выполнить:

   ```powershell
   docker compose up --build -d
   docker compose ps
   ```
