# Android app — server-backed rewrite

The app is now a thin client for the existing FinanceTrack backend at
**`https://fintrack.dpdns.org`**. There is no second source of truth, no Google
Drive, no PIN, and no separate account: you sign in with the same credentials as
the web app and read/write the same database through `/api/v1`.

```
WelcomeScreen (Google Drive)  → deleted
FTB2 backup + PIN             → deleted
Local JSON repository         → demoted to a read-only cache
Email + password (JWT)        → new
```

## Status

| Phase | Scope | State |
|---|---|---|
| 0 | Inventory + gap map | ✅ delivered |
| 1 | Auth, networking, reads | ✅ verified on emulator |
| 2 | Writes: expenses, income, accounts, budgets, goals, pots, recurring, notifications, settings | ✅ verified (expenses CRUD + budget create) |
| 3 | Offline banner + cache invalidation | ✅ |
| 4 | Reports via server (CSV/PDF download), Events (members, expenses, settlements, invite/join) | ✅ verified |
| 5 | Admin section: overview, users, user detail, audit logs, role/status actions | ✅ verified |
| 6 | 1.2.2: dashboard periods, filtered totals, event status/analytics, join-existing-member | ✅ implemented (needs API deploy for live data) |

**Version 1.2.2** (`versionCode 5`). The new screens call additive API fields; until the matching web/API change is deployed, period selection and join-existing-member may fall back to the old server behaviour.

## Architecture

```
MainActivity ── signedIn? ──► LoginScreen
                        └──► AppNav (12 screens, unchanged)
                                   │
                            AppViewModel
                                   │
             ┌─────────────────────┴─────────────────────┐
        ServerRepository                            AuthSession
        (all reads + settings)                     ├ TokenStore (Keystore)
             │                                     └ theme, sessionExpired
        ServerApi (OkHttp)  ──► https://fintrack.dpdns.org/api/v1
             │
        CacheStore (filesDir/cache.json, per-user, wiped on logout)
```

### Auth

- `POST /auth/login` → JWT (HS256, 24 h) stored in **EncryptedSharedPreferences**
  with `exp` decoded from the token, so an expired session never hits the network.
- Every request sends `Authorization: Bearer`.
- Any `401` / `TOKEN_EXPIRED` / `TOKEN_REVOKED` → token + cache cleared once,
  app returns to login (guarded against retry storms).
- No registration screen, no "skip", no Google sign-in.

### Cache

`filesDir/cache.json` — last server payload, tagged with `user_id` and
`synced_at`. It is written **only** from server responses, ignored if it belongs
to another user, and deleted on logout. The UI shows an *Offline · cached HH:mm*
label when a refresh fails.

## Build & run

```bash
cd Android
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew assembleDebug          # or a local Gradle 8.9+
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.financetrack.debug/com.financetrack.MainActivity
```

Base URL lives in one place:

```kotlin
buildConfigField("String", "API_BASE_URL", "\"https://fintrack.dpdns.org/\"")
```

Cleartext is disabled globally (`network_security_config.xml`), no custom trust
anchors, no per-environment URLs in source.

## Verified on the emulator (API 31, `emulator-5556`)

| # | Test | Result |
|---|---|---|
| 1 | Fresh install → login screen, no skip | ✅ |
| 2 | Wrong password | ✅ inline *"Incorrect email or password."*, no token stored |
| 3 | `android@gmail.com` login | ✅ dashboard, name "Android" |
| 4 | Dashboard reflects server | ✅ ₹1,08,700 balance · ₹300 spent · 2 expenses |
| 5 | Expense list | ✅ *Hotel ₹200* / *Auto ₹100*, 26 Nov, correct categories |
| 6 | Accounts | ✅ 1 account (HDFC), masked by default |
| 7 | App restart with valid token | ✅ straight to dashboard |
| 8 | Sign out | ✅ login screen, `files/` cache deleted |
| 9 | Relaunch after sign-out | ✅ stays on login |
| 10 | Release build (R8) login + dashboard | ✅ |
| 11 | **Create expense in app (₹1, `[test] cafe`)** → `GET /expenses` shows `id=350` | ✅ |
| 12 | Edit in app (₹1 → ₹2) → server row updated | ✅ |
| 13 | Delete in app → server total back to 2 | ✅ |
| 14 | Create budget in app → server returns *Overall ₹5,000* | ✅ |
| 15 | Reports → **server** `/reports/export-pdf` → 3-page A4 PDF saved + opened | ✅ |
| 16 | Events list from server (`Goa`, code `AUON44`, ₹500) | ✅ |
| 17 | Event detail: members, categories, expenses, per-member split | ✅ |
| 18 | Who owes whom → server `settlements/calculate` → *Me → Test ₹150* | ✅ |
| 19 | Mark paid → settlement moves to Settled | ✅ |
| 20 | Invite → join code generated (multi-use) | ✅ |
| 21 | Join with code → event gains a member, detail loads populated | ✅ |
| 22 | Settings shows **Administration → Admin panel** for `role: admin` only | ✅ |
| 23 | Admin overview: 4 users · 2 active today · 1 new this week | ✅ |
| 24 | Admin users: 4 accounts with role and state pills | ✅ |
| 25 | Any account's detail shows activate / role / delete actions | ✅ |
| 26 | Own account shows a note instead (server blocks self role-change/delete) | ✅ |
| 27 | `test@gmail.com` → Promote to admin → `GET /admin/users` `role=admin` | ✅ |
| 28 | → Demote to user → API `role=user` (state restored) | ✅ |
| 29 | → Deactivate → API `is_active=false` → Activate → `true` (state restored) | ✅ |
| 30 | Audit logs tab lists all four actions with actor and timestamp | ✅ |
| 30 | **Release (R8)**: cold relaunch lands on Home, Admin panel loads, no crash | ✅ |
| 31 | Action snackbar ("Done") anchored **above the bottom tab bar**, not the top | ✅ |
| 32 | Events list shows server totals immediately (no need to open a card) | ✅ |
| 33 | `Banglore - 2` shows **₹12,334** in app = web (43 expenses, 3 pages) | ✅ |
| 34 | Event members count comes from the list aggregate, not an empty local list | ✅ |

