# User Management Service

Enterprise-grade, production-ready **Spring Boot 3.4.x** & **Java 21** REST API for User Management with **JWT Access & Refresh Token Authentication**, Maven, MySQL, Spring Data JPA, MapStruct, BCrypt password hashing, and OpenAPI 3 (Swagger UI).

---

## Tech Stack

- **Java:** 21
- **Spring Boot:** 3.4.13
- **Persistence:** Spring Data JPA + Hibernate + MySQL (`mysql-connector-j`)
- **Caching:** Redis (`spring-boot-starter-data-redis`) + Spring Cache (`@EnableCaching`, `@CacheConfig`, `@Cacheable`, `@CachePut`, `@CacheEvict`, `@Caching`)
- **Validation:** Jakarta Bean Validation (`spring-boot-starter-validation`)
- **Security:** Spring Security + JJWT (`0.12.6`) stateless JWT Access Tokens (15 mins) + DB-backed Refresh Tokens (7 days) with rotation, reuse detection, and logout revocation + `BCryptPasswordEncoder`
- **Mapping:** MapStruct 1.6.3 + Lombok + `lombok-mapstruct-binding`
- **API Docs:** Springdoc OpenAPI (`2.8.5`) with Swagger UI + Bearer Auth (`Authorize`)
- **Frontend:** Angular 19 + Angular Material 3 (standalone components, Signals, reactive forms, JWT auto-refresh interceptor) + Nginx
- **Testing:** JUnit 5, Mockito, Spring MockMvc, Spring Security Test, H2 (test profile)

---

## Project Layout

```text
MyDummyProject/
├── backend/              # Spring Boot 3.4 + Java 21 REST API (Maven, MySQL, Redis)
├── frontend/             # Angular 19 + Angular Material 3 UI + Nginx
├── docker-compose.yml    # Full-stack Docker setup (MySQL + Redis + Backend + Frontend)
└── README.md
```

---

## Prerequisites

- **JDK 21**
- **Maven 3.9+**
- **Node.js 20+ & npm**
- **MySQL 8.x** running on `localhost:3306`
- **Redis 7.x** running on `localhost:6379` (or use `docker compose up --build -d`)

---

## Setup & Running

1. **Build & run backend unit/integration tests** (uses an in-memory H2 database in MySQL mode via `application-test.yml`):
   ```bash
   cd backend
   mvn clean test
   ```
2. **Start the backend (`backend/`):**
   ```bash
   cd backend
   mvn spring-boot:run
   ```
   > **Note:** Configure a custom signing key via `JWT_SECRET` (Base64-encoded, minimum 256 bits) in production.

3. **Start the Angular frontend (`frontend/`):**
   ```bash
   cd frontend
   npm install
   npm start
   ```
   Open [http://localhost:4200](http://localhost:4200). Angular proxies `/api/**` to `http://localhost:8080`.

4. **Or run the full stack via Docker Compose (from project root):**
   ```bash
   docker compose up --build -d
   ```

---

## API Documentation (Swagger / OpenAPI)

- **Swagger UI:** [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **OpenAPI 3 JSON:** [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

In Swagger UI:
1. Call `POST /api/v1/auth/register` or `POST /api/v1/auth/login` to get `data.accessToken` and `data.refreshToken`.
2. Click **Authorize**, paste `data.accessToken`, and run any `/api/v1/users` endpoint.
3. When `accessToken` expires (after 15 minutes), call `POST /api/v1/auth/refresh` with `refreshToken` to get a new pair of tokens.

---

## REST Endpoints

### Public Authentication Endpoints (`/api/v1/auth`)

| Method | Endpoint | Description | Status |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/register` | Register a new user and issue access & refresh tokens | `201 Created` |
| `POST` | `/api/v1/auth/login` | Authenticate with email/password and issue access & refresh tokens | `200 OK` |
| `POST` | `/api/v1/auth/refresh` | Rotate refresh token and issue a new access & refresh token pair | `200 OK` |
| `POST` | `/api/v1/auth/logout` | Revoke a refresh token | `200 OK` |

### Protected User Endpoints (`/api/v1/users`) — Requires `Authorization: Bearer <accessToken>`

| Method | Endpoint | Description | Status |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/users` | Create a new user (returns `Location` header) | `201 Created` |
| `GET` | `/api/v1/users` | Get paginated, sorted, and filtered users | `200 OK` |
| `GET` | `/api/v1/users/{id}` | Get user by ID | `200 OK` |
| `PUT` | `/api/v1/users/{id}` | Full update of user by ID | `200 OK` |
| `PATCH` | `/api/v1/users/{id}` | Partial update of user fields | `200 OK` |
| `DELETE` | `/api/v1/users/{id}` | Delete user by ID | `200 OK` |

### Protected Master Endpoints — Country & State (Redis-Cached)

| Method | Endpoint | Description | Cache Behavior |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/countries` | Create country | `@CachePut` + `@CacheEvict` list |
| `GET` | `/api/v1/countries` | List countries (`?activeOnly=`) | `@Cacheable` (`countries_list`) |
| `GET` | `/api/v1/countries/{id}` | Get country by ID | `@Cacheable` (`countries`) |
| `PUT` | `/api/v1/countries/{id}` | Update country | `@CachePut` + `@CacheEvict` lists & states |
| `DELETE` | `/api/v1/countries/{id}` | Delete country | `@CacheEvict` |
| `DELETE` | `/api/v1/countries/cache` | Clear all country caches | `@CacheEvict(allEntries = true)` |
| `POST` | `/api/v1/states` | Create state | `@CachePut` + `@CacheEvict` list |
| `GET` | `/api/v1/states` | List states (`?activeOnly=`) | `@Cacheable` (`states_list`) |
| `GET` | `/api/v1/states/country/{countryId}` | List states by country | `@Cacheable` (`states_list`) |
| `GET` | `/api/v1/states/{id}` | Get state by ID | `@Cacheable` (`states`) |
| `PUT` | `/api/v1/states/{id}` | Update state | `@CachePut` + `@CacheEvict` list |
| `DELETE` | `/api/v1/states/{id}` | Delete state | `@CacheEvict` |
| `DELETE` | `/api/v1/states/cache` | Clear all state caches | `@CacheEvict(allEntries = true)` |

---

## Sample cURL Requests

### 1. Register (`POST /api/v1/auth/register`)

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Aarav Sharma",
    "age": 28,
    "address": "221B Baker Street, Bengaluru",
    "mobileNumber": "9876543210",
    "email": "aarav.sharma@example.com",
    "password": "Secure@123",
    "gender": "MALE",
    "hobbies": ["Reading", "Cycling", "Photography"]
  }'
```

### 2. Login (`POST /api/v1/auth/login`)

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "aarav.sharma@example.com",
    "password": "Secure@123"
  }'
```

### 3. Refresh Token (`POST /api/v1/auth/refresh`)

```bash
curl -X POST http://localhost:8080/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{
    "refreshToken": "<REFRESH_TOKEN>"
  }'
```

### 4. Logout (`POST /api/v1/auth/logout`)

```bash
curl -X POST http://localhost:8080/api/v1/auth/logout \
  -H "Content-Type: application/json" \
  -d '{
    "refreshToken": "<REFRESH_TOKEN>"
  }'
```

### 5. Call Protected User Endpoints

```bash
curl -X GET "http://localhost:8080/api/v1/users?page=0&size=10&sortBy=name&sortDir=asc" \
  -H "Authorization: Bearer <ACCESS_TOKEN>"
```
