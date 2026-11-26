# FinanceTrack — Android App Plan

> **Status (build 1.0.0) — architecture changed to standalone.** The app no
> longer talks to the Flask server at all: data is local, and the cloud copy is
> an encrypted file in the user's own Google Drive. See `README.md` for the
> exact behaviour, setup and verification log.
>
> **Shipped:** local-first storage with JSON persistence; Google sign-in with
> Drive scope (no password, no backend); `FinanceTrack/financetrack.ftbackup`
> single-file backup overwritten in place; automatic debounced backup after
> every add/edit/delete; PIN only on first setup and on restore; restore from
> Drive or from a local file; dark mode; full feature parity screens.
>
> **Still open:** Drive round-trip needs the OAuth client (package + SHA-1) to be
> exercised; admin screens; push notifications; Room is replaced by the JSON
> store (deliberate, see §19.2).

> **Purpose:** Master planning document for the native Android companion to the FinanceTrack web app. Covers product vision, technical foundation, Google-account data sync, UI/UX direction (simple & clean), complete feature mapping, and new mobile-only ideas. Read top-to-bottom before coding.

---

## Table of Contents
1. [Vision & Principles](#1-vision--principles)
2. [What the Web App Does (App Study Summary)](#2-what-the-web-app-does)
3. [Android Product Goals](#3-android-product-goals)
4. [Tech Stack (Lean & Robust)](#4-tech-stack)
5. [Architecture Overview](#5-architecture)
6. [Google Account Integration — Data Sync Plan](#6-google-account-integration)
7. [Navigation & Information Architecture](#7-navigation)
8. [UI/UX System — Simple, Clean, Delightful](#8-uiux)
9. [Animation Plan — Subtle & Purposeful](#9-animation)
10. [Feature Parity — Web → Android Mapping](#10-feature-parity)
11. [New & Improved Features for Android](#11-new-features)
12. [Offline, Sync & Conflict Strategy](#12-sync)
13. [Security & Privacy](#13-security)
14. [Notifications & Background Work](#14-notifications)
15. [Data Layer & API Contract](#15-data-layer)
16. [Project Structure](#16-project-structure)
17. [Phased Roadmap](#17-roadmap)
18. [Quality, Testing & Release](#18-quality)

---

## 1. Vision & Principles

**Vision:** A fast, private, offline-first pocket finance manager that feels effortless — add an expense in 5 seconds, understand your month in one glance.

**Principles:**
- **Simple over clever.** One primary action per screen. No nested menus.
- **Fast by default.** Local-first reads, optimistic writes, lazy network.
- **Private by design.** Data stays on device + user's own Google Drive. No third-party analytics on financial data.
- **Calm UI.** Neutral palette with one accent, generous whitespace, readable type. No clutter.
- **Accessible.** 48dp touch targets, dynamic type, TalkBack support, dark + light.
- **Don't replicate the web — adapt for thumb.** Bottom nav, FAB, bottom sheets, swipe actions, not a desktop sidebar on a phone.

> Compared to `Android-Development.md` (previous planning): that doc is an exhaustive engineering spec with full code. This plan is a **product + design + architecture plan** — lighter, opinion-driven, focused on what to build and why, plus the Google-account sync requirement that was missing/under-specified before.

---

## 2. What the Web App Does

Source of truth: `Readme.md` + `app/` source.

- **Stack:** Flask 3.1 + SQLAlchemy + SQLite/PostgreSQL, JWT (HS256, 24h), Tailwind + vanilla JS, APScheduler (5 cron jobs).
- **Auth:** Register/login (email+password), logout (jti blacklist), forgot-password OTP (email, 10-min, 5 attempts, rate-limited), first user → admin.
- **Core finance:** Expenses, Income (both filterable, searchable, paginated, account-linked with atomic balance updates), Accounts (cash/bank/credit_card/upi/wallet/investment with transfers), Budgets (category/overall, weekly/monthly, utilization + alert threshold), Goals (target/current/deadline/priority, contributions & withdrawals, auto-complete), Savings Pots (balance + target_amount, deposit/withdraw), Recurring (expense/income, daily→yearly, auto_add, pause/skip).
- **Intelligence:** Dashboard (summary cards, charts, insights), Reports (spending, income-vs-expense, savings trend, heatmap, CSV export), Calendar (unified expense/income/recurring/goal events), Notifications (budget, EMI due, summaries), Settings (currency/timezone/theme/date format/categories/password/export/backup), Admin (user mgmt + audit logs).

**Key backend rules to respect on Android:**
- Expense/Income create/update/delete atomically adjusts `Account.balance`.
- Budget `spent/remaining/utilization` is server-computed — display as-is.
- Goal `is_completed` flips automatically when `current >= target`; withdrawals un-complete.
- Category `type` is `expense | income | recurring` — don't mix.
- Amounts are `Numeric(12,2)` serialized as float; use `Double` + `BigDecimal` for math, always show 2 decimals + ₹.
- Pagination is `?page=&per_page=` (not cursor).
- Rate limits are strict on auth endpoints (register 5/min, login 10/min).

---

## 3. Android Product Goals

| Goal | Measure |
|---|---|
| All web features available on phone | Parity checklist passes (section 10) |
| Data survives reinstall & phone switch via Google account | Backup/restore tested across 2 devices |
| Add expense in ≤ 5 taps | UX test: cold start → saved expense |
| Offline works; sync is automatic | Airplane-mode test + Drive sync test |
| Feels premium but simple | No screen > 2 primary actions; no third-level nav |

Non-goals (v1): No multi-user/shared household ledgers, no bank SMS scraping without explicit consent, no iOS.

---

## 4. Tech Stack

Keep lean. Choose only what is mature + Play-Store safe.

| Layer | Choice | Why |
|---|---|---|
| Language | **Kotlin** | Standard |
| UI | **Jetpack Compose + Material 3** | Declarative, less boilerplate; Material 3 gives clean light/dark for free |
| Navigation | **Navigation Compose** + single Activity | Simple graph, deep-link ready |
| DI | **Hilt** | Compile-time safe, no Koin runtime surprises |
| Network | **Retrofit2 + OkHttp + Moshi** | Battle-tested for Flask JSON API |
| Local DB | **Room** (single DB `finance_track.db`) | Offline cache + source of truth when offline |
| Preferences | **DataStore Preferences** | Theme, currency, last sync time |
| Secure storage | **EncryptedSharedPreferences (Jetpack Security)** | JWT, Google OAuth tokens |
| Image | **Coil** | Small, Compose-native |
| Charts | **Vico (Compose)** | Lighter than MPAndroidChart, M3 theming |
| Background | **WorkManager** | Periodic sync, retry |
| Auth | **Credential Manager + Google Identity** + **Play Services Auth** for Drive scope | One-tap Google sign-in + Drive |
| Misc | Coroutines/Flow, Paging 3, Timber (debug only) | — |

**No-go for v1 to keep it simple:** SQLCipher (unless user asks for device-level DB encryption — add later behind a setting), Ktor, Koin, multi-module over-split.

Min SDK 24, target SDK 35, Compose BOM latest, Kotlin 1.9+.

---

## 5. Architecture

```
UI (Compose screens + ViewModels)
        ↓ StateFlow / UiState
Domain (use cases — thin, focused: GetExpenses, CreateExpense, etc.)
        ↓ interfaces
Data (repositories → remote DataSource (Retrofit) + local DataSource (Room))
        ↓
Core (network, security, sync manager, formatters)
```

- **MVVM + Clean, but not dogmatic:** One use-case per user action is enough; don't create 60 use-case files if a repository method suffices. Start with `data` + `domain` + `presentation` + `core`. Split modules only when build time hurts.
- **Repository pattern:** `ExpenseRepository` exposes `Flow<PagingData<Expense>>` and `suspend fun create(...)`. Internally tries remote, falls back to Room.
- **Single source of truth for UI:** ViewModel holds `StateFlow<UiState<T>>` (`Loading/Success/Empty/Error`). Room Flow drives lists; network refresh is explicit (swipe-to-refresh) + silent on app open if `lastSync > 15 min`.
- **DI modules:** `NetworkModule`, `DatabaseModule`, `RepositoryModule`, `SecurityModule`.

---

## 6. Google Account Integration

> **Requirement:** User connects a Google account; data is tied to it. Reinstall / new phone → sign in → data returns.

### 6.1 What "link to Google" means

1. **Sign-in with Google** is the primary login (alongside existing email+password). User taps "Continue with Google" → Credential Manager One-Tap → Google ID token.
2. **Backend verifies** `POST /api/v1/auth/google` with the ID token (server validates with Google certs, finds/creates user by email, returns same `{token, user}` JWT). This keeps the existing JWT flow — the app still stores a `Bearer` token; Google token is only for identity proof.
3. **Drive scope** (`https://www.googleapis.com/auth/drive.appdata` or `drive.file` in `FinanceTrack/` folder) is requested separately with explicit consent screen: "Allow FinanceTrack to back up your data to your Google Drive?"

### 6.2 Data sync model (implemented)

> **Implemented as:** `BackupManager` + `DriveApi`. One file at
> `FinanceTrack/financetrack.ftbackup`, overwritten via `files.update` (never a
> new file), encrypted with a Keystore-held data key. A PIN-wrapped copy of that
> key lives in the file header, so the PIN is only requested when the key is not
> already on the device (first setup, or restore after reinstall).


Choose **local DB is primary; Drive holds encrypted backups** (simpler than row-level sync and matches offline-first).

```
[Phone Room DB] --(export + AES-GCM encrypt)--> [Drive: /FinanceTrack/backup_<timestamp>.enc]
[Drive .enc] --(download + decrypt + replace DB)--> [New phone Room DB]
```

- **Key derivation:** PBKDF2 with user's Google email as salt + a user PIN (4–6 digits set at first backup). Key never stored — derived in memory. Same Google account + same PIN = same key on any device.
  - *Built as:* `BackupCrypto` (PBKDF2-HMAC-SHA256, 120k rounds) + AES-256-GCM, writing a `FTB1` container through `ACTION_CREATE_DOCUMENT`. The user picks Google Drive in the system picker, so no OAuth client is needed for the backup half of this feature.
- **Encryption:** AES-256-GCM on the exported `.db` bytes before upload. Drive never sees plaintext.
- **Auto-sync triggers:** App open (if pending changes + online), app background (WorkManager one-shot), connectivity restored (observer). Manual "Back up now" in Settings always available.
- **Restore:** Settings → "Restore from Drive" lists `*.enc` files (newest first). User picks one → enters PIN → decrypt → safety backup of current DB → replace → reopen Room → UI refreshes.
- **Conflict rule:** Last writer wins per full-DB snapshot. Show timestamp + counts ("52 expenses, 3 accounts — Jan 23") so user picks correctly. No silent merge v1.

### 6.3 Backend role

- Keep existing Flask backup endpoints (`/settings/backup`, `/settings/restore-backup`) for self-hosted users. For Google-Drive users, Drive is the cloud — Flask sync is optional (if user also runs a server, offer "Sync to server" as second target, but not required for Google flow).

### 6.4 Permissions & consent

- Show why Drive is needed before system dialog. Provide "Skip — keep data only on this device" with a clear risk note.
- Revoke handling: if Drive `403`, show "Drive access removed — sign in again" with re-auth button.
- No Drive scope is requested until first backup attempt.

---

## 7. Navigation

**Bottom bar (5 items):** Home (Dashboard) · Expenses · Income · Reports · Settings. Everything else is one level deep.

```
BottomNav
 ├─ Dashboard (summary + recent + insights)
 ├─ Expenses (list → add/edit, filter/search)
 ├─ Income   (list → add/edit)
 ├─ Reports  (tabs: Spending / Income-Expense / Savings / Heatmap, CSV share)
 └─ Settings (profile, prefs, categories, backup/restore, about)

Secondary (from FAB or cards):
 Accounts (list → detail → transfer)
 Budgets (list → add/edit)
 Goals (list → detail → contribute/withdraw)
 Savings Pots (list → detail → deposit/withdraw + target inline edit)
 Recurring (list → add/edit, pause/skip)
 Calendar (month view)
 Notifications (list)
 Admin (guarded: dashboard, users, audit logs)
```

**Navigation rules:** FAB on Dashboard/Expenses/Income/Accounts/Budgets/Goals/Pots/Recurring for "Add". Lists use Paging 3 + pull-to-refresh + swipe-to-delete with Undo Snackbar. Detail screens reachable from list cards.

---

## 8. UI/UX System — Simple, Clean, Delightful

### 8.1 Visual direction

- **Palette:** Neutral background (`#F8F9FB` / `#0D1117` dark) + one primary (deep navy `#1A3A5C`, light `#2D5F8A` for dark) + semantic green/red/amber for money states. No rainbow. Uses same single-accent restraint the web app does.
- **Typography:** Inter (Google Fonts) — `Bold 28sp` screen title, `Semibold 18sp` card title, `Regular 14sp` body, `Bold 24–32sp` amounts. Fallback `sans-serif`.
- **Shape & spacing:** 4dp base; `8dp` chips, `12dp` cards/inputs, `16dp` sheets. Card elevation `1dp`, no heavy shadows. 52dp button height, 56dp FAB.
- **Icons:** Outlined Material only (max ~12 across app), 24dp. No emojis as icons. Filled only for selected nav.

### 8.2 Layout templates

- **Screen:** TopBar (title + one action: search/bell) → Section header → Card(s) with 12dp gaps → FAB at bottom-end 16dp.
- **Form:** Centered amount (large, bold) → fields grouped in one card (date/category/payment/account/merchant/notes) → warning banner if account linked → full-width Primary Save + Outline Cancel.
- **List:** Filter chips (horizontal scroll) → month header with total → items grouped by month with divider.

### 8.3 Components (reuse everywhere)

Cards (12dp radius, `1dp` elevation, `16dp` padding), Primary/Secondary/Text buttons, OutlinedTextFields, Filter chips, Progress bars (budget: green <60% → yellow 60–80% → red >80%), Empty states (icon + title + subtitle + CTA), Shimmer skeletons (not spinners), bottom sheets for pickers.

---

## 9. Animation

**Goal: subtle, not showy. Every animation has a reason.**

| Interaction | Animation | Duration |
|---|---|---|
| Screen push/pop | Slide from/to edge + 10% fade | 280ms, FastOutSlowIn |
| Bottom sheet / picker | Slide up | 320ms |
| Button press | Scale 0.97 → 1.0 | 90ms |
| Amount change | Animated content number | 400ms |
| List appear | Stagger 40ms per item, fade + 8dp rise | 220ms |
| Swipe delete | Background red fade | 160ms |
| Success | Check scale with slight overshoot | 320ms spring |
| Error | Gentle horizontal nudge | 300ms |
| Tab switch | Cross-fade | 200ms |

No parallax, no hero blobs, no confetti on every success. One "celebrate" animation only: goal completed → progress ring fills + check.

**Motion settings:** Respect `prefers-reduced-motion` (Android animator duration scale) — skip stagger when disabled.

---

## 10. Feature Parity

All web features ship on Android, adapted for mobile.

| Web feature | Android implementation notes |
|---|---|
| **Auth** | Email+password + Google One-Tap; logout clears JWT + Drive token; forgot-password 3-step OTP with 10-min timer |
| **Expenses** | Paging list, search debounced 300ms, filter by category/date/payment, swipe delete, duplicate action, add/edit validates amount>0, time optional `HH:MM`, account warning banner |
| **Income** | As expenses but `source` not `merchant`; green amounts |
| **Accounts** | Cards by type with icon/color; hide `is_hidden` from pickers; transfer validates distinct accounts + balance; soft-delete only |
| **Budgets** | Overall or per-category; weekly/monthly; alert threshold slider; progress bar color by utilization; API returns `spent/remaining/utilization` |
| **Goals** | Cards with `progress_percent`; detail caps 20 contributions; contribute/withdraw link account balance; completed state + withdraw un-completes |
| **Savings Pots** | `target_amount` inline-edit pattern (same as web web pots hover → mobile: tap chip to edit); deposit/withdraw, delete with optional refund |
| **Recurring** | Filter expense/income; frequency chips (daily/weekly/monthly/quarterly/yearly); pause/resume, skip next |
| **Dashboard** | 5 summary cards + Vico donut/bar/line charts + insights list; pull-to-refresh fetches all three endpoints |
| **Reports** | Tabbed spending / income-expense / savings trend / heatmap; period + year/month pickers; CSV via Share Sheet (`ResponseBody` streaming) |
| **Calendar** | `kizitonwose` month grid; dots: red expense, green income, amber recurring, purple goal deadline; tap day → bottom sheet |
| **Notifications** | Unique response shape `{data:{notifications,unread_count}, pagination:{…}}`; bell badge, mark read/all, swipe delete; correct channel routing (budget_high, recurring_default, summaries_low) |
| **Settings** | Profile + theme/currency/timezone/dateFormat/monthStartDay/sessionTimeout/notification flags + category CRUD (can't delete `is_default`) + change password + export JSON + Drive backup/restore + delete-account 2-step (request OTP → password+OTP) |
| **Admin** | Only if `role==admin`; dashboard (counts) + users (search/status) + user detail (counts + audit logs) + audit logs filtered, delete requires admin password |

---

## 11. New & Improved Features for Android

Chosen for usefulness, low complexity, high delight. All optional — add behind feature flags.

### 11.1 Must-have improvements over web
1. **Quick-add widget + Shortcuts.** Home-screen 1×1 widget ("Add Expense") + App Shortcuts (long-press icon → Add Expense / Add Income / View Dashboard). Shatters the "unlock → open app → find button" friction.
2. **Smart capture.** Receipt photo → on-device ML Kit Text Recognition → pre-fill amount/merchant/date (user confirms). No server needed. Fail gracefully to manual entry.
3. **SMS transaction auto-suggest (opt-in).** Read bank SMS locally, parse amount + merchant, show as suggestion card: "Did you spend ₹340 at Swiggy? [Add]" — never auto-add without tap. Clear permission disclosure.
4. **Voice add.** "Spent 500 on groceries via UPI" → parse to draft expense (on-device speech). Great for transit.
5. **Biometric app lock.** `BiometricPrompt` gate on launch + `FLAG_SECURE` on balances. Setting: enabled/disabled.

### 11.2 High-value enhancements
6. **Budget nudges (local).** Daily WorkManager check at 21:00 (mirrors server) + instant local check on expense save: "Food budget 78% — ₹1,200 left".
7. **Search & insights upgrades.** Natural queries: "how much on food last month", weekly spend comparison card, top merchants, recurring coming-due strip on Dashboard.
8. **Offline-first polish.** Offline banner, pending-sync count pill, "Last synced 2 min ago". Room is source while offline.
9. **Export anywhere.** Share CSV/PDF via system sheet; also "Open with Sheets". Keep web's CSV injection sanitization.

### 11.3 Nice-to-have (phase 2)
10. **Spend heatmap widget (2×2).** Mini 7-day grid on home screen.
11. **Goal celebration.** Confetti + haptic when `current >= target` (one-time).
12. **Category icon picker.** Let users pick Lucide-style icons for custom categories (store `icon` string as web does).
13. **Dark schedule.** Follow system + manual override; persist in DataStore.
14. **Multi-currency display.** Settings `currency` drives formatters; amounts stored as entered, shown with symbol.

---

## 12. Sync

- **Reads:** Compose observes Room `Flow` → instant. Background refresh debounced (don't hammer auth-limited endpoints).
- **Writes:** Write to Room immediately → enqueue `SyncQueue` row (action/table/recordId/json/status) → if online, export encrypted DB snapshot → upload to Drive; if offline, leave `PENDING`.
- **Reconnect:** `ConnectivityObserver` (NetworkCallback) → on `ONLINE`, process pending queue with exponential backoff (30s → 10 min, 5 retries).
- **Restore/reinstall:** Section 6. Already covered.
- **Conflict:** Full-snapshot last-write-wins v1. Document for user: "Your latest backup overwrites older ones — pick by date."

---

## 13. Security & Privacy

- JWT in `EncryptedSharedPreferences` (AES256-GCM, Keystore). Google OAuth token likewise. Never log tokens in release.
- HTTPS only in release; `network_security_config.xml` allows cleartext only for `10.0.2.2` debug.
- R8 full-mode, keep rules for Moshi/Room/Drive API.
- Screenshot block (`FLAG_SECURE`) on balances, transfer, password screens.
- Root detection (RootBeer) → non-blocking warning, not a hard block.
- No financial data in analytics/crash reports. If using Firebase Crashlytics, scrub `amount/merchant/account_number` from breadcrumbs.

---

## 14. Notifications & Background Work

- **Channels:** `budget_alerts` (HIGH), `recurring_reminders` (DEFAULT), `summaries` (LOW) — created in `Application.onCreate`.
- **Local triggers:** WorkManager `BudgetCheckWorker` daily 21:00, `RecurringReminderWorker` 08:00 (mirror server schedules) so notifications work offline.
- **Push (optional):** If backend later sends FCM, add `FirebaseMessagingService`, register token via `POST /notifications/register-fcm-token`, route by `type` to correct channel.
- **Permission:** Request `POST_NOTIFICATIONS` on Android 13+ at first relevant moment (e.g., after first budget created), not on first launch.

---

## 15. Data Layer & API Contract

- Base URL: `https://<host>/api/v1/` (emulator `http://10.0.2.2:5000/api/v1/`). Must end with `/`.
- Auth header: `Authorization: Bearer <jwt>` via interceptor + `Accept: application/json` (prevents HTML error pages from breaking Moshi).
- Standard response: `{success, data, message?, error:{code,message}?, pagination?}` — where `pagination` is a sibling of `data` for paginated lists. Notifications is the exception: `{data:{notifications, unread_count}, pagination:{…}}`.
- Timeouts: connect 30s, read 30s, write 60s (backup upload). Retry 3× with 1s/2s/3s backoff for idempotent GETs.
- Amounts: `Double` in DTOs, `BigDecimal` for sums. Dates: `yyyy-MM-dd`, times `HH:mm`, datetimes ISO8601. User `id` is UUID string.
- Binary endpoints (`/reports/export`, `/settings/backup`): Retrofit `@Streaming ResponseBody`, write to `Download/` or share.

---

## 16. Project Structure

```
app/src/main/java/com/financetrack/
  FinanceTrackApp.kt
  MainActivity.kt
  core/
    di/  (Network, Database, Repository, Security)
    network/ (ApiService, interceptors, NetworkResult)
    database/ (FinanceDatabase, dao/, entity/)
    security/ (TokenManager, Biometric, Crypto for Drive)
    sync/ (SyncManager, ConnectivityObserver, DriveClient, DatabaseExporter)
    ui/ (theme/, components/, navigation/)
    util/ (formatters, constants, extensions)
  data/
    remote/  (per-feature RemoteDataSource)
    local/   (per-feature LocalDataSource)
    model/   (dto/ + entity/)
    repository/ (impls)
  domain/
    model/ (User, Expense, Income, Account, Budget, Goal, SavingsPot, Category, ...)
    repository/ (interfaces)
    usecase/ (thin, per-action)
  presentation/
    auth/ (login, register, forgot)
    dashboard/  expenses/ income/ accounts/ budgets/ goals/
    savings/ recurring/ reports/ calendar/ notifications/ settings/ admin/
```

`res/xml/network_security_config.xml`, `file_paths.xml`, `themes.xml`; `AndroidManifest` with `POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `INTERNET`, `ACCESS_NETWORK_STATE`, deep-link for `.enc`.

---

## 17. Phased Roadmap

### Phase 0 — Foundation (week 1)
Project init (Kotlin + Compose + Hilt + Room), theme + components, `ApiService` skeleton, `TokenManager`, navigation graph, network config.

### Phase 1 — Auth & Google Link (week 2)
Email+password login/register, Credential Manager Google sign-in, Drive consent + scope, JWT storage, auth interceptor, logout, forgot-password flow.

### Phase 2 — Core Finance (weeks 3–5)
Expenses, Income, Accounts (+ transfers), Dashboard (summary+charts+insights) — all with Room cache + Paging + offline.

### Phase 3 — Planning (weeks 5–6)
Budgets, Goals (contribute/withdraw), Savings Pots (+ target inline edit), Recurring (pause/skip).

### Phase 4 — Intelligence & System (weeks 6–7)
Reports (all tabs + CSV share), Calendar, Notifications, Settings (prefs + categories + password + export), Admin guarded screens.

### Phase 5 — Sync & Polish (week 7–8)
Drive backup/restore (encrypted), auto-sync triggers, connectivity observer, retry, empty/shimmer/error/unauthorized states, widget + shortcuts, biometric lock, dark mode QA.

### Phase 6 — Delight (next)
Receipt OCR, SMS suggest, voice add, budget nudges, search insights, release hardening (R8, signing, Play listing).

**Incremental demo tip:** After each phase, demo on a real device over mobile data (not just emulator) to catch timeout/permission issues early.

---

## 18. Quality, Testing & Release

- **Error handling:** Map backend `error.code` to friendly strings (`INVALID_CREDENTIALS` → "Wrong email or password"); handle 401 → logout, 429 → "Too many requests, try again in X", 0 → "No internet — showing cached data".
- **States:** Every screen implements Loading (shimmer) / Success / Empty (illustrated + CTA) / Error (message + Retry) / Unauthorized.
- **Tests:** Unit (use cases, mappers, formatters) with JUnit5+Mockk+Turbine; integration (Room in-memory, MockWebServer); Compose UI tests for critical flows (login → add expense → dashboard reflects).
- **Performance:** 60fps lists (`LazyColumn` keyed), debounced search, `derivedStateOf` for expensive derives, Coil disk cache, App Bundle.
- **Release:** Keystore in `keystore/` (gitignored, password via `local.properties` / env), `minifyEnabled + shrinkResources`, Drive backup E2E tested on 2 physical devices, screenshots + feature graphic for Play Store, closed testing track before production.

---

## 19. Additions After Review (gaps closed)

The first draft was missing these — now part of the plan of record.

### 19.1 Backend work required (not just app work)
| # | Item | Why |
|---|---|---|
| 1 | `POST /api/v1/auth/google` — verify Google ID token, find-or-create user by email, return `{token, user}` | Plan assumed this existed; it does not. Without it "Continue with Google" cannot issue the JWT the rest of the app needs. |
| 2 | `POST /api/v1/auth/refresh` (optional) | 24h JWT with no refresh means the app logs users out daily. A silent refresh improves UX without changing the model. |
| 3 | `GET /api/v1/auth/me` | Lets the app validate a cached token on cold start instead of failing on the first data call. |

### 19.2 App-side gaps
1. **Configurable server URL.** Deployment is a Raspberry Pi behind a Cloudflare tunnel, so `10.0.2.2:5000` alone is wrong. Login screen gets an expandable "Server" field, persisted in DataStore, with a "Test connection" button (`GET /api/v1/health` or `/dashboard/summary`).
2. **Demo mode.** Emulator/live testing and first-run curiosity both need data without a server. Login offers "Explore demo" → in-memory seeded dataset, clearly labelled "Demo data — not saved". Also our end-to-end test path in CI/dev.
3. **Offline login.** Cache the last successful `{user, token, serverUrl}`. If the token is still within expiry and the network is down, allow read-only entry with an offline banner instead of forcing logout.
4. **Pinned version matrix.** "Latest" breaks reproducible builds. Pin AGP 8.7.3, Kotlin 2.0.21, Compose BOM, OkHttp 4.12, Gradle 8.11.1 (all verified present/cached on the build machine).
5. **First-run onboarding (3 cards).** Set currency/timezone → create first account → optional Google backup. Skippable, shown once.
6. **`.enc` deep link specifics.** `VIEW` intent filter for `content` scheme + `application/octet-stream` + `.enc` path, plus `FileProvider` for sharing — otherwise "Open with FinanceTrack" never appears.
7. **Accessibility contract.** Every amount gets `semantics { contentDescription = "Expense 450 rupees" }`; 48dp min targets; TalkBack pass on the three main flows before release.
8. **Local-only persistence decision.** v1 stores an encrypted-at-rest JSON snapshot (kotlinx.serialization) instead of Room, to cut build risk and ship parity faster. Room migration is a Phase 6 task; the repository interface does not change.
9. **DI decision.** Manual `AppContainer` (service locator) in v1 instead of Hilt — no annotation processors to break the build, same testability. Hilt is a mechanical swap later.
10. **Charts decision.** Donut/bar/line drawn with Compose `Canvas` rather than Vico — removes a dependency whose version churn is the most likely build break, and gives exact control over the calm palette.

### 19.3 Emulator test checklist (must pass before "done")
```
1. Cold start → Login renders, no crash
2. Demo mode → Dashboard cards + charts populated
3. Add expense (demo) → appears in list, account balance changes
4. Edit + delete expense → list and balance revert correctly
5. Add income → dashboard monthly income updates
6. Create budget → progress bar colour matches utilization
7. Contribute to goal → percent rises; completing shows celebration
8. Pot deposit → balance moves; edit target inline
9. Recurring pause/skip → status chip changes
10. Calendar month nav → dots render, day sheet opens
11. Reports tabs → all four render, CSV share sheet opens
12. Settings → theme toggles light/dark instantly
13. Airplane mode → offline banner, cached data still visible
14. Rotate + process death → state restored, no crash
15. TalkBack on Dashboard → amounts announced
```

---

## Appendix — Endpoint Quick Reference (for dev)

Auth: `POST auth/register | auth/login | auth/logout | auth/forgot-password | auth/verify-reset-otp | auth/reset-password` + `POST auth/google` (new)
Expenses/Income: `GET/POST /expenses|/income` (paged), `GET/PUT/DELETE /expenses/:id` (+ `POST /expenses/:id/duplicate`)
Accounts: `GET/POST /accounts`, `GET/PUT/DELETE /accounts/:id`, `POST /accounts/transfer`
Budgets: `GET/POST /budgets`, `GET/PUT/DELETE /budgets/:id`
Goals: `GET/POST /goals`, `GET/PUT/DELETE /goals/:id`, `POST /goals/:id/contribute|withdraw`
Savings Pots: `GET/POST /savings-pots`, `GET/PUT/DELETE /savings-pots/:id`, `POST /:id/deposit|withdraw`
Recurring: `GET/POST /recurring`, `GET/PUT/DELETE /recurring/:id`, `POST /:id/pause|skip`
Dashboard: `GET /dashboard/summary|charts|insights` · Reports: `GET /reports/spending|income-expense|savings|heatmap|export?format=csv`
Calendar: `GET /calendar/events?start=&end=` · Notifications: `GET /notifications` (+ read/read-all/delete) · Settings: `GET/PUT /settings`, `GET/POST/DELETE /settings/categories`, `POST /settings/change-password|export-data|backup|restore-backup|request-delete-otp|delete-account` · Admin: `GET /admin/dashboard|users|users/:id|audit-logs`, `PUT /admin/users/:id/status|role`, `DELETE /admin/users/:id`

---

*This plan replaces and improves on `Android-Development.md` by: (a) centering Google-account sync as a first-class requirement, (b) simplifying UI/animations to a calm, minimal system, (c) adding mobile-native features that earn a home-screen presence, and (d) structuring work into shippable phases. Treat that older doc as a reference for exhaustive API/DTO details when needed — this doc is the plan of record for the build.*
