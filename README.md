# Book Social Network

A web application where readers share their books, borrow from each other, and review what they read.

[![CI](https://github.com/Gninho-silue/book-network/actions/workflows/ci.yml/badge.svg)](https://github.com/Gninho-silue/book-network/actions/workflows/ci.yml)

**Backend:** Java 21, Spring Boot 3.4, Spring Security (JWT), Spring Data JPA, PostgreSQL 15
**Frontend:** Angular 19, TypeScript, SCSS

![My books](docs/screenshots/my-books.png)

| Book details | Returned books |
|---|---|
| ![Book details](docs/screenshots/details.png) | ![Returned books](docs/screenshots/returned.png) |

## Features

- Registration with an activation code sent by email, then login with a JWT
- Add, edit, share and archive your own books, with an optional cover picture
- Borrow a shared book, return it with or without a review, and have the owner approve the return
- Ratings and reviews on each book's page

## Installation

You need Docker, Node.js 22, and Java 21 if you run the backend outside Docker.

### 1. Environment variables

```bash
git clone https://github.com/Gninho-silue/book-network.git
cd book-network
cp .env.example .env
```

Then fill in `.env`. Git ignores it. Docker Compose reads it, and so does the backend when it is started from the `book-network` folder.

| Variable | Required | Description |
|---|---|---|
| `POSTGRES_USER` | yes | Database user |
| `POSTGRES_PASSWORD` | yes | Database password |
| `JWT_SECRET_KEY` | yes | Signing key, Base64, at least 32 bytes: `openssl rand -base64 32` |
| `POSTGRES_DB` | no | Database name, `book_social_network` by default |
| `POSTGRES_PORT` | no | Port on your machine, `5432` by default. Change it if PostgreSQL is already installed |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | no | SMTP credentials; leave empty with MailDev |

PostgreSQL only reads the user and password when it creates its volume. Changing them later in `.env` does not change an existing database.

### 2. Backend

With Docker, which starts PostgreSQL, MailDev and the API:

```bash
docker compose up -d --build
```

Or with only the database and mail server in Docker:

```bash
docker compose up -d postgres mail-dev
cd book-network
./mvnw spring-boot:run
```

### 3. Frontend

```bash
cd book-network-ui
npm ci
npm start
```

| Service | URL |
|---|---|
| Application | http://localhost:4200 |
| API | http://localhost:8088/api/v1 |
| Swagger UI | http://localhost:8088/api/v1/swagger-ui/index.html |
| MailDev, where activation codes arrive | http://localhost:1080 |

## Tests

```bash
# Backend: no database or Docker needed
cd book-network
./mvnw verify

# Frontend: needs Chrome
cd book-network-ui
npm test -- --watch=false --browsers=ChromeHeadless
```

- **Services:** Mockito unit tests of the business rules
- **Controllers:** `@WebMvcTest` with the real security configuration, including 400, 401 and 404 answers
- **Repositories, JWT and application context:** Spring tests on an in-memory H2 database (`test` profile)
- **Frontend:** Jasmine and Karma tests of the components, services and HTTP interceptor

GitHub Actions runs the backend and frontend builds and tests on every pull request and every push to `main`. The Docker image build runs the backend tests too.

## Architecture

```
Angular (4200) ──HTTP + JWT──> Spring Boot API (8088) ──> PostgreSQL
                                        └──SMTP──> MailDev
```

**Backend** (`book-network/`), one package per domain: `auth`, `book`, `feedback`, `history` (loans), `user`, `role`. Each request goes through a controller, a service that holds the business rules, then a repository.

- `security`: `JwtFilter` authenticates each request from its token. A missing, invalid or expired token gets a 401.
- `handler`: `GlobalExceptionHandler` turns exceptions into JSON errors. Unexpected ones are logged and hidden from the client.

**Frontend** (`book-network-ui/src/app/`)

- `pages`: login, registration and account activation
- `modules/book`: the lazy-loaded book pages
- `shared`: components used across pages (covers, pagination, loading and error states)
- `services`: API client generated from the OpenAPI description (`npm run api-gen`), plus the interceptor that adds the token and returns to the login page on a 401

The design tokens (colours, fonts, spacing) are at the top of `src/styles.scss`.
