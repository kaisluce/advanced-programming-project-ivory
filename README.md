# Supply Chain

Advanced Programming project (M2).

This README covers the **server**: a Spring Boot application. The sign-in (`/api/v1/auth`) and user (`/api/users`) routes are available: see the [API documentation](docs/openapi/README.md).

## Structure

```
.
├── Server/                  # Spring Boot backend (Maven)
│   ├── pom.xml
│   ├── mvnw, mvnw.cmd
│   ├── docker-compose.yml   # Local PostgreSQL database and Mailpit (test mail server)
│   ├── .env.example         # Shared variables (Postgres, Prisma, Spring)
│   ├── package.json         # Prisma tooling (migrations only)
│   ├── prisma.config.ts
│   ├── prisma/
│   │   ├── schema.prisma    # Tables, keys and indexes
│   │   ├── migrations/      # 0_init (reference SQL schema), then generated migrations
│   │   └── seed/            # Fictional accounts, development only
│   └── src/
│       ├── main/java/supplychain/server/   # One package per domain (see below)
│       ├── main/resources/application.properties
│       ├── test/java/supplychain/server/ServerApplicationTests.java
│       └── test/resources/application.properties   # Test configuration (H2)
├── client/                  # React frontend (React Router, Vite, Tailwind)
│   └── app/
│       ├── api/             # Calls to the REST API
│       ├── components/      # Shared UI components
│       ├── features/        # One folder per backend domain (screens, components, hooks)
│       ├── hooks/           # Shared hooks
│       ├── lib/             # Helpers
│       ├── types/           # Shared TypeScript types (API DTOs)
│       ├── routes/          # Route modules, kept thin: they delegate to features/
│       ├── routes.ts        # Route table
│       └── root.tsx
├── docs/
│   ├── Cahier_des_charges_SCCC.md   # Specification
│   ├── The Project.pdf              # Course subject
│   ├── adr/                         # Architecture decision records
│   ├── openapi/                     # API contract, readable on GitHub (see its README)
│   └── uml/                         # PlantUML sources and PNG exports
└── README.md
```

### Backend packages

The backend is organised by domain, following the target architecture of the specification (§14.3):

```
supplychain.server
├── common          exception (business exceptions, ProblemDetail handler), pagination, correlation
├── auth            sign-in, sessions, account links, access rules (UC0)
├── user            users and roles (UC2)
├── referencedata   regions, sites, products, batches, suppliers, transport (UC4)
├── stock           stock visibility and movements (UC3, UC14)
├── order           orders (UC6)
├── replenishment   replenishment (option, UC1, UC15)
├── shipment        shipments and incoming deliveries (UC7, UC9)
├── recommendation  transport recommendation (UC13, UC10)
├── traceability    batch traceability
├── quality         quality issues (UC12)
├── recall          network-wide recalls (UC11)
├── alert           proactive alerts (UC5)
├── dashboard       dashboards (UC8)
├── audit           audit log and security dashboard (UC17)
└── legacy          legacy tool import and retirement (UC16)
```

Every business domain is split into the same sub-packages:

| Sub-package | Content |
|-------------|---------|
| `controller` | REST controllers: validate the input and translate it, no business rule |
| `service` | Business rules, transactions, user scope checks |
| `repository` | Spring Data JPA repositories |
| `dto` | Request and response records of the API |
| `domain` | JPA entities and enums |

A request always goes controller → service → repository: a controller never calls a repository, and every business rule, user scope included, is applied in the services. Each package has a `package-info.java` describing its scope; an empty sub-package holds a `.gitkeep`, to delete when its first class is added.

## Prerequisites

- **JDK 21** or newer. Check with:
  ```bash
  java -version
  ```
- **Maven is not required**: the project ships the Maven Wrapper (`mvnw` / `mvnw.cmd`), which downloads the right Maven version on first run.
- **Docker** (Docker Desktop) for the PostgreSQL database and Mailpit.
- **Node.js 20.19+, 22.12+ or 24+** for Prisma. Check with `node -v`.
- Ports **8080** (server), **5432** (PostgreSQL), **1025** and **8025** (Mailpit) must be free.

## Database

### How it works

| Role | Tool |
|------|------|
| Database | PostgreSQL 17, started by `docker compose` |
| Table structure and migrations | Prisma (`prisma/schema.prisma` → `prisma/migrations/`) |
| Data access from Java | Spring Data JPA (Hibernate) |

Prisma has no Java client: it is only used to describe the schema and to generate and apply the SQL migrations. The Java code reads and writes through JPA entities and Spring Data repositories.

