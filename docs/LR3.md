# Лабораторная работа №3 — REST API

## Цель

Реализовать REST API для работы с клиентами и бронированиями, поддержать форматы JSON и XML и преобразование XML в HTML с использованием XSL.

## Технологии

Java 17, Spring Boot 3.2, Spring Web MVC, Spring Data JPA, Hibernate, PostgreSQL 16, Jackson XML, XSLT, Docker, Postman.

## Возможности

- Получение, создание, изменение и удаление клиентов.
- Получение, создание, изменение и удаление бронирований.
- Просмотр бронирований выбранного клиента.
- Поддержка JSON и XML для обмена данными.
- Преобразование XML в HTML с помощью XSL.

## Запуск и проверка

Создать `.env` по образцу `.env.example` и проверить параметры PostgreSQL. Из корневой папки проекта выполнить:

```powershell
docker compose up --build -d
docker compose ps
```

### REST API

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

Формат ответа задаётся заголовком `Accept: application/json` или `Accept: application/xml`. Для запросов с телом используется соответствующий заголовок `Content-Type`.

Пример создания клиента — `POST /api/clients`, `Content-Type: application/json`:

```json
{
  "name": "Тестовый Клиент",
  "phone": "+79001234567",
  "email": "test-client@example.com"
}
```

Пример создания бронирования — `POST /api/bookings`, `Content-Type: application/json` (клиент с ID 1 должен существовать):

```json
{
  "client": { "id": 1 },
  "checkIn": "2027-01-10",
  "checkOut": "2027-01-15",
  "roomNumber": "201",
  "status": "created"
}
```

Допустимые статусы бронирования: `created`, `confirmed`, `cancelled`, `checked_in`, `checked_out`.

## Проверка через Postman

Для тестирования используется коллекция `postman/REST-JAVA.postman_collection.json`.

Проверяются операции GET, POST, PUT и DELETE для клиентов и бронирований, входные и выходные данные в форматах JSON и XML, а также обработка ошибок.

Ожидаемые HTTP-статусы: `200` при успешном получении и изменении, `201` при создании, `204` при удалении, `400` при некорректном запросе и `404` при обращении к отсутствующей записи.

Для XML-ответов проверяются `Content-Type: application/xml`, наличие инструкции `xml-stylesheet` и отображение данных с помощью XSL. В коллекции переменная `baseUrl` должна указывать на локально запущенное приложение.

## JAX-RS и Spring REST

| Критерий | JAX-RS | Spring REST |
| --- | --- | --- |
| Подход | Стандарт Jakarta RESTful Web Services | REST-контроллеры Spring MVC |
| Аннотации маршрутов | `@Path`, `@GET`, `@POST` | `@RequestMapping`, `@GetMapping`, `@PostMapping` |
| Реализации | Jersey, RESTEasy | Spring Framework / Spring Boot |
| Сериализация | Провайдеры сериализации | `HttpMessageConverter`, в том числе Jackson |
| Интеграция с проектом | Требуется настройка реализации JAX-RS | Используются существующие Spring Boot и Spring Data JPA |

В проекте выбран Spring REST, поскольку предыдущее приложение уже использует Spring Boot и Spring Data JPA. Это позволяет повторно применять существующие сущности, сервисы и репозитории.
