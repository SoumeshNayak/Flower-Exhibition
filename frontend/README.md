# Plant Lovers Association – Frontend

React + TypeScript + Vite. Runs entirely on a **mock API** (browser localStorage) until the Spring Boot backend is ready.

## Run
```bash
npm install
npm run dev      # http://localhost:5173
```

## Roles and routes
| Route | Who | What |
|---|---|---|
| `/register` | everyone | Login (email + Individual/Judge). Email OTP login. |
| `/registration` | Individual | Registration form, category picker, fee, confirmation with token number |
| `/judge-dashboard` | Judge | Token numbers (no names) in assigned categories + marks (0–10) |
| `/admin` | Admin | Registrations (email → token, edit, delete), Judges, Assign categories, Results (name + token) |

The role comes from the email, not the toggle: the admin email gets the admin dashboard whichever type is selected.

## Demo logins (mock mode, not shown in the UI)
- Admin: `admin@plantlovers.org` (either type), set in `MOCK_ADMIN_EMAILS` in `src/config.ts`
- Judges (choose *Judge*): `judge1@plantlovers.org`, `judge2@…`, `judge3@…`, seeded in `src/services/mockApi.ts`
- Individual: any email
- "Reset demo data" is on the admin dashboard.

## Fees (src/config.ts)
Individual: ₹0 for any number of entries. Institution & Nursery: ₹20 per selected entry (`FEE_PER_ENTRY`).

## Switching to Spring Boot
1. Create `.env` with `VITE_USE_MOCK=false` and `VITE_API_BASE_URL=http://localhost:8080/api`.
2. Adjust the paths in `src/services/httpApi.ts` to match your controllers. No page imports it directly; they use `src/services/index.ts`.
3. Login uses the email OTP (`/auth/request-otp` and `/auth/verify-otp`).
4. Return a `token` in the login response; it is sent as `Authorization: Bearer <token>`.

Contracts are the TypeScript types in `src/types.ts` and the `Api` interface in `src/services/types.ts`.