The first migration, `prisma/migrations/0_init`, is the reference SQL schema (formerly `V1__schema.sql`). It also holds what Prisma cannot express: the `CHECK` constraints (allowed statuses, stock never negative, cold chain…), the triggers that make `audit_events`, `stock_movements` and `quality_decisions` append-only, the expression indexes (`lower(email)`…), the `DEFERRABLE` foreign key on `regions`, the grants of the `sccc_app` role and the default rows of `app_settings`. None of these appear in `schema.prisma`, but they do exist in the database.

Hibernate runs with `spring.jpa.hibernate.ddl-auto=validate`: it never creates or changes a table. At startup it checks that the entities match the tables created by Prisma, and refuses to start if they don't.

The connection variables live in `Server/.env`, read by `docker compose`, Prisma and Spring Boot alike. Without `.env`, all three use the same defaults as `.env.example`.

### First-time setup

```bash
cd Server
cp .env.example .env        # optional if the defaults are fine
docker compose up -d        # starts PostgreSQL and Mailpit
npm install                 # installs Prisma
npm run db:deploy           # applies the existing migrations
npm run db:seed             # optional: fictional accounts, development only
```

The seeded accounts and their shared password are listed at the top of `prisma/seed/dev-accounts.sql`. Never run it on a deployed database.

### Changing the schema

1. Edit `prisma/schema.prisma`.
2. `npm run db:migrate -- --name short_description`: generates the SQL in `prisma/migrations/` and applies it to the local database.
3. Create or update the matching JPA entity (see the conventions below).
4. Start the server: if the entity and the table don't match, Hibernate reports it at startup.
5. Commit `schema.prisma` **and** the generated migration folder.

To add a `CHECK` constraint, a trigger or an expression index, which Prisma does not generate:

1. `npm run db:migrate -- --create-only --name short_description`: generates the SQL without applying it.
2. Complete the generated `migration.sql`.
3. `npm run db:migrate`: applies the migration.

A new append-only table (like `audit_events`) or a new `legacy` table must also repeat the `REVOKE` / `GRANT` statements of section 15 of `0_init`.

Never edit a migration that has already been committed: Prisma detects the change and asks to reset the database. Fix it with a new migration instead.

After a `git pull` that brings new migrations: `npm run db:deploy`.

### Prisma ↔ JPA conventions

Columns are in `snake_case` (`@map` in the schema), which Spring Boot already derives from Java names (`expiryDate` → `expiry_date`). Tables are plural (`stock_movements`, `orders`…), whereas Spring would derive `stock_movement` from the class name: every entity must therefore name its table. Entities live in the `domain` sub-package of their module (here `supplychain.server.stock.domain`).

```java
@Entity
@Table(name = "stock_movements")
public class StockMovement { … }
```

| Prisma | Java (entity) | Note |
|--------|---------------|------|
| `BigInt @id @default(autoincrement())` | `Long` + `@GeneratedValue(strategy = GenerationType.IDENTITY)` | |
| `BigInt` / `Int` | `Long` / `Integer` | |
| `String @db.VarChar(n)` | `String` | |
| `String @db.Char(n)` | `String` + `@JdbcTypeCode(SqlTypes.CHAR)` | without the annotation, validation fails; `@Column(columnDefinition = "char(2)")` is not enough |
| `String` whose values are listed in `///` | Java enum + `@Enumerated(EnumType.STRING)` | in the database: `varchar` + `CHECK` |
| `DateTime @db.Timestamptz(6)` | `Instant` | `OffsetDateTime` and `LocalDateTime` also pass, but `Instant` matches the UTC storage |
| `DateTime @db.Date` | `LocalDate` | |
| `DateTime @db.Timestamp(6)` | `LocalDateTime` | only `legacy.lot_movements` |
| `Decimal @db.Decimal(p, s)` | `BigDecimal` | |
| `Json` | `String` or `Map<String, Object>` + `@JdbcTypeCode(SqlTypes.JSON)` | without the annotation, validation fails |
| `String @db.Inet` | `InetAddress`, or `String` + `@JdbcTypeCode(SqlTypes.INET)` | a plain `String` fails validation |
| `version BigInt @default(0)` | `@Version Long version` | optimistic locking |
| Prisma `enum` (avoid here) | `@Enumerated(EnumType.STRING)` + `@JdbcType(PostgreSQLEnumJdbcType.class)` | without `@JdbcType`, validation passes but inserts fail |

Watch out: some Prisma defaults are generated by Prisma Client, which the Java code does not use. `@updatedAt` **never** updates `updated_at` in the database: `@default(now())` fills it on insert, after that you need `@UpdateTimestamp` on the Java side. Likewise, `@default(uuid())` and `@default(cuid())` create no value in the database. On the other hand, `@default(now())` and `@default(autoincrement())` are handled by PostgreSQL.