Unit tests: **8/8** (`ApiContractTest`) — envelope shapes, UUID `user_id`,
float money, error-code mapping, unknown-key tolerance, https base URL.

## Admin section

Entry point is **Settings → Administration → Admin panel**, shown only when the
signed-in account has `role: admin`. The role is re-probed with
`GET /admin/dashboard` when Settings opens, so a role granted on the web appears
without signing out. Everything else in the app is unchanged — admin is opt-in,
not the default screen.

| Screen | Contents |
|---|---|
| Overview | total / active-today / new-this-week counts, usage note, links |
| Users | search by name or email, All/Active/Inactive filters, role and state pills |
| User detail | account + goal counts, last login, recent activity, actions |
| Audit logs | action, details, IP and date, newest first |

### Authorisation

There is **no client-side allow-list**. Any account the signed-in admin opens can
be activated, deactivated, promoted, demoted or deleted. Access is enforced by the
server:

- every route requires `@admin_required` (JWT role must be `admin`);
- the server refuses changing your own role, deactivating yourself, and deleting
  yourself;
- every action is written to `audit_logs`.

The app mirrors the self-protection rule: your own account shows a note instead of
action buttons, so you never trigger a guaranteed server rejection. All other
accounts show the full action set on a normal production build.

Verified round-trip on `test@gmail.com` (promote → demote, deactivate → activate),
confirmed against `GET /api/v1/admin/users` after each step; the account was
returned to its original state (`role: user`, active).

## Mobile integration notes

See [`../docs/WEB_TO_MOBILE_2026-12.md`](../docs/WEB_TO_MOBILE_2026-12.md) for the full web/API change list and Android implementation checklist.

## In-app updates

The app checks GitHub Releases every hour with WorkManager
(`UpdateWorker`, unique periodic work) and stores the latest release. A manual
**Settings → About → Check for updates** action is also available. It compares
the semantic version in the APK asset name (`FinanceTrack-X.Y.Z-release.apk`)
against `BuildConfig.VERSION_NAME`; the release tag is a fallback.

When an update exists, Settings shows the version, release notes, download
progress and an **Install** action. Installation uses Android's package
installer and always needs user confirmation. The APK checksum from GitHub's
asset `digest` is verified before install.

Release convention:

- tag: `vX.Y.Z`
- APK: `FinanceTrack-X.Y.Z-release.apk`
- checksum: `FinanceTrack-X.Y.Z-release.apk.sha256`
- increment `versionCode` for every release
- mark the release as latest, not draft/prerelease

The repository is public; unauthenticated GitHub API limit is 60 requests/hour,
so once per hour is safe. The current `v1.0` release contains a `1.1.0` APK,
which is older than the installed app, so it correctly reports “up to date”
until a newer correctly-versioned release is published.

## Publishing a release

1. Set `versionCode` (increment) and `versionName` (`X.Y.Z`) in `app/build.gradle.kts`.
2. Build `assembleRelease`, copy to `dist/X.Y.Z/FinanceTrack-X.Y.Z-release.apk`, and create the `.sha256`.
3. Tag and publish with a matching tag and asset name:
   ```bash
   git tag vX.Y.Z
   git push origin vX.Y.Z
   gh release create vX.Y.Z \
     dist/X.Y.Z/FinanceTrack-X.Y.Z-release.apk \
     dist/X.Y.Z/FinanceTrack-X.Y.Z-release.apk.sha256 \
     --title "FinanceTrack X.Y.Z" --notes-file RELEASE_NOTES.md --latest
   ```
