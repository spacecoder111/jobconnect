# JobConnect — Production Job Portal, ATS Resume Optimizer & Career SaaS

Full-stack, mobile-first career SaaS application built with **Java 21 + Spring Boot 3.4**, **MySQL 8 + Flyway**, **React 18 + TypeScript + Tailwind CSS**, **Apache PDFBox**, **OpenPDF**, **Razorpay**, **Google OAuth2**, **SMTP Email OTP**, and configurable **Gemini / OpenAI** AI tooling.

---

## Architecture Highlights
- **Authentication & Security:**
  - BCrypt (cost 12) password hashing + strong password validation.
  - Real 6-digit Email OTP verification (`verification_tokens` hashed with SHA-256 + pepper, 10-min expiry, 5-attempt cap).
  - Forgot / Reset password flow revoking all active refresh tokens.
  - Dual-token auth: 15-minute in-memory JWT access token + HttpOnly `SameSite=Lax` Refresh Token with rotation & **reuse detection** stored in MySQL (`refresh_tokens`).
  - Optional Google OAuth2 login (`GET /oauth2/authorization/google`) linked safely without exposing JWTs in URLs.
  - IP-based rate limiting on auth, payment, and general endpoints.
- **Monetization (Razorpay):**
  - Real order creation (`POST /api/payments/create-order`).
  - HMAC-SHA256 constant-time signature verification (`POST /api/payments/verify`).
  - Idempotent webhook handler (`POST /api/webhooks/razorpay`) with pessimistic row locking and `webhook_events` deduplication.
  - Downloadable OpenPDF invoice receipts (`GET /api/payments/{id}/invoice`).
- **Documents & ATS Engine:**
  - Real PDF upload & text extraction via **Apache PDFBox 3.0.4** (with `%PDF-` magic-byte check).
  - Real selectable-text ATS resume PDF export via **OpenPDF 2.0.3** (watermark-free for Pro).
  - Storage abstraction supporting Local Disk (`STORAGE_PROVIDER=local`) and AWS S3 / Cloudflare R2 (`STORAGE_PROVIDER=s3`).
  - Deterministic Java TF-IDF + NLP ATS analyzer (keyword, formatting, section, quantification scoring).
  - Optional live AI client supporting `GEMINI_API_KEY` or `OPENAI_API_KEY` for bullet rewriting, cover letters, and interview prep.

---

## Quick Start with Docker Compose
1. **Copy environment template:**
   ```bash
   cp .env.example .env
   ```
   Set strong random values for `JWT_SECRET` (64+ chars), `TOKEN_PEPPER` (32+ chars), and `DB_PASSWORD`.
2. **Build & launch all services (MySQL 8 + Spring Boot + Nginx/React):**
   ```bash
   docker-compose up --build
   ```
3. **Open the app:**
   - Frontend: `http://localhost`
   - Backend API: `http://localhost:8080`
   - Swagger / OpenAPI UI: `http://localhost:8080/swagger-ui.html`

---

## Seeded Development Accounts
Created idempotently on first boot with **real BCrypt-12 hashes** by `DataSeeder` when `SEED_SAMPLE_DATA=true` (**disable or change passwords in production!**):

| Role | Email | Password |
|------|-------|----------|
| Admin | `admin@jobconnect.app` | `Admin@123456` |
| Recruiter (NexusTech) | `recruiter@nexustech.in` | `Recruiter@123` |
| Recruiter (FinPay) | `recruiter@finpay.in` | `Recruiter@123` |
| Candidate | `candidate@example.com` | `Candidate@123` |

---

## External Integrations Setup