**`Site` inheritance.** `site_type` has 4 values for 2 subtables (`DISTRIBUTION_CENTER` → `distribution_centers`; `PHARMACY`, `HOSPITAL`, `ONLINE` → `client_sites`). Map `Site` with `@Inheritance(strategy = InheritanceType.JOINED)` **without** `@DiscriminatorColumn`, and `DistributionCenter` / `ClientSite` with `@PrimaryKeyJoinColumn(name = "site_id")`. Hibernate then infers the subclass from the subtable that holds the row, and `siteType` stays a plain attribute that the code must keep consistent with the subclass. With `@DiscriminatorColumn(name = "site_type")`, Hibernate fails when it reads a `HOSPITAL` or `ONLINE` site, and it rejects `@DiscriminatorFormula` with `JOINED`.

### Commands

Run from `Server/`:

| Command | Effect |
|---------|--------|
| `docker compose up -d` / `docker compose down` | Starts / stops PostgreSQL and Mailpit (data is kept) |
| `docker compose down -v` | Stops them and **deletes** the data |
| `npm run db:migrate -- --name xxx` | Creates a migration from the schema and applies it |
| `npm run db:deploy` | Applies the migrations not yet run |
| `npm run db:status` | Shows the migration status |
| `npm run db:reset` | Empties the database and replays every migration |
| `npm run db:seed` | Creates the development accounts, or puts them back in their initial state |
| `npm run db:format` | Formats `schema.prisma` |
| `npm run db:studio` | Opens Prisma Studio to browse the data |

## Running the server

PostgreSQL must be running (`docker compose up -d`) and the migrations applied (`npm run db:deploy`).

From the repository root:

**macOS / Linux**
```bash
cd Server
./mvnw spring-boot:run
```

**Windows**
```powershell
cd Server
mvnw.cmd spring-boot:run
```

To run with the `dev` profile (session cookie accepted by Safari on `http://localhost`, detailed Spring Security logs), add the option below. It changes settings only, never the security rules, and must not be used on a deployed server.

```bash
./mvnw spring-boot:run "-Dspring-boot.run.profiles=dev"
```

> If `./mvnw` returns `permission denied`, make the script executable with `chmod +x mvnw`.

The server starts on <http://localhost:8080>. Until the security configuration of [ADR 0001](docs/adr/0001-sign-in-password-and-email-link.md) is written, Spring Security's defaults protect every route: this address shows Spring's default login page, and the console prints a generated password. That is expected: it confirms the server is running.

To stop it: `Ctrl + C`.

## Running the frontend

```bash
cd client
npm install
npm run dev
```

The app opens on <http://localhost:5173>. In development, Vite forwards every `/api` request to the server on port 8080, so start the server first. Sign-in follows [ADR 0001](docs/adr/0001-sign-in-password-and-email-link.md): after the password, open the link sent by e-mail, which Mailpit shows on <http://localhost:8025>.

## Running the tests

```bash
cd Server
./mvnw test
```

The tests use an in-memory H2 database (`src/test/resources/application.properties`, which replaces the main configuration during tests). They need neither Docker, nor `.env`, nor Prisma: Hibernate creates the tables from the entities.

## Building the JAR

```bash
cd Server
./mvnw clean package
java -jar target/Server-0.0.1-SNAPSHOT.jar
```

## Configuration

The configuration lives in `Server/src/main/resources/application.properties`. For example, to change the port:

```properties
server.port=9090
```

The database connection settings come from `Server/.env` (see `.env.example`). A system environment variable takes precedence over `.env`.

### E-mails in development

`docker compose up -d` also starts [Mailpit](https://mailpit.axllent.org/), which catches every e-mail the server sends (sign-in links, activation…): nothing reaches a real mailbox. Read them on <http://localhost:8025>. The settings (`MAIL_HOST`, `MAIL_PORT`, `MAIL_FROM`, `APP_FRONTEND_URL`) are in `.env.example`.

The session cookie is `Secure`: Chrome and Firefox accept it on `http://localhost`, Safari does not. If you develop with Safari, run the server with the `dev` profile, or set `SESSION_COOKIE_SECURE=false` in your own `Server/.env`, never in production.

## Stack

| Component   | Version |
|-------------|---------|
| Java        | 21      |
| Spring Boot | 4.2.0   |
| Build       | Maven (wrapper) |
| Database    | PostgreSQL 17 (Docker) |
| ORM         | Spring Data JPA / Hibernate 7.4 |
| Migrations  | Prisma 7.10 |
| Security    | Spring Security, Spring Session JDBC |
| Mail (dev)  | Mailpit (Docker) |
| Test database | H2 (in-memory) |
