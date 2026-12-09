# Лабораторная работа №4 — Java Message Service

## Цель

Реализовать регистрацию изменений клиентов и бронирований через JMS и отправку уведомлений о выбранных событиях. Лабораторная №4 расширяет приложение лабораторной №3; REST API и XML/XSL сохраняются.

## Технологии

Java 17, Spring Boot, Spring JMS, ActiveMQ Classic, PostgreSQL, Spring Mail, MailHog, Docker Compose.

## Обработка JMS-сообщений

При создании, изменении или удалении клиента либо бронирования сервис формирует `MapMessage` и после фиксации транзакции отправляет его в JMS Topic `booking.audit`.

Сообщения содержат поля `entityType`, `entityId`, `action`, `oldValues`, `newValues`, `changedAt`. Поддерживаются операции `create`, `update`, `delete` для сущностей `client` и `booking`.

Сообщения обрабатывают два подписчика:

- `AuditMdp` — проверяет тип и структуру сообщения и сохраняет сведения об изменении в таблицу `audit_changes_db`.
- `NotificationMdp` — проверяет условия уведомления и отправляет письмо через MailHog.

Используется Topic, поскольку оба обработчика должны получать каждое опубликованное сообщение.

## Уведомления

Письма отправляются при создании бронирования, изменении его статуса на `cancelled` из другого статуса и удалении клиента. Остальные изменения записываются в журнал без email-уведомлений.

Адреса отправителя и получателя указываются в `docker-compose.yml` через `APP_NOTIFICATION_FROM` и `APP_NOTIFICATION_RECIPIENTS`.

## Запуск

Требуется установленный и запущенный Docker Desktop. Создать `.env` по образцу `.env.example`. Из корневой папки проекта выполнить:

```powershell
docker compose up --build -d
docker compose ps
```

Для входа в локальную консоль ActiveMQ используются `admin` / `admin`.

При необходимости посмотреть логи:

```powershell
docker compose logs --tail=100 app
docker compose logs --tail=50 activemq
```

## Проверка JMS

1. В ActiveMQ открыть раздел **Topics** и найти `booking.audit`. При работе двух слушателей ожидаются два подписчика.
2. Создать тестового клиента (`POST /api/clients`) и проверить запись `client/create` в журнале.
3. Изменить клиента (`PUT /api/clients/{id}`) и проверить `client/update` со старыми и новыми значениями.
4. Создать бронирование (`POST /api/bookings`) и проверить `booking/create` и письмо в MailHog.
5. Изменить статус бронирования с `created` на `cancelled`; проверить `booking/update`, изменение поля `status` и письмо об отмене.
6. Удалить тестовое бронирование и проверить `booking/delete`.
7. Удалить тестового клиента и проверить `client/delete` и письмо об удалении.
8. Убедиться, что REST API и XML/XSL лабораторной №3 продолжают работать.

Проверка журнала через PowerShell из корневой папки проекта:

```powershell
$dbUser = (docker compose exec -T db printenv POSTGRES_USER).Trim()
$dbName = (docker compose exec -T db printenv POSTGRES_DB).Trim()
docker compose exec -T db psql -U $dbUser -d $dbName -c "SELECT entity_type, entity_id, action, old_values, new_values FROM audit_changes_db ORDER BY id DESC LIMIT 15;"
```

При `create` поле `old_values` должно быть пустым, при `delete` — поле `new_values`. При изменении записи журнал должен сохранять значения до и после изменения.

`AuditMdp` отклоняет сообщения с некорректным типом или отсутствующими обязательными полями.
