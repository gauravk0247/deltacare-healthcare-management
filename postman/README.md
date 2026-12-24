# DeltaCare Healthcare Management — Postman Collections

Ready-to-import Postman **v2.1.0** collections and environments for all DeltaCare microservices.

## Folder Structure

```text
postman/
├── DeltaCare-Healthcare-Management.postman_collection.json   # Master folder-wise collection (all services)
├── DeltaCare-Local-Gateway.postman_environment.json          # Recommended: routes APIs via gateway-service (:8082)
├── DeltaCare-Local-Direct.postman_environment.json           # Optional: hits each service directly on its own port
├── services/                                                 # Standalone per-service collections
│   ├── auth-service.postman_collection.json
│   ├── admin-service.postman_collection.json
│   ├── partner-integration-service.postman_collection.json
│   ├── gateway-service.postman_collection.json
│   └── discovery-service.postman_collection.json
└── README.md
```

## How to Import into Postman

1. Open **Postman** (Desktop or Web).
2. Click **Import** (top-left, next to your workspace name).
3. Drag and drop (or click **files** to browse) and select:
   - `postman/DeltaCare-Healthcare-Management.postman_collection.json`
   - `postman/DeltaCare-Local-Gateway.postman_environment.json`
   - *(Optional)* `postman/DeltaCare-Local-Direct.postman_environment.json` if you want to bypass the gateway and hit each service directly.
   - *(Optional)* Any individual file in `postman/services/` if you prefer separate collections per service instead of folders.
4. Click **Import**.
5. In the **top-right environment dropdown**, select **`DeltaCare - Local (Gateway)`**.

> **Tip:** If you prefer separate collections per service in Postman, import all `.json` files inside `postman/services/` instead of (or alongside) the master collection.

## How to Use (Quick Start)

1. Make sure PostgreSQL, Keycloak (`8090`), `discovery-service` (`8761`), `auth-service` (`8081`), `admin-service` (`8085`), `partner-integration-service` (`8086`), and `gateway-service` (`8082`) are running.
2. Open **DeltaCare Healthcare Management API → auth-service → Auth → Login (Save Tokens)**.
3. Click **Send**.
   - Seeded `SUPER_ADMIN` credentials: `superadmin` / `SuperAdmin@123` (`tenantId`: `PLATFORM`).
   - A post-response script automatically saves `accessToken` and `refreshToken` into your active environment and collection variables.
4. Every protected endpoint inherits **Bearer Token** auth (`{{accessToken}}`) automatically.
5. Creating a **Tenant**, **Admin Account**, or **User** automatically saves `{{tenantId}}`, `{{tenantCode}}`, `{{adminId}}`, and `{{userId}}` for follow-up `GET`/`PUT`/`PATCH`/`DELETE` requests.
6. Running **List Migration History** automatically saves the first record ID to `{{migrationHistoryId}}`.

## Service & Port Reference

| Service | Direct Port | Gateway Route (`:8082`) | Status |
|---|---|---|---|
| `gateway-service` | `8082` | Entry point (`/actuator/**`) | Active |
| `auth-service` | `8081` | `/api/v1/auth/**`, `/api/v1/tenants/**`, `/api/v1/admin/users/**`, `/api/v1/admin/admins/**` | Active |
| `admin-service` | `8085` | `/api/v1/admin/migrations/**`, `/api/v1/admin/branding/**`, `/api/v1/admin/tenants/**`, `/api/v1/admin/dashboard/**`, `/api/v1/public/branding/**` | Active |
| `partner-integration-service` | `8086` | `/api/v1/integrations/**` | Active |
| `discovery-service` (Eureka) | `8761` | Direct (`/eureka/apps`) | Active |
| `provider-service` | `8083` | `/api/v1/providers/**`, `/api/v1/public/providers/**` | Active |
| `patient-service` | `8084` | `/api/v1/patients/**` | Active |
| `core-service` | — | — | Shared library (no REST endpoints) |
| Keycloak (OIDC) | `8090` | Direct (`/realms/deltacare/...`) | Identity provider |
