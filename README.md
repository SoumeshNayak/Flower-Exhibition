# Flower Exhibition - Backend

Spring Boot REST API for a flower exhibition competition. Participants register and get a 4-digit token, judges score tokens from 0 to 10, and the admin approves judges and declares the winner by average score.

## Features

- **Email OTP login** for everyone, then a JWT that carries the role (PARTICIPANT, JUDGE, ADMIN)
- **Participants**
  - Individual: free, gets a token by email with a PDF attached
  - Organization: pays Rs 20 per plant through Razorpay, gets one token after the payment webhook confirms
- **Judges**: allowed in only after the admin approves their email. Search a token, give a score from 0 to 10, and edit it later
- **Admin**: approve or block judges, see the average per token, the ranking and the winner (ties are shown as co-winners)

## Tech stack

Java 17, Spring Boot 3, Spring Security (JWT), Spring Data JPA, MySQL, Razorpay Java SDK, OpenPDF, Spring Mail, Lombok, Maven

## Project structure

```
src/main/java/com/flower/exhibition
 ├── config       security and JWT filter
 ├── controller   REST endpoints
 ├── server       business logic (services)
 ├── repository   database access
 ├── entity       tables
 ├── dto          request and response objects
 ├── enums
 └── exception    global error handling
```

## Getting started

### Requirements

- Java 17
- MySQL 8
- A Gmail account with an app password (for OTP and token emails)
- A Razorpay account in test mode
- ngrok (only to test the Razorpay webhook locally)

### 1. Create the database

```sql
CREATE DATABASE flower_db;
```

Tables are created automatically on first start (`ddl-auto: update`).

### 2. Set the environment variables

Secrets are never stored in the code.

| Variable | What it is |
|---|---|
| `DB_PASSWORD` | MySQL password |
| `GOOGLE_APP_SECRET` | Gmail app password |
| `JWT_SECRET` | Random string, at least 32 characters |
| `RAZORPAY_KEY_ID` | Razorpay test key id |
| `RAZORPAY_KEY_SECRET` | Razorpay test key secret |
| `RAZORPAY_WEBHOOK_SECRET` | Must match the secret set on the Razorpay webhook |

Also set `app.admin-emails` and `spring.mail.username` in `src/main/resources/application.yml` to your own email.

### 3. Run

```
./mvnw spring-boot:run
```

The server starts on port **8081** (set in `application.properties`).

### 4. Test the Razorpay webhook locally

```
ngrok http 8081
```

In the Razorpay dashboard, add a webhook with the URL `https://<your-ngrok-domain>/api/payments/webhook`, the same secret as `RAZORPAY_WEBHOOK_SECRET`, and the events `payment.captured`, `payment.failed` and `payment_link.paid`.

## How it works

**Login:** `request-otp` (a judge email must already be approved) then `verify-otp`, which returns a JWT. Send it as `Authorization: Bearer <token>`. The admin logs in through the judge login using an email listed in `app.admin-emails`.

**Organization payment:** the server calculates the amount (`plantCount x fee`), creates a Razorpay order, and the user pays. Only the signed webhook creates the participant and the token, and it is safe to receive twice.

## API overview

| Area | Method and path | Role |
|---|---|---|
| Auth | `POST /api/auth/request-otp`, `POST /api/auth/verify-otp` | public |
| Participant | `POST /api/participant/register/individual` | PARTICIPANT |
| Participant | `POST /api/participant/register/organization/order` | PARTICIPANT |
| Participant | `POST /api/participant/payments/{orderId}/link` | PARTICIPANT |
| Participant | `GET /api/participant/payments/{orderId}/status` | PARTICIPANT |
| Participant | `GET /api/participant/org-fee` | PARTICIPANT |
| Judge | `GET /api/judge/tokens/{token}` | JUDGE |
| Judge | `POST /api/judge/reviews`, `GET /api/judge/reviews` | JUDGE |
| Admin | `POST /api/admin/judges/approve`, `POST /api/admin/judges/block`, `GET /api/admin/judges` | ADMIN |
| Admin | `GET /api/admin/results` | ADMIN |
| Payments | `POST /api/payments/webhook` | Razorpay (signature checked) |

Errors use one JSON shape: `{ "status": 409, "message": "..." }`. A missing or expired token returns 401, and a wrong role returns 403.

## Frontend

The React app (Vite + TypeScript) lives in `frontend/`. It needs the backend running on port 8081.

```
cd frontend
copy .env.example .env
npm install
npm run dev
```

It opens at http://localhost:5173. The API address is set in `frontend/.env` (`VITE_API_BASE_URL`). The backend allows this origin through `app.cors.allowed-origins`.

## Status

Working: login, judge approval, scoring, results, individual and organization registration.
In progress: categories (classes and subclasses) for tokens and judges, CORS for the React app, failed-payment testing, deployment.

## Notes

- `changes.md` records every change and who made it.
- This project is for learning and a live event, and Razorpay is used in test mode only.
