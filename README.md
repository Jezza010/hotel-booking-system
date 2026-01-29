# Микросервисная система бронирования отелеи

Распределенная микросервисная архитектура системы бронирования отелей, построенная на Spring Boot 3.5 и Spring Cloud

Проект демонстрирует работу с микросервисами, безопасностью, распределенными транзакциями и конкуррентным доступом

## Архитектура

Система состоит из четырех основных сервисов:

1. **Eureka Server** (порт 8761) — сервис регистрации и обнаружения микросервисов
2. **API Gateway** (порт 8080) — единая точка входа, маршрутизация запросов и проксирование JWT
3. **Hotel Service** (порт 8081) — управление отелями и номерами
4. **Booking Service** (порт 8082) — бронирования, пользователи, аутентификация и администрирование

## Стек

* **Java 17+**
* **Spring Boot 3.5.0**
* **Spring Cloud 2024.0.0**
* **Spring Data JPA**
* **Spring Security + JWT (JJWT)**
* **H2 In-Memory Database**
* **Spring Cloud Gateway**
* **Spring Cloud Netflix Eureka**
* **Lombok**
* **MapStruct**
* **SpringDoc OpenAPI (Swagger)**

## Требования

* Java 17 или выше
* Maven 3.6+
* IDE (IntelliJ IDEA, Eclipse, VS Code)

## Сборка проекта

Из корневои директории выполните:

```bash
mvn clean install
```

Команда соберет все модули и запустит тесты

## Запуск сервисов

### Рекомендуемый порядок запуска

1. **Eureka Server** (обязательно первым):

```bash
cd eureka-server
mvn spring-boot:run
```

Панель Eureka:
[http://localhost:8761](http://localhost:8761)

2. **Hotel Service**:

```bash
cd hotel-service
mvn spring-boot:run
```

3. **Booking Service**:

```bash
cd booking-service
mvn spring-boot:run
```

4. **API Gateway**:

```bash
cd api-gateway
mvn spring-boot:run
```

### Запуск всех сервисов из корня

```bash
mvn spring-boot:run -pl eureka-server &
mvn spring-boot:run -pl hotel-service &
mvn spring-boot:run -pl booking-service &
mvn spring-boot:run -pl api-gateway
```

## API документация (Swagger)

После запуска сервисов:

* **Hotel Service**: [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html)
* **Booking Service**: [http://localhost:8082/swagger-ui.html](http://localhost:8082/swagger-ui.html)
* **API Gateway** — Swagger отсутствует, он только проксирует запросы

## Эндпоинты API

### Аутентификация (Booking Service, публичные)

* `POST /user/register` — регистрация пользователя
* `POST /user/auth` — вход и получение JWT

### Пользователи (Booking Service, только ADMIN)

* `POST /user` — создать пользователя
* `PATCH /user?id={id}` — обновить пользователя
* `DELETE /user?id={id}` — удалить пользователя

### Отели (Hotel Service)

* `POST /api/hotels` — создать отель (ADMIN)
* `GET /api/hotels` — получить список отелеи (USER, ADMIN)

### Номера (Hotel Service)

* `POST /api/rooms` — создать номер (ADMIN)
* `GET /api/rooms` — список доступных номеров
* `GET /api/rooms/recommend` — рекомендованные номера (по `times_booked`)

### Бронирования (Booking Service)

* `POST /booking` — создать бронирование (USER)

  * `autoSelect` — автоматически выбрать номер
  * `requestId` — идемпотентность
* `GET /bookings` — история бронировании пользователя
* `GET /booking/{id}` — получить бронирование
* `DELETE /booking/{id}` — отменить бронирование

### Внутренние эндпоинты (Hotel Service, без авторизации)

* `POST /api/rooms/{id}/confirm-availability` — подтверждение доступности
* `POST /api/rooms/{id}/release` — снятие блокировки номера

## Примеры запросов

### Регистрация пользователя

```bash
curl -X POST http://localhost:8080/api/bookings/user/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john",
    "password": "password123"
  }'
```

### Создание бронирования

```bash
curl -X POST http://localhost:8080/api/bookings/booking \
  -H "Authorization: Bearer <USER_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "roomId": 1,
    "startDate": "2026-02-01",
    "endDate": "2026-02-03",
    "autoSelect": false,
    "requestId": "unique-request-id-123"
  }'
```

## Тестирование

Все тесты:

```bash
mvn test
```

Тесты конкретного модуля:

```bash
cd <module-name>
mvn test
```

## Структура проекта

```
hotel-booking-microservices/
├── pom.xml
├── eureka-server/
├── api-gateway/
├── hotel-service/
└── booking-service/
```
