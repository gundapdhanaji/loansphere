# Loan Servicing — consolidated local study project

Java 21 / Spring Boot 3.5.6 / Angular 21 / PostgreSQL / Redis / Mailpit. This is an independent **modular monolith**, not a production payment system or a completed microservices deployment. Keep your existing source and database. Use a fresh database (`loan_servicing_consolidated`) and do not replace your tested local Redis files with this reconstruction without reviewing the differences.

## What was combined

- Base: `loan-servicing-current-updated.zip` (Broker submissions, Admin approval, five role-specific Angular routes, servicing calendar, loan terms/property/insurance, fake ACH, returns/NSF, lender and broker payouts).
- Old backend archives: retained original EMI calculator, property/insurance/lien model, note-rate versus lender-rate interest logic, grace-period late charges, and the rule that **all new late fees go to the servicer**, not lenders or brokers. No duplicate old entities or old flat payment packages were copied over the new ones.
- Previous financial reports patch: integrated directly into backend and frontend. Principal allocations reconcile using remaining funding balances; actual monthly history and projected future schedule are separate. Historical allocations remain unchanged.
- New mortgage/collateral: extends existing Property entity and DTO with appraisal date, recording number/date/jurisdiction and mortgage document reference. New Broker submissions and boarding require an address, positive appraised value and exactly one primary property. Existing API accepts multiple properties; Broker UI enters one primary property and optional insurance. Direct legacy Admin onboarding remains compatible; add properties through existing API. Collateral report shows aggregate appraisal, original LTV and current LTV calculated against stored appraisal (not a new market valuation). No document upload/storage or lien release workflow yet.
- Email records: old monolith only logged emails; previous Notification microservice contains SMTP, delivery history, retries and an outbox. Reused those concepts in a new local durable `notification.email_records` queue, with payment receipt, return and default notifications. Queue insert participates in the publishing transaction. Background worker sends via log simulation or SMTP, retries up to 5 attempts, and records status. Payment receipt/return use stable event keys. No SMTP operation occurs in the payment transaction. SMTP delivery can duplicate if a crash occurs after the server accepts mail but before the DB transaction commits; SENT is acceptance by SMTP, not proof of inbox delivery. Default log mode does not send real email.
- Security: the latest uploaded source did NOT contain the tested local Redis implementation. Reconstructed its session key/claim format, absolute JWT expiry (30 min), idle TTL (10 min), latest successful login wins, activity renewal, explicit logout and Admin account disable/enable. Reconstructed frontend polling, trusted user activity throttling and same-origin tab synchronization. These require real integration testing. Do not treat them as the exact locally tested implementation. Existing login remains username/password. Forgot/reset/change password and login OTP are not integrated yet.
- Reports UI: role-specific Reports navigation, loan selection, repayment, lender, servicer and collateral views, nested monthly rows, JSON download. Admin/CSR Email records page. API authorization still enforced on backend.

## 1. Prerequisites and fresh database

Install Java 21, Maven 3.9.x, Node 24 LTS (supported by Angular 21), PostgreSQL, Docker Desktop. In pgAdmin or psql connected to your local server create a NEW database:

```sql
CREATE DATABASE loan_servicing_consolidated;
```

Do not run this against production. Existing Redis on 6379 and Mailpit on 1025/8025 can be reused. Check `docker ps -a` and start your existing containers if stopped. If missing, create local test containers (only if the ports are free):

```powershell
docker run -d --name loan-dev-redis -p 127.0.0.1:6379:6379 redis:7-alpine
docker run -d --name loan-dev-mailpit -p 127.0.0.1:1025:1025 -p 127.0.0.1:8025:8025 axllent/mailpit:latest
```

If using shared Redis, only use this local project with its own JWT secret and disposable DB. Avoid flushing Redis globally. For independent Redis, map port 6380 and set REDIS_PORT=6380.

## 2. Backend startup (PowerShell)

From the extracted project's `backend` folder:

