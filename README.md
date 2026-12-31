# DeltaCare Healthcare Management (EHR Platform)

**DeltaCare Healthcare Management** is a multi-tenant, white-label Electronic Health Record (EHR) backend platform built with **Java 25**, **Spring Boot 4.1.0**, and **Spring Cloud 2025.1.2** microservices. It provides isolated tenant onboarding, OIDC/JWT authentication via Keycloak, centralized Liquibase schema management, white-label branding & portal configuration, provider scheduling, patient records & appointments, and extensible partner integrations behind a single API Gateway.

---

## Key Features

- **Multi-Tenant Architecture**: Supports dedicated PostgreSQL schema-per-tenant isolation (`tenant_<normalized_code>`, default) or shared-schema discriminator mode (`tenant_id`), configurable via `LIQUIBASE_TENANT_STRATEGY`.
- **White-Label Portals & Branding**: Manage tenant branding, portal configurations, facilities, tenant directories, and public branding resolution for custom tenant portals.
- **Identity & Access Management (IAM)**: Keycloak OAuth2/OIDC integration (`deltacare` realm) with Spring Security JWT resource servers, multi-tenant login/registration, token refresh, logout, admin/user CRUD, and soft-delete support.
- **Provider Management & Scheduling**: Provider profiles (NPI, credentials, licenses, specialty, department, telehealth flags), weekly availability slots, dashboard summaries, and a public provider directory.
- **Patient Portal & Appointments**: Patient profiles (MRN, demographics, blood group, allergies, insurance, emergency contacts), self-service profile updates, appointment booking, appointment status lifecycle, and dashboard summaries.
- **Centralized Database Migrations**: All master and tenant Liquibase changelogs are centralized in `admin-service` with execution tracking and migration history APIs.
- **Service Discovery & Routing**: Netflix Eureka service registry, Spring Cloud Gateway (WebMVC) unified entry point, and OpenFeign inter-service clients.
- **Partner Integrations**: Dedicated service exposing registered third-party healthcare partner providers.

---

## Architecture

```mermaid
flowchart LR
    Client["Web / Mobile / Postman Clients"] --> GW["gateway-service (:8082)"]
    GW --> AUTH["auth-service (:8081)"]
    GW --> ADMIN["admin-service (:8085)"]
    GW --> PROV["provider-service (:8083)"]
    GW --> PAT["patient-service (:8084)"]
    GW --> PART["partner-integration-service (:8086)"]

    AUTH -.->|OpenFeign| ADMIN
    PROV -.->|OpenFeign| ADMIN
    PROV -.->|OpenFeign| AUTH
    PAT -.->|OpenFeign| ADMIN
    PAT -.->|OpenFeign| AUTH
    PAT -.->|OpenFeign| PROV

    AUTH --> KC["Keycloak OIDC (:8090)"]
    ADMIN --> PG[("PostgreSQL 16 (:5432)\nhealthcare_db")]
    AUTH --> PG
    PROV --> PG
    PAT --> PG
    KC --> KCPG[("PostgreSQL 16 (:5433)\nkeycloak")]

    DISC["discovery-service / Eureka (:8761)"]
    GW -.-> DISC
    AUTH -.-> DISC
    ADMIN -.-> DISC
    PROV -.-> DISC
    PAT -.-> DISC
    PART -.-> DISC
```

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language & Runtime | Java 25 |
| Framework | Spring Boot 4.1.0, Spring Cloud 2025.1.2 |
| Security & IAM | Spring Security OAuth2 Resource Server, Keycloak 26.2.5 (OIDC/JWT) |
| API Gateway & Discovery | Spring Cloud Gateway (WebMVC), Netflix Eureka, OpenFeign |
| Database & Migrations | PostgreSQL 16, Spring Data JPA (Hibernate), Liquibase |
| Monitoring | Spring Boot Actuator (`/actuator/health`, `/actuator/info`) |
| Build & Tooling | Maven Wrapper (`mvnw` / `mvnw.cmd`), Lombok, H2 (tests) |
| Infrastructure | Docker Compose, Postman v2.1.0 collections |