### 1. Razorpay (UPI, Cards, NetBanking)
1. Create an account at [dashboard.razorpay.com](https://dashboard.razorpay.com).
2. Switch to **Test Mode** -> **Account & Settings** -> **API Keys** -> Generate Key.
3. Put `RAZORPAY_KEY_ID` (`rzp_test_...`) and `RAZORPAY_KEY_SECRET` into `.env`.
4. Under **Webhooks**, add `https://<your-domain>/api/webhooks/razorpay` (for local testing use ngrok/Cloudflare Tunnel) and subscribe to:
   - `payment.captured`
   - `order.paid`
   - `payment.failed`
5. Set the matching `RAZORPAY_WEBHOOK_SECRET` in `.env`.

### 2. Real SMTP Email (OTP, Resets, Receipts, Interview Invites)
- **Gmail:** Enable 2FA -> create an App Password -> set `SMTP_HOST=smtp.gmail.com`, `SMTP_PORT=587`, `SMTP_USER=your@gmail.com`, `SMTP_PASS=<16-char app password>`.
- **Dev fallback:** If `SMTP_HOST` is blank, JobConnect logs the OTP and reset link clearly in the backend container logs.

### 3. Google OAuth2
1. Open Google Cloud Console -> **APIs & Services** -> **Credentials** -> Create **OAuth 2.0 Client ID** (Web Application).
2. Add Authorized Redirect URI:
   - Local: `http://localhost:8080/login/oauth2/code/google`
   - Prod (Nginx proxy): `https://your-domain.com/login/oauth2/code/google`
3. Set `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` in `.env`.

### 4. AI Features (Optional)
- Set **either** `GEMINI_API_KEY` (Google AI Studio) **or** `OPENAI_API_KEY` (OpenAI or any compatible endpoint via `OPENAI_BASE_URL`).
- Deterministic ATS scanning always works locally even without an LLM key.

### 5. Cloudflare R2 / AWS S3 Storage (Optional)
- Set `STORAGE_PROVIDER=s3` and provide `S3_BUCKET`, `S3_REGION`, `S3_ENDPOINT`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`.

---

## Free ₹0 / Month Cloud Deployment (No Credit Card)
Deploy JobConnect publicly using **TiDB Cloud Starter** (database) + **Render** (backend Docker) + **Vercel** (frontend CDN):

1. **Database — TiDB Cloud Starter (5 GiB free, MySQL-compatible, no card):**
   - Create a free Serverless cluster at [tidbcloud.com](https://tidbcloud.com).
   - Click **Connect** -> copy Host, Port (`4000`), Username, and Password.
   - Build `DB_URL`:
     ```text
     jdbc:mysql://<HOST>:4000/jobconnect?createDatabaseIfNotExist=true&sslMode=VERIFY_IDENTITY&serverTimezone=UTC
     ```
     *(If `VERIFY_IDENTITY` fails on CA bundle, use `useSSL=true&requireSSL=true&verifyServerCertificate=false`.)*
2. **Backend — Render Free Docker Service (uses [render.yaml](render.yaml)):**
   - Push this repo to GitHub.
   - In Render Dashboard -> **New** -> **Blueprint** (or **Web Service** -> Docker, Root Directory: `backend`).
   - Fill in `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `FRONTEND_URL`, and `CORS_ALLOWED_ORIGINS` (`JWT_SECRET` and `TOKEN_PEPPER` auto-generate).
   - Note: Free Render services sleep after 15 min idle (~45s wake-up) and stay comfortably under 512 MB RAM thanks to tuned `JAVA_OPTS` and `DB_POOL_MAX=5`.
3. **Frontend — Vercel (Free global HTTPS CDN, uses [frontend/vercel.json](frontend/vercel.json)):**
   - Import the same GitHub repo into [vercel.com](https://vercel.com) with **Root Directory: `frontend`**.
   - Add Environment Variable: `VITE_API_BASE_URL=https://<your-render-backend>.onrender.com`.
   - Deploy, then paste the live `https://<your-app>.vercel.app` URL back into Render's `FRONTEND_URL` and `CORS_ALLOWED_ORIGINS`.
4. **Add Optional Keys Anytime:**
   - Add Brevo/Gmail SMTP, Razorpay keys, Google OAuth2, and Gemini/OpenAI keys one-by-one in Render Environment Variables — each feature activates automatically on redeploy.
   - *(Also note: our `V1__init.sql` omits MySQL-only `FULLTEXT` indexes for TiDB compatibility.)*