4. Keep `tag == versionName` and `asset == FinanceTrack-X.Y.Z-release.apk`.
5. Never publish a higher tag with an older APK or vice versa.

The old `v1.0` release currently carries `FinanceTrack-1.1.0-release.apk`; it is older than the installed 1.2.2 app, so the checker correctly reports “up to date”. Publish a correctly tagged `v1.2.2` (or newer) release to activate updates.

## 1.2.2 mobile changes

- Dashboard period chips (this/last month, 3 months, year, custom dates) and `date_from`/`date_to`.
- Period expenses/income/savings-rate cards and daily trend from `daily_trend`.
- Expenses: date + payment filters and filtered total; Income: date filters and filtered total.
- Reports savings/flow comparisons follow the selected range (no fixed six-month chart).
- Event detail: owner Planning/Active/Closed status chips, View all expenses, member Paid/Share/Balance table.
- Event expenses: search/category/date filters and filtered total.
- Event Analytics tab: summary, category amounts, daily spend, budget burn, member contribution.
- Join dialog: code preview, existing-member chooser, `member_id` linking.
- Settlements use “A pays B” wording and theme colours.
- Version displayed from `BuildConfig.VERSION_NAME` (1.2.2).
- Event status is editable by joined participants, not only the owner.
- Notifications: Clear all with confirmation.
- Categories: remove default categories per account (hidden, not global delete).
- Expense amount calculator with expression support (`120 + 45 + 30`).
- Budget detail screen with History and Transactions tabs and Edit/View actions.
- GitHub Releases update checker with hourly WorkManager, Settings About UI, download progress, checksum verification and package-installer flow.
- Launcher icon and login-screen logo replaced with the FinanceTrack wallet mark (adaptive icon, legacy/round mipmaps, login drawable).

## Health endpoint

The backend exposes an unauthenticated health check at `/health` and
`/api/v1/health` (`status`, `service`, `database`, `time`); it returns 503 when
the database is unavailable. This is for monitoring, not the mobile app.

## Contract notes (server wins)

- Dashboard summary/charts accept `date_from` / `date_to`; responses add
  `range`, `period_*` totals and `daily_trend` while keeping old keys.
- Expense/income/event-expense lists return
  `summary.total_amount` and `summary.count` for the active filters.
- Event dashboard returns a `budget` object (`total`, `spent`, `remaining`,
  `percent_used`, `daily_burn`, `projected_total`, days) plus
  `member_spending[].paid/owed/net`.
- Event statuses are `planning`, `active`, `closed`; legacy `completed` is
  served as closed. `GET /events?status=closed` includes both. Statuses advance
  automatically on fetch when the event start/end dates pass.
- `GET /events/join-by-code/{code}` previews unclaimed members;
  `POST /events/join-by-code` accepts optional `member_id`.
- These fields are additive; the current Android screens ignore them until
  their mobile equivalents are added.

- `user_id` is a **UUID string** on every resource, including expenses (the
  brief's example showed `1` — the live server disagrees).
- `/accounts`, `/settings`, `/dashboard/*` return a **bare object/array** with no
  `pagination`; `/expenses`, `/income`, `/events`, `/notifications` paginate.
- The test account is **not empty**: 2 expenses + 1 account already exist.
- `/events/*` detail routes are undocumented in `/api/spec`; `GET /events`
  responds 200.
- `GET /events` returns aggregates (`total_spent`, `member_count`,
  `expense_count`), but `AppEvent` must map them by name. `GET /events/{id}/expenses`
  paginates at **20/page**, so the app walks every page (100/page) before summing.

## Verified the defining test

Expense created **inside the app** and confirmed by reading the API directly:

```
POST /api/v1/expenses   (app, ₹1, merchant "[test] cafe", account HDFC)
GET  /api/v1/expenses   → id=350  amount=1.0  merchant='[test] cafe'  account='HDFC'
```

Edited to ₹2 in the app → `GET /expenses/350` returned `2.0`.
Deleted in the app → total dropped from 3 back to 2.

## Known limits (server-side, by design)

- **Join codes are single-use by default.** The app requests `max_uses: 10`, so one
  code covers a group; a consumed code answers `INVALID_CODE` and the UI says so.
- Join/settle were exercised with a single account; a true two-person join needs a
  second account.
- Admin writes are limited only by the server's `admin` role and its self-action
  rules. No account allow-list is compiled into the app.
- No delta sync: a refresh re-reads the full lists (~13 calls). With a 200 req/hour
  IP limit, the app refreshes on demand only — never polls.