---

## Microservices & Ports

| Service | Default Port | Gateway Routes (`:8082`) | Responsibility |
| --- | :---: | --- | --- |
| `discovery-service` | `8761` | Direct (`http://localhost:8761`) | Eureka service registry |
| `gateway-service` | `8082` | Entry point (`/actuator/**`) | Unified API Gateway & load-balanced routing |
| `auth-service` | `8081` | `/api/v1/auth/**`, `/api/v1/company/**`, `/api/v1/admin/users/**`, `/api/v1/admin/admins/**` | Authentication, Keycloak sync, tenant onboarding, admin & user management |
| `admin-service` | `8085` | `/api/v1/admin/migrations/**`, `/api/v1/admin/branding/**`, `/api/v1/admin/company/**`, `/api/v1/admin/dashboard/**`, `/api/v1/public/branding/**` | Centralized Liquibase migrations, white-label branding, portals, facilities, directory, dashboard |
| `provider-service` | `8083` | `/api/v1/providers/**`, `/api/v1/public/providers/**` | Provider profiles, weekly availability, portal context, public directory |
| `patient-service` | `8084` | `/api/v1/patients/**` | Patient profiles, MRN records, appointments, portal context |
| `partner-integration-service` | `8086` | `/api/v1/integrations/**` | Third-party partner integration registry & providers |
| `core-service` | — | — | Shared module (no standalone HTTP endpoints) |

### Infrastructure Containers

| Component | Default Port | Database / Notes |
| --- | :---: | --- |
| PostgreSQL (`healthcare-postgres`) | `5432` | Database `healthcare_db`, seeded via `docker/postgres/init/` |
| Keycloak (`keycloak`) | `8090` | Realm `deltacare`, client `deltacare-auth-client` |
| Keycloak DB (`keycloak-postgres`) | `5433` | Database `keycloak` |

---

## Repository Structure

```text
deltacare-healthcare-management/
├── admin-service/                 # White-label branding, portals, facilities, dashboard, Liquibase migrations
├── auth-service/                  # Multi-tenant auth, Keycloak integration, tenants, admins & users
├── core-service/                  # Shared library module
├── discovery-service/             # Eureka discovery server
├── gateway-service/               # Spring Cloud Gateway (WebMVC)
├── partner-integration-service/   # Registered 3rd-party partner integrations
├── patient-service/               # Patient profiles & appointment management
├── provider-service/              # Provider profiles, availability & public directory
├── docker/
│   ├── keycloak/                  # Keycloak Docker Compose & deltacare-realm.json
│   └── postgres/                  # PostgreSQL Docker Compose & init SQL scripts
├── postman/                       # Master & per-service Postman collections and environments
└── README.md
```

---

## API Overview

All application endpoints are routed through `gateway-service` on `http://localhost:8082` (or directly on each service port).

- **Authentication & Tenants (`auth-service`)**
  - `/api/v1/auth` — `POST /login`, `POST /register/patient`, `POST /refresh`, `POST /logout`, `POST /forgot-password`, `GET /password-token/validate`, `POST /set-password`, `POST /reset-password`, `GET /me`
  - `/api/v1/company` — Tenant creation (with optional `initialAdmin` auto-invite), listing, lookup by ID or code, update, status toggle
  - `/api/v1/users/patients` — Role-scoped patient login account provisioning (`SUPER_ADMIN`, `ADMIN`, `PROVIDER`, `STAFF`, `RECEPTIONIST`) & `POST /{id}/resend-invite`
  - `/api/v1/admin/admins` — Admin account CRUD, optional-password email invite, `POST /{id}/resend-invite`, status toggle, password update, soft delete
  - `/api/v1/admin/users` — User account CRUD, optional-password email invite, `POST /{id}/resend-invite`, status toggle, password update, soft delete
