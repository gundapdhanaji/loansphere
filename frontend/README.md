# Loan Servicing · Angular 21

This frontend uses the standalone Spring Boot Auth Service for email sign-in. Keep the existing frontend folder as a backup. No database migration or account setup happens in this frontend.

## Start on Windows

1. Start the standalone Auth Service on port 9000 with its local study database and email configuration. Use an enabled account with an inbox you control.
2. Stop any old Angular development server on port 4200. Extract this project into a new folder. Open PowerShell in the extracted `frontend` folder that contains `package.json`.
3. With Node 24 and npm installed, run the following commands.

```powershell
npm ci
npm start
```

Open [the sign-in page](http://localhost:4200/login). Use your application password. A successful request opens six code boxes. Enter the latest login code from email, including any leading zero, or paste all six digits into one box. Select **Verify & sign in** or press Enter. To request another code, choose **Back to sign in** and enter your password again. The form retains your email.

## Request flow

| Step | Auth Service request | Expected response |
| --- | --- | --- |
| Sign in | `POST /api/v1/auth/login` with `email` and `password` | `message` indicating an email was sent |
| Verify | `POST /api/v1/auth/verify-otp` with `email` and six-character `otp` | `token`, `userId`, `email`, `role`, `expiresIn` in seconds |

Angular forwards only these two paths to `http://127.0.0.1:9000` through `proxy.conf.json` when you use `npm start`. Restart the dev server after proxy changes. For a separately hosted build, route these two paths to Auth Service through the web server. No service API key or JWT signing secret belongs in Angular.

The UI tracks the Auth Service's five-minute OTP window. The server validates the code. After verification, Angular checks the response, maps `userId` to the existing application's `userid` field and opens the role home. A tab session survives a page reload. Sign out clears that tab. The standalone API does not expose the monolith's Redis activity, logout or token revocation endpoints.

| Verified role | Dashboard |
| --- | --- |
| ADMIN | `/admin/dashboard` |
| CSR | `/csr/dashboard` |
| BROKER | `/broker/dashboard` |
| BORROWER | `/borrower/dashboard` |
| LENDER | `/lender/dashboard` |

## Portfolio integration

Role pages and lending APIs retain the routes from the consolidated frontend. Portfolio calls still use `API_BASE_URL` in `src/app/core/services/api.config.ts`, initially `http://localhost:8080/api/v1`. The original Redis-backed monolith has a different session format from the standalone Auth Service. It can reject the new JWT. Login and dashboard routing work independently. If the portfolio API is offline or rejects the request, the dashboard reports unavailable data and hides totals. To load live data, the servicing backend or gateway must validate the Auth Service token and map the user to the right portfolio. Keep backend authorization and ownership checks in place.

## Follow the code in your IDE

1. Open `src/app/features/auth/login/login.component.ts`. Set breakpoints at `signIn()` and `verify()`.
2. In `src/app/core/services/auth-api.service.ts`, inspect the two POST calls. In `src/app/core/store/session.store.ts`, follow `verified()` and the session update. Never publish request bodies or tokens.
3. In `src/app/core/guards/auth.guard.ts`, inspect `roleHome()`. Test opening another role's dashboard and signing out.
4. Run `npm run build` to create the production bundle under `dist/loan-study/browser`.
