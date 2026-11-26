# How to test (in this order)

All calls go to the gateway: **http://localhost:8081**. Header for protected calls: `Authorization: Bearer <token>`.

## 1. Services are up
Open http://localhost:8761 -> AUTH-SERVICE, DONOR-SERVICE, HOSPITAL-SERVICE, REQUEST-SERVICE, AUDIT-SERVICE, API-GATEWAY all **UP**.
Wrong? see "Problems" at the end.

## 2. Backend alone (Postman)
| # | Request | Expected |
|---|---|---|
| 1 | `POST /api/auth/login` `{"email":"admin@don.tn","password":"Admin123"}` | 200 + token (copy it as ADMIN) |
| 2 | `GET /api/admin/stats` (ADMIN) | 200 counters (hospital-service -> auth-service) |
| 3 | `GET /api/admin/users` (ADMIN) | 200 page of users |
| 4 | `GET /api/admin/users` **without** token | 401 |
| 5 | login `hospital@don.tn / Hospital123` -> token HOSP | 200 |
| 6 | `GET /api/hospitals/mine` (HOSP) | 200 hospital VERIFIED |
| 7 | login `donor@don.tn / Donor123` -> token DONOR, then `PUT /api/donor/profile` `{"bloodGroup":"O_NEG","birthDate":"1998-05-12","gender":"FEMALE","latitude":36.80,"longitude":10.17,"available":true}` | 200 |
| 8 | `POST /api/hospitals/requests` (HOSP) `{"bloodGroup":"O_NEG","unitsNeeded":1,"urgency":"URGENT","neededBy":"<date in the future>","notes":"test"}` | 201, and an offer is sent to the donor |
| 9 | `GET /api/donor/offers/pending` (DONOR) | 1 offer -> note its `id` |
| 10 | `POST /api/donor/offers/{id}/accept` (DONOR) | 204 |
| 11 | `GET /api/hospitals/requests/offers` (HOSP) | offer ACCEPTED with donor name, phone, position |
| 12 | `POST /api/hospitals/offers/{id}/confirm-donation` (HOSP) `{"donationDate":"<today>"}` | 204; request becomes FULFILLED (1 unit needed) |
| 13 | `GET /api/donor/donations` (DONOR) | the donation |
| 14 | `GET /api/admin/audit` (ADMIN) | (empty until you approve/reject/block/cancel something) |
| 15 | register a new hospital: `POST /api/auth/register` `{"fullName":"Test Staff","email":"t@test.tn","phone":"+21620111222","password":"Test12345","consentGiven":true,"role":"HOSPITAL_STAFF"}`, login, `POST /api/hospitals` `{"name":"Test Clinic","address":"Tunis","latitude":36.8,"longitude":10.1,"phone":"71000000"}` | 201 PENDING |
| 16 | `POST /api/admin/hospitals/{id}/decision` (ADMIN) `{"decision":"APPROVE"}` | 200 VERIFIED; then `GET /api/admin/audit` shows HOSPITAL_APPROVED |
| 17 | `POST /api/auth/login` as donor, copy `refreshToken`, then `POST /api/auth/refresh` `{"refreshToken":"<value>"}` | 200 with a new `token` and a new `refreshToken` |
| 18 | `GET /api/donor/profile` with the **refresh** token as Bearer | 401 (a refresh token is refused as an access token) |

## 3. Web site
In the Angular project: `npm install` then `npm start` (http://localhost:5173, `/api` is proxied to 8081).
Log in as `hospital@don.tn` -> publish a request; as `admin@don.tn` -> approve a hospital, block a user, cancel a request, export CSV, see audit.

## 4. Mobile
`gradle.properties`: `fakeBackend=false` and `apiBaseUrl`:
- emulator: `http://10.0.2.2:8081/`
- real phone: `http://<IP of your PC>:8081/` (same Wi-Fi; `ipconfig` -> IPv4). Allow port 8081 in Windows Firewall.
Log in as `donor@don.tn / Donor123`: set the profile, receive the offer, accept it, then confirm the donation on the web site and see it in the donation history.

## Problems
- A service is missing in Eureka: start order (discovery first), or its database cannot be created (check MySQL / user / password).
- `401` on everything: JWT_SECRET or INTERNAL_KEY differs between services (they must be identical), or the token expired (2 h).
- `503`: one of the services is stopped (see the console of the service named in the log).
- Web: CORS error -> use `npm start` (proxy) or open the site from `http://localhost:<port>`.
- Mobile "cannot reach the server": wrong IP, firewall, or phone not on the same network.
- Demo data missing in hospital / request service: start auth-service first on an empty database (drop the 5 `blood_*` databases and restart).