- **Administration, White-Label & Migrations (`admin-service`)**
  - `/api/v1/admin/dashboard/summary` — Admin dashboard summary
  - `/api/v1/admin/migrations` — `POST /apply-all`, `POST /company/{tenantId}/apply`, migration history lookup
  - `/api/v1/admin/branding` — Tenant branding CRUD & status management
  - `/api/v1/admin/company` — Tenant directory & overview endpoints
  - `/api/v1/admin/company/{tenantId}/bootstrap` — Tenant portal bootstrap
  - `/api/v1/admin/company/{tenantId}/facilities` — Tenant facility CRUD & status management
  - `/api/v1/admin/company/{tenantId}/portals` — Portal configuration CRUD, status toggle & initialization
  - `/api/v1/public/branding` — Public branding & portal resolution (`/resolve`, `/resolve-portal`, `/company/{tenantCode}`)
- **Providers (`provider-service`)**
  - `/api/v1/providers` — Portal context, dashboard summary, provider CRUD (with optional-password email invite when `provisionLoginAccount: true`), `POST /{id}/resend-invite`, `/me` self-service, status toggle, soft delete, weekly availability management
  - `/api/v1/public/providers` — Public provider listing
- **Patients (`patient-service`)**
  - `/api/v1/patients` — Portal context, dashboard summary, patient CRUD (with optional-password email invite when `provisionLoginAccount: true`, usable by `PROVIDER`, `STAFF`, `RECEPTIONIST`, `ADMIN`, `SUPER_ADMIN`), `POST /{id}/resend-invite`, `/me` self-service, status toggle, soft delete, appointment booking & status updates
- **Partner Integrations (`partner-integration-service`)**
  - `/api/v1/integrations/providers` — List registered partner integrations

---

## Prerequisites

- **JDK 25**
- **Docker & Docker Compose**
- **Git**
- *(Optional)* **Postman** (Desktop or Web) for API testing

---

## Local Setup & Running the Platform

### 1. Start PostgreSQL

Start PostgreSQL first so it creates the shared `healthcare-network` Docker network and initializes the master database:

```bash
cd docker/postgres
docker compose up -d
```

### 2. Start Keycloak & Mailpit (Free Local Email Inbox)

Start Keycloak and its PostgreSQL database (attaches to the external `healthcare-network`):

```bash
cd docker/keycloak
docker compose up -d
```

Start Mailpit (free open-source local SMTP server & web inbox UI at `http://localhost:8025` for testing invite and password-reset emails):

```bash
cd docker/mailpit
docker compose up -d
```

> Import `docker/keycloak/deltacare-realm.json` in the Keycloak Admin Console (`http://localhost:8090`, local dev admin `admin` / `admin`) if the `deltacare` realm is not yet configured.

### 3. Start the Microservices (in order)

Run each command from its service directory in separate terminals. On Windows PowerShell, replace `./mvnw` with `.\mvnw.cmd`.

1. **Discovery Service (`:8761`)**
   ```bash
   cd discovery-service && ./mvnw spring-boot:run
   ```
2. **Admin Service (`:8085`)** *(applies centralized Liquibase master migrations on startup)*
   ```bash
   cd admin-service && ./mvnw spring-boot:run
   ```
3. **Auth Service (`:8081`)**
   ```bash
   cd auth-service && ./mvnw spring-boot:run
   ```
4. **Partner Integration Service (`:8086`)**
   ```bash
   cd partner-integration-service && ./mvnw spring-boot:run
   ```
5. **Provider Service (`:8083`)**
   ```bash
   cd provider-service && ./mvnw spring-boot:run
   ```
6. **Patient Service (`:8084`)**
   ```bash
   cd patient-service && ./mvnw spring-boot:run
   ```
7. **Gateway Service (`:8082`)**
   ```bash
   cd gateway-service && ./mvnw spring-boot:run
   ```

> **Note:** On Windows PowerShell 5.1, run `cd` and `.\mvnw.cmd spring-boot:run` on separate lines or separated by `;`.

### 4. Verify Services

- Eureka Dashboard: `http://localhost:8761`
- Gateway Health: `http://localhost:8082/actuator/health`
- Individual Service Health: `http://localhost:<port>/actuator/health`

---

## Local Development Defaults