```powershell
$env:LOAN_DB_URL = 'jdbc:postgresql://localhost:5432/loan_servicing_consolidated'
$env:LOAN_DB_USER = 'postgres'
$env:LOAN_DB_PASSWORD = Read-Host 'Local PostgreSQL password'
$env:LOAN_ADMIN_PASSWORD = Read-Host 'New local admin password'
$env:LOAN_JWT_SECRET = ([guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N'))
$env:LOAN_SEED_DATA = 'false'
$env:LOAN_EMAIL_MODE = 'smtp'
$env:SESSION_IDLE_SECONDS = '600'
mvn clean test-compile
mvn test
mvn spring-boot:run '-Dspring-boot.run.profiles=local'
```

For IntelliJ, open `backend/pom.xml`, select JDK 21 and pass `--spring.profiles.active=local`, setting the same environment variables in Run Configuration. Keep the same local JWT secret across restarts if you want to preserve session compatibility. Log in again after changing secrets or database. No real credentials are supplied. `LOAN_EMAIL_MODE=log` is default if not set. Use only Mailpit for SMTP testing. For a QUICK disposable demo, set `LOAN_SEED_DATA=true` **before first startup of an empty database**; the original demo loader creates test users with password `password` and sample loans. It skips if an admin already exists, so do not switch a partially populated database into seed mode. To start from scratch use seed=false, admin@loan.local and the local admin password you set, then create roles via the UI and Swagger. No automatic loan jobs run under local profile. JPA ddl-auto update is for development only. Stop your older backend before starting this one on 8080.

Swagger: http://localhost:8080/swagger-ui/index.html
Mailpit: http://localhost:8025

## 3. Frontend startup (new PowerShell window)

```powershell
cd frontend
npm ci
npm start
```

Open http://localhost:4200. API base URL is in `frontend/src/app/core/services/api.config.ts`. Use an Angular-compatible Node version; do not copy old Windows node_modules or caches. If dependency installation fails, inspect the actual npm error first. If the older Angular process is running on port 4200, stop it.

## 4. First test (fresh demo loan)

1. Admin creates borrower (and a checking bank account), lender A/B, and broker using current admin screens or Swagger. Use actual profile IDs, not auth user IDs. Admin can create lenders/brokers with POST `/api/v1/lenders`, `/api/v1/brokers`. For seed mode use existing demo accounts. Loan terms must be from the originated contract.
2. Log in as Broker, open Submit loan. Enter borrower and lender IDs, a unique loan number, original principal $12,000, 12% note rate, 12 months, monthly P&I 0 (calculate), no escrow, no broker skim for this example, 5 grace days, 5% fee, minimum $25, two fundings $7,200 and $4,800 at 10% lender rate. Add property address, appraisal $20,000, lien priority 1, recording details, optional insurance. Set closing and due dates deliberately. Submit.
3. Admin Submissions -> review terms and board. Open Reports -> Mortgage and collateral. Original and current LTV initially 60%. Borrower principal $12,000; lender principal $7,200/$4,800.
4. On-time first EMI $1,066.19: principal $946.19, interest $120.00. Borrower remaining $11,053.81. Lender remaining $6,632.29/$4,421.52; entitlements $627.71/$418.48. Servicer spread $20.00. Check staff reconciliation difference zero. Use Local jobs to process pending payouts when eligible.
5. For an independent identical test loan after grace, fee $53.31, total $1,119.50. New late fees remain 100% servicer. Lender entitlements unchanged. Servicer entitlement $73.31 if no broker skim, other fees or escrow. The example late fee is a learning assumption, not a universal US mortgage rule. Existing charge-first waterfall requires full installment plus charges; it is not ready for real regulated mortgage servicing.
6. Check Admin/CSR Email records. In smtp mode check Mailpit for the payment receipt. In log mode record should be SIMULATED. Stop Mailpit before a new test payment, observe RETRY, restart it and observe SENT (up to five attempts, increasing delay). Record metadata only is exposed to staff; message body is stored in the local database but not returned by this listing.
7. Pay successive installments and inspect monthly reports; final projected payment may adjust cents. Test fake ACH return using an account ending in 0000 and Local jobs; verify principal restore and payout cancellation/clawback. Do not delete previous history.
8. Session verification: use separate browsers, login twice for the same user and check old JWT returns 401 and new returns 200. Use SESSION_IDLE_SECONDS=120 and a fresh login for idle test, restore 600 afterward. Call /auth/activity only when active; GET /auth/me does not renew idle TTL. Verify POST /auth/logout returns 204 and old JWT fails. Test account disable/enable and role/ownership boundaries. Redis outage should fail closed (503 for infrastructure failure); do not mistake it for logout. Test same-origin tabs, page refresh, stale 401 and logout propagation.

