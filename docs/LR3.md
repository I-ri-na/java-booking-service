# Лабораторная работа №3 — REST API

## Цель

Реализовать REST API для работы с клиентами и бронированиями, поддержать форматы JSON и XML и преобразование XML в HTML с использованием XSL.

## Технологии

Java 17, Spring Boot 3.2, Spring Web MVC, Spring Data JPA, Hibernate, PostgreSQL 16, Jackson XML, XSLT, Docker, Postman.

## Возможности

- Получение списка клиентов и информации об отдельном клиенте.
- Создание, изменение и удаление клиентов.
- Получение списка бронирований, отдельного бронирования и бронирований конкретного клиента.
- Создание, изменение и удаление бронирований.
- Обмен данными в JSON и XML, отображение XML с помощью XSL-шаблонов.

## Запуск и проверка

Перед запуском создать `.env` на основе `.env.example` и проверить параметры PostgreSQL. Из корневой папки репозитория выполнить:

```powershell
docker compose up --build -d
docker compose ps
```

Проверить GET-запросы:

| Метод | Адрес | Назначение |
| --- | --- | --- |
| GET | `/api/clients` | Все клиенты |
| GET | `/api/clients/{id}` | Клиент по ID |
| POST | `/api/clients` | Создать клиента |
| PUT | `/api/clients/{id}` | Изменить клиента |
| DELETE | `/api/clients/{id}` | Удалить клиента |
| GET | `/api/bookings` | Все бронирования |
| GET | `/api/bookings/{id}` | Бронирование по ID |
| GET | `/api/clients/{id}/bookings` | Бронирования клиента |
| POST | `/api/bookings` | Создать бронирование |
| PUT | `/api/bookings/{id}` | Изменить бронирование |
| DELETE | `/api/bookings/{id}` | Удалить бронирование |

Для выбора ответа используются заголовки `Accept: application/json` и `Accept: application/xml`. Для запросов с телом соответствующий формат задаётся заголовком `Content-Type`.

Пример создания клиента (POST `/api/clients`, `Content-Type: application/json`):

```json
{
  "name": "Тестовый Клиент",
  "phone": "+79001234567",
  "email": "test-client@example.com"
}
```

Пример создания бронирования (POST `/api/bookings`, `Content-Type: application/json`), где `id` клиента должен существовать:

```json
{
  "client": { "id": 1 },
  "checkIn": "2027-01-10",
  "checkOut": "2027-01-15",
  "roomNumber": "201",
  "status": "created"
}
```

Допустимые статусы: `created`, `confirmed`, `cancelled`, `checked_in`, `checked_out`.

## Проверка через Postman

Готовая коллекция: `postman/REST-JAVA.postman_collection.json`.

1. Импортировать коллекцию в Postman.
2. Проверить переменную `baseUrl`: `http://localhost:8080`.
3. Выполнить GET, затем POST и PUT для тестовых клиентов и бронирований.
4. Проверить обе разновидности запросов: JSON и XML; также запрос XML с ответом JSON и наоборот.
5. Выполнить DELETE тестового бронирования, затем DELETE созданного тестового клиента.
6. Убедиться, что успешные POST возвращают `201`, PUT — `200`, DELETE — `204`, повторный GET удалённого объекта — `404`.

Для XML-ответа проверить заголовок `Content-Type: application/xml` и наличие инструкции `<?xml-stylesheet ...?>` в теле. XSL-шаблоны расположены в `src/main/resources/static/`.

## JAX-RS и Spring REST

| Критерий | JAX-RS | Spring REST |
| --- | --- | --- |
| Подход | Стандарт Jakarta RESTful Web Services | REST-контроллеры Spring MVC |
| Аннотации маршрутов | `@Path`, `@GET`, `@POST` | `@RequestMapping`, `@GetMapping`, `@PostMapping` |
| Реализации | Например, Jersey и RESTEasy | Spring Framework / Spring Boot |
| Сериализация | Через подключённые провайдеры | Через `HttpMessageConverter`, в том числе Jackson |
| Работа с существующим кодом | Нужна настройка JAX-RS-реализации | Используются уже подключённые Spring Boot и Spring Data JPA |

В проекте выбран Spring REST: приложение из предыдущей лабораторной использует Spring Boot и Spring Data JPA, поэтому существующие сущности, сервисы и репозитории можно применять без перехода на другой веб-фреймворк.

## Основные файлы

- `src/main/java/com/booking/controller/ClientRestController.java`
- `src/main/java/com/booking/controller/BookingRestController.java`
- `src/main/java/com/booking/config/XmlConfig.java`
- `src/main/java/com/booking/config/XslXmlHttpMessageConverter.java`
- `src/main/resources/static/*.xsl`
- `postman/REST-JAVA.postman_collection.json`