> **Warning:** The values below are strictly for local development and testing. Override them with secure secrets in staging and production environments.

- **Seeded `SUPER_ADMIN` (`PLATFORM` tenant)**: `superadmin` / `SuperAdmin@123`
- **PostgreSQL (`healthcare_db`)**: `postgres` / `postgres` on `localhost:5432`
- **Keycloak Admin Console**: `admin` / `admin` on `http://localhost:8090`
- **Keycloak Client**: `deltacare-auth-client` (realm: `deltacare`)

---

## Testing APIs with Postman

Ready-to-import Postman v2.1.0 collections and environments are available under [`postman/`](postman/README.md):

- `postman/DeltaCare-Healthcare-Management.postman_collection.json` — Master folder-wise collection across all services
- `postman/DeltaCare-Local-Gateway.postman_environment.json` — Recommended environment routed through `gateway-service` (`:8082`)
- `postman/DeltaCare-Local-Direct.postman_environment.json` — Direct per-service port environment
- `postman/services/` — Standalone per-service collections for all 7 runnable services

See [`postman/README.md`](postman/README.md) for step-by-step import and token-automation instructions.

---

## Common Environment Variables

| Variable | Default | Description |
| --- | --- | --- |
| `SERVER_PORT` | Service default | Overrides HTTP server port |
| `DB_URL` | `jdbc:postgresql://localhost:5432/healthcare_db` | PostgreSQL JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` / `postgres` | Database credentials |
| `DDL_AUTO` | `validate` | Hibernate schema validation mode |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | Eureka registry URL |
| `KEYCLOAK_ENABLED` | `true` | Enables Keycloak integration in `auth-service` |
| `KEYCLOAK_SERVER_URL` | `http://localhost:8090` | Keycloak base URL |
| `KEYCLOAK_REALM` | `deltacare` | Keycloak realm name |
| `KEYCLOAK_JWK_SET_URI` | `http://localhost:8090/realms/deltacare/protocol/openid-connect/certs` | JWT JWK Set URI |
| `LIQUIBASE_ENABLED` | `true` | Enables Liquibase migrations in `admin-service` |
| `LIQUIBASE_TENANT_STRATEGY` | `schema` | `schema` (per-tenant schema) or `discriminator` (shared schema) |
| `LIQUIBASE_TENANT_SCHEMA_PREFIX` | `tenant_` | Prefix for dedicated tenant schemas |
| `AUTO_PROVISION_TENANT_SCHEMA` | `true` | Auto-provisions tenant schema from `auth-service` via Feign |
| `EMAIL_ENABLED` | `true` | Enables outbound invite / password-reset emails in `auth-service` |
| `EMAIL_FAIL_ON_ERROR` | `false` | If `false`, user creation succeeds even if SMTP is temporarily unreachable |
| `SMTP_HOST` / `SMTP_PORT` | `localhost` / `1025` | SMTP server (defaults to local Mailpit; swap for Brevo, Resend SMTP, Gmail App Password, or Mailtrap) |
| `SMTP_USERNAME` / `SMTP_PASSWORD` | *(empty)* | SMTP relay credentials |
| `SMTP_AUTH` / `SMTP_STARTTLS` | `false` / `false` | Set both to `true` for cloud SMTP providers (e.g. Brevo `smtp-relay.brevo.com:587`, Gmail `smtp.gmail.com:587`) |
| `MAIL_FROM_ADDRESS` | `noreply@deltacare.local` | Sender email address |
| `MAIL_PORTAL_BASE_URL` | `http://localhost:3000` | Fallback base URL when building portal links |
| `INVITE_TOKEN_TTL_HOURS` | `72` | Expiry for onboarding set-password links |
| `RESET_TOKEN_TTL_MINUTES` | `60` | Expiry for forgot-password reset links |

---

## Building & Running Tests

Each service builds and tests independently using its Maven Wrapper:

```bash
cd <service-name>
./mvnw test
./mvnw clean package
```

On Windows PowerShell:

```powershell
cd <service-name>
.\mvnw.cmd test
.\mvnw.cmd clean package
```