## 5. Report APIs (GET, JWT required)

| Endpoint | Authorized roles |
|---|---|
| `/api/v1/reports/loans/{loanId}/repayment` | ADMIN, CSR, loan-owner BORROWER |
| `/api/v1/reports/loans/{loanId}/lenders` | ADMIN, CSR, participating LENDER (own rows only) |
| `/api/v1/reports/loans/{loanId}/servicer` | ADMIN, CSR |
| `/api/v1/loans/{id}/collateral-report` | Users with existing loan access |
| `/api/v1/reports/email-records?page=0&size=25` | ADMIN, CSR |

The new Angular report screens support JSON export, not PDF/Excel yet. Reports are operational, per-loan; they are not an audited general ledger. Monthly history groups by installment due month and reflects currently posted payments; returned payments remain visible and are excluded from net principal. Future schedule is projected and not persisted. Actual payout status differs from the calculated entitlement. The fake provider's PAID means simulated acceptance, not actual settled cash.

## 6. Verification and limitations

- Actual comparison of both old ZIPs, newer ZIP and previous patch was performed. No named standalone report or persisted email history classes were found in the old monolith source; it has payment/disbursement histories and log notification listener. New reports and queue are explicit additions, not claimed to be old code.
- Angular `ngc --noEmit` succeeded using dependencies from the uploaded archive (existing optional-chain warnings only after cleanup). No browser E2E test or full Angular bundler build was run.
- Java 21 `javac` compiled all main Java sources **except AuthSessionStore.java** against archived dependency jars, with a temporary compile-only AuthSessionStore placeholder outside the project. The placeholder is NOT packaged. This verifies ordinary Java types, not Redis integration or Spring startup. Maven and spring-data-redis dependency were unavailable in the environment. Archived mail/support libraries were available for source type-check, not runtime verification.
- Ran the standalone main methods of `AllocationCheckTest`, `OutstandingReportCheckTest`, `PaymentMathCheckTest` after removing JUnit annotations in temporary copies: passed. Original test files are unchanged in the project. Full Maven suite, PostgreSQL schema creation, Redis operations, Swagger API, Mailpit and Spring/Angular runtime were NOT executed.
- New PostgreSQL schema `notification`, table `email_records`, `auth.users.token_version` and optional mortgage columns are created by local Hibernate/schema initialization. Test on a disposable DB. No migration against existing user data has been performed. Existing old/pending fee entitlements are not silently repriced.
- Persistent contractual installment schedule, transferred-loan opening balances, partial/suspense payments, out-of-order ACH return reconciliation, immutable month-end reports, document file storage/release and portfolio aging/export are future work. Multiple collateral properties via API; UI currently one. No actual cash transfers. Payment provider reconciliation and concurrency hardening are required before using real funds.
- Kafka, Eureka, distributed Saga, OAuth2/RS256, Resilience4j and service extraction are NOT wired into this build. Earlier Auth/Borrower/Notification service projects remain reference implementations; next phase is extracting and testing them, not running duplicate services against these tables. OTP/forgot/reset/change password are pending. This build remains local-only.
