# Don du Sang Tunisie — Web frontend (Angular 19)

Site for hospital staff and administrators. Donors use the Android app.

## Run
```
npm install
npm start            # http://localhost:5173 ; /api is proxied to http://localhost:8081
```
Another backend address: `API_TARGET=http://host:8081 npm start` (see `proxy.conf.js`).

## Build
```
npm run build        # output: dist/blood-donation-frontend/browser
```
Serve that folder behind the same host as the API (or a reverse proxy that forwards `/api` to Spring Boot), with a fallback to `index.html` for Angular routes.

## Structure
- `src/app/core`    : session (localStorage), `ApiService` (HttpClient wrapper), JWT interceptor (logout on 401), `AuthService`, route guards
- `src/app/shared`  : alert, field, badges, pagination, SVG timeline chart, auth shell
- `src/app/layout`  : top bar + outlet
- `src/app/pages`   : login, register, account, hospital home, hospital requests (with **Confirm donation**), admin hospitals / requests / users / audit, mobile-only
- Routes are lazy-loaded (`app.routes.ts`); `styles.css` is unchanged from the React version.

## Sprint 3
Hospital requests page: each donor who accepted has a date + **Confirm donation** button
(`POST /api/hospitals/offers/{offerId}/confirm-donation`). It becomes a "Donation confirmed" badge
(`donationConfirmed` in `GET /api/hospitals/requests/offers`).
