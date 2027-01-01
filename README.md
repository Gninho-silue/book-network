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
- Search shared books by title, author or ISBN, and see which ones are on loan
- Borrow a shared book, return it with or without a review, and have the owner approve the return
- Ratings and reviews on each book's page, written only by readers who borrowed it, one per reader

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
# Backend: no database needed; with Docker running, it also tests on PostgreSQL
cd book-network
./mvnw verify

# Frontend: needs Chrome
cd book-network-ui
npm test -- --watch=false --browsers=ChromeHeadless
```

- **Services:** Mockito unit tests of the business rules
- **Controllers:** `@WebMvcTest` with the real security configuration, including 400, 401 and 404 answers
- **Business rules, JWT and repositories:** tests from the HTTP request to an in-memory H2 database (`test` profile)
- **PostgreSQL:** Testcontainers runs the migrations, the search, and eight readers borrowing the same book at once. Skipped when Docker is not running
- **Frontend:** Jasmine and Karma tests of the components, services, route guard and HTTP interceptor

GitHub Actions runs the backend and frontend builds and tests on every pull request and every push to `main`. The Docker image build runs the backend tests too.

## Architecture

### Overview

```mermaid
flowchart LR
    browser["Browser<br/>Angular 19"]
    api["REST API<br/>Spring Boot 3.4"]
    db[("PostgreSQL 15")]
    files[("Cover files<br/>uploads volume")]
    mail["SMTP server<br/>MailDev in development"]

    browser -- "JSON over HTTP, JWT in the Authorization header" --> api
    api -- "JPA / Hibernate" --> db
    api --> files
    api -- "activation code" --> mail
```

The frontend and the backend are two separate applications that share only the HTTP contract. The backend publishes it as an OpenAPI description, and the Angular API client is generated from it. The API keeps no session: each request carries its own token.

### Backend

The code in `book-network/` is organised by domain rather than by technical layer, so everything about a feature sits in one package.

| Package | Role |
|---|---|
| `auth` | Registration, account activation, login |
| `book` | Books: creation, editing, sharing, archiving, borrowing and returning |
| `history` | Loans, one row per borrowing |
| `feedback` | Ratings and reviews |
| `user`, `role` | Accounts, activation codes and roles |
| `security` | JWT creation and verification, access rules |
| `handler`, `exception` | Conversion of exceptions into HTTP answers |
| `file`, `email` | Cover checks and storage, activation emails |
| `common`, `config` | Audited base entity, page format, Spring beans |

Inside a domain, each class has one responsibility:

- The **controller** maps HTTP to Java, validates the request body and contains no business rule.
- The **service** holds the business rules, such as "you cannot borrow your own book".
- The **repository** contains the database queries.
- The **mapper** converts between entities and the request and response objects, so entities are never exposed by the API.

#### Path of a request

```mermaid
sequenceDiagram
    participant B as Browser
    participant F as JwtFilter
    participant C as BookController
    participant S as BookService
    participant R as Repositories

    B->>F: POST /books/borrow/12 with a JWT
    alt token invalid or expired
        F-->>B: 401
    else token valid
        F->>C: authenticated user
        C->>S: borrowBook(12, user)
        S->>R: load the book and its open loan
        alt unknown book
            S-->>B: 404
        else rule broken (own book, archived, already on loan)
            S-->>B: 400 with the reason
        else allowed
            S->>R: save the loan
            S-->>B: 200 with the loan id
        end
    end
```

Services signal problems with exceptions, and `GlobalExceptionHandler` is the only place that turns them into HTTP answers:

| Situation | Status |
|---|---|
| Invalid request body, or business rule broken | 400 |
| Token missing, invalid or expired, or wrong password | 401 |
| Entity not found, or private book of another reader | 404 |
| Cover larger than 5 MB | 413 |
| More than 10 failed logins or activation codes in 15 minutes from one address | 429 |
| Anything unexpected | 500 with a generic message; the details go to the server log |

#### Accounts

1. Registration stores a disabled account with a BCrypt password hash, and emails a 6-digit code in the background.
2. The code is valid for 15 minutes and works once. Using an expired code sends a new one.
3. Login returns a JWT signed with HMAC and valid for 24 hours.

#### One copy, one reader

Two readers can ask for the same book at the same moment, and both can pass the check in `BookService` before either loan is saved. The database has the last word: a partial unique index allows a single open loan per book, and the service turns its refusal into the usual "already borrowed" answer.

#### Lists without N+1 queries

A page of books costs the same number of SQL queries whatever its length. Owners are loaded with the books through an entity graph, and the database computes the average ratings and finds the current loans with one query each for the whole page. `BookListQueriesTest` counts the queries and fails if one is added per book.

#### Covers

An uploaded cover is accepted only if its first bytes are those of a JPG, PNG, GIF or WebP image. It is stored under a random name, and the API returns its path. Browsers load it like any other image and keep it in cache. These files are public to anyone who has the address, because an `<img>` tag cannot send a token; the random name is what protects them.

### Data model

```mermaid
erDiagram
    USER ||--o{ BOOK : owns
    USER ||--o{ LOAN : borrows
    BOOK ||--o{ LOAN : "is lent in"
    BOOK ||--o{ FEEDBACK : receives
    USER ||--o{ ACTIVATION_CODE : "is sent"
    USER }o--o{ ROLE : has

    BOOK {
        string title
        string isbn
        string bookCover "path of the file"
        boolean shareable
        boolean archived
    }
    LOAN {
        boolean returned
        boolean returnedApproved
    }
    FEEDBACK {
        double note
        string comment
    }
```

`LOAN` is the `BookTransactionHistory` entity and `ACTIVATION_CODE` is `Token`. Books, loans and reviews also record who created and changed them, and when, through JPA auditing.

Flyway manages the schema, with the migrations in `src/main/resources/db/migration`. Hibernate only checks that the entities match it.

A loan is never deleted. Its two flags describe where it stands:

```mermaid
stateDiagram-v2
    direction LR
    state "On loan" as loan
    state "Waiting for the owner" as waiting
    state "Closed" as closed
    [*] --> loan: reader borrows
    loan --> waiting: reader returns
    waiting --> closed: owner approves
    closed --> [*]
```

### Frontend

The code is in `book-network-ui/src/app/`.

| Folder | Role |
|---|---|
| `pages` | Login, registration and account activation, prerendered at build time |
| `modules/book` | Pages behind the login, loaded on demand and rendered in the browser because they need the token |
| `shared` | Components used across pages: covers, pagination, loading and error states, messages |
| `services` | API client generated by `npm run api-gen`, token storage, route guard and HTTP interceptor |

A route guard protects the book pages: a visitor without a valid token goes to the login page, then back to the page they asked for. It only makes navigation smoother; the API is what enforces access. The interceptor adds the token to API calls. When the API answers 401, it clears the token and opens the login page. Each page that loads data handles the same three states: loading, error with a retry button, and ready.

Colours, fonts and spacing are defined once, as CSS variables at the top of `src/styles.scss`.

### Technical choices

| Choice | Reason | Trade-off |
|---|---|---|
| JWT instead of server sessions | The API stays stateless | A token cannot be revoked before it expires |
| H2 for most tests, Testcontainers for the rest | The suite runs anywhere, and PostgreSQL features are tested on PostgreSQL | Two databases to keep in mind when writing a query |
| Failed attempts counted in memory | No extra service to run | Each API instance has its own counters, and a proxy must forward the client's address |
| Covers stored as files | The database stays small | Running several API instances would need shared storage |
