# Blood Donation - microservices backend

Your Spring Boot monolith split following TP2-TP5 (Eureka, Spring Cloud Gateway, OpenFeign, Actuator).
Java 17, Spring Boot 3.3.5, Spring Cloud 2023.0.3, Maven multi-module. **All configuration is in `application.properties`.**

The web site and the mobile app keep the same base URL and the same endpoints: **http://localhost:8081**
(the gateway now listens on the port the monolith used).

## Services

| Module | Port | Database | Role |
|---|---|---|---|
| `discovery-service` | 8761 | - | Eureka registry (dashboard: http://localhost:8761) |
| `api-gateway` | **8081** | - | Single entry point: routing, CORS, JWT check |
| `auth-service` | 8082 | `blood_auth` | Users, register / login (issues the JWT), account, user admin |
| `donor-service` | 8083 | `blood_donor` | Donor profiles |
| `hospital-service` | 8084 | `blood_hospital` | Hospital registration and admin verification, dashboard counters |
| `request-service` | 8085 | `blood_request` | Blood requests, offers, matching / dispatch |
| `audit-service` | 8086 | `blood_audit` | Audit trail of admin decisions |
| `common` | - | - | Shared enums, DTOs, security filter, error handler, Feign clients |

## Gateway routes (unchanged URLs)

| Path | Service |
|---|---|
| `/api/auth/**`, `/api/account/**`, `/api/admin/users/**` | auth-service |
| `/api/donor/profile/**` | donor-service |
| `/api/hospitals/requests/**`, `/api/hospitals/offers/**`, `/api/donor/requests/**`, `/api/donor/offers/**`, `/api/donor/donations/**`, `/api/admin/requests/**` | request-service |
| `/api/hospitals/**`, `/api/admin/hospitals/**`, `/api/admin/stats` | hospital-service |
| `/api/admin/audit/**` | audit-service |

## Test
See `TESTING.md`.

## Run

1. Start MySQL (WampServer, user `root`, empty password). The 5 databases are created automatically.
   No MySQL? add `-Dspring-boot.run.profiles=h2` (file H2 database in `./data`).
2. `mvn clean install -DskipTests` at the project root (once).
3. `run-all.bat` (Windows) or `./run-all.sh`, **or** start each class in STS in this order:
   `DiscoveryServiceApplication` -> `AuthServiceApplication` -> donor / hospital / audit -> `RequestServiceApplication` -> `ApiGatewayApplication`.
4. Check http://localhost:8761: the 6 services must be UP.

Demo accounts (seeded on an empty database; start **auth-service before hospital/request-service**, the demo data refers to its ids):
`admin@don.tn / Admin123`, `donor@don.tn / Donor123`, `hospital@don.tn / Hospital123` (verified hospital).

Test: `POST http://localhost:8081/api/auth/login` with `{"email":"admin@don.tn","password":"Admin123"}`, then call any endpoint with `Authorization: Bearer <token>`.

## How it works

- **Security**: only the gateway reads the JWT. It asks auth-service that the user exists and is ACTIVE (cached 10 s,
  `app.auth-cache-seconds`), then forwards `X-User-Id / -Role / -Email / -Name` plus the shared secret `X-Internal-Key`.
  Services trust those headers only when the key matches. `/internal/**` endpoints (service-to-service) need the key and
  are not routed by the gateway.
- **No cross-database foreign keys**: `Hospital.ownerId`, `DonorProfile.userId`, `RequestOffer.donorId`... are plain ids.
  `BloodRequest` stores a **copy of the hospital data** (name, address, phone, position) taken when it is published, so listing
  and searching requests needs no call to hospital-service (a verified hospital can no longer be edited, so it never goes stale).
- **Feign** (`common/.../client`): request-service -> donor-service (candidates), auth-service (account status of candidates, names of
  donors who accepted), hospital-service (verified hospital of the user). hospital-service -> auth-service (owner names, user counters).
  auth-service -> donor / request-service (cleanup when a donor deletes the account).
- **Audit**: admin actions call audit-service **before the commit**; if audit-service is down the action is rolled back.
- A downstream service that is down gives the client `503 A required service is temporarily unavailable`.

## Secrets (production)

Set the same `INTERNAL_KEY` for every service, and the same `JWT_SECRET` (>= 32 chars) for auth-service and api-gateway.
DB settings: `DB_HOST`, `DB_PORT`, `DB_USER`, `DB_PASSWORD`, `DB_NAME`. Eureka: `EUREKA_URL`.

## Not included

- Camunda (TP4): a natural candidate is the hospital approval flow (register -> admin review user task -> approve / reject).
- Resilience4j circuit breakers on the gateway routes.
- Automated tests.
- The project was written without access to Maven Central, so it has **not been compiled here**: run step 2 and tell me about any error.
