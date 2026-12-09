# Лабораторная работа №4 — Java Message Service

## Цель

Реализовать регистрацию изменений клиентов и бронирований через JMS и отправку уведомлений о выбранных событиях. Лабораторная №4 расширяет приложение из лабораторной №3; REST API и XML/XSL сохраняются.

## Технологии

Java 17, Spring Boot, Spring JMS, ActiveMQ Classic, PostgreSQL, Spring Mail, MailHog, Docker Compose.

## Схема обработки событий

```text
REST API → ClientService / BookingService
                    |
                    v
         AuditMessageProducer
          (после коммита БД)
                    |
                    v
       ActiveMQ Topic: booking.audit
             /            \
            v              v
        AuditMdp      NotificationMdp
            |              |
            v              v
    audit_changes_db     MailHog
```

Для объекта назначения выбран **Topic**: один JMS-пакет должен быть доставлен и обработчику аудита, и обработчику уведомлений.

Сообщения формируются как `MapMessage`. Обязательные поля: `entityType`, `entityId`, `action`, `oldValues`, `newValues`, `changedAt`. Поддерживаемые действия — `create`, `update`, `delete`; типы сущностей — `client` и `booking`. `AuditMdp` проверяет структуру и значения и записывает допустимые сообщения в `audit_changes_db`.

## Когда отправляются письма

- При создании бронирования.
- При переводе бронирования в статус `cancelled` из другого статуса.
- При удалении клиента.

Остальные изменения записываются в журнал, но не требуют email-уведомления. Адреса отправителя и получателя задаются через `APP_NOTIFICATION_FROM` и `APP_NOTIFICATION_RECIPIENTS` в `docker-compose.yml`.

## Запуск

Требуется Docker Desktop. Создать `.env` по образцу `.env.example`. В корне проекта выполнить:

```powershell
git switch lab4-integration
git pull --ff-only origin lab4-integration
docker compose config -q
docker compose up --build -d
docker compose ps
```

Ожидаемые сервисы:

| Сервис | Адрес | Назначение |
| --- | --- | --- |
| Spring Boot | http://localhost:8080/api/clients | REST API |
| ActiveMQ | http://localhost:8161/admin | Консоль брокера |
| MailHog | http://localhost:8025 | Полученные тестовые письма |
| PostgreSQL | `localhost:5432` | База данных и журнал |

В локальной конфигурации для ActiveMQ используются `admin` / `admin`. Пароли в реальной системе нужно менять; здесь они предназначены только для локальной учебной среды.

Посмотреть журналы:

```powershell
docker compose logs --tail=100 app
docker compose logs --tail=50 activemq
```

## Проверка JMS

1. В ActiveMQ открыть **Topics** и найти `booking.audit`. После подключения обоих слушателей ожидается **2 consumers**.
2. Создать тестового клиента POST `/api/clients`; проверить запись `client/create` в журнале.
3. Изменить тестового клиента PUT `/api/clients/{id}`; проверить `client/update` и значения до/после изменения.
4. Создать бронирование POST `/api/bookings`; проверить `booking/create` и письмо в MailHog.
5. Изменить статус бронирования с `created` на `cancelled`; проверить `booking/update`, изменение значения `status` и письмо об отмене.
6. Удалить тестовое бронирование; проверить `booking/delete`.
7. Удалить тестового клиента; проверить `client/delete` и письмо об удалении.
8. Убедиться, что REST API и XML/XSL из ЛР №3 продолжают работать.

Проверка журнала через PowerShell (в папке проекта):

```powershell
$dbUser = (docker compose exec -T db printenv POSTGRES_USER).Trim()
$dbName = (docker compose exec -T db printenv POSTGRES_DB).Trim()
docker compose exec -T db psql -U $dbUser -d $dbName -c "SELECT id, entity_type, entity_id, action, old_values, new_values FROM audit_changes_db ORDER BY id DESC LIMIT 15;"
```

Для аудита ожидаются пустые старые значения при `create`, пустые новые значения при `delete` и различающиеся значения при изменении полей (`update`). Результат нужно подтвердить фактическим тестом, особенно для изменения статуса бронирования.

Число **Messages Dequeued** в Topic может быть больше **Messages Enqueued**: одно сообщение получают оба подписчика. Для двух активных подписчиков десять публикаций могут дать двадцать доставок.

Выполнение проверки некорректных `MapMessage` подтверждается журналом `AuditMdp`: сообщения с неверным `JMSType`, типом или отсутствующими обязательными полями отклоняются.

## Основные файлы

- `src/main/java/com/booking/config/JmsConfig.java`
- `src/main/java/com/booking/jms/AuditMessageProducer.java`
- `src/main/java/com/booking/jms/AuditMessage.java`
- `src/main/java/com/booking/jms/AuditMdp.java`
- `src/main/java/com/booking/jms/NotificationMdp.java`
- `src/main/java/com/booking/entity/AuditChangeDB.java`
- `src/main/java/com/booking/repository/AuditChangeDBRepository.java`
- `src/main/resources/schema.sql`
- `docker-compose.yml`

## Разработка в Git

Часть A разрабатывалась в ветке `lab4-audit` и включает конфигурацию JMS и обработчик аудита. Часть B разрабатывалась в `lab4-events` и включает отправку событий и почтовые уведомления. Обе части объединены в `lab4-integration`.

Лабораторная №4 не требует удаления файлов REST API и XSL из лабораторной №3.
