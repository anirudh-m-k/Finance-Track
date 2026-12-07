# Web → Mobile Integration Changes

**Date:** 2026-12-05  
**Scope:** Web application + REST API; Android UI is not changed yet  
**Compatibility:** Every API change is additive. Existing Android builds should keep working, but they will not show the new data until the screens are updated.

Use this document as the implementation checklist for the mobile app.

---

## 1. Summary of changes

The web app moved from fixed “current month / last 7 days / last 6 months” views to a selected reporting period, added server-side filtered totals, made event analytics usable, and added explicit event statuses and existing-member joining.

No database schema migration was required. Event statuses use the existing `events.status` string column.

### Changed areas

1. Dashboard period analytics
2. Filtered totals on expense/income lists
3. Reports date-range consistency
4. Event detail/analytics/settlements
5. Event statuses and filters
6. Join-by-code with an existing member
7. Web-only branding and navigation

---

## 2. API changes

Base URL: `https://<host>/api/v1`

### 2.1 Dashboard

| Endpoint | Change |
|---|---|
| `GET /dashboard/summary` | Accepts optional `date_from`, `date_to` (`YYYY-MM-DD`) |
| `GET /dashboard/charts` | Accepts optional `date_from`, `date_to` |
| `GET /dashboard/insights` | Unchanged |

If dates are omitted, the old current-month/current-week behaviour is kept.

New response fields on `/dashboard/summary`:

```json
{
  "range": {
    "date_from": "2026-11-01",
    "date_to": "2026-11-30",
    "is_custom": true
  },
  "period_expenses": 24500.0,
  "period_income": 60000.0,
  "period_net": 35500.0,
  "period_savings_rate": 59.2,
  "expense_count": 42,
  "income_count": 3
}
```

New fields on `/dashboard/charts`:

```json
{
  "range": {
    "date_from": "2026-11-01",
    "date_to": "2026-11-30",
    "is_custom": true
  },
  "daily_trend": [
    { "date": "2026-11-01", "amount": 0.0 }
  ]
}
```

`weekly_trend` is kept as an alias for compatibility. `monthly_comparison` now follows a custom range; without dates it remains the last six months.

### 2.2 Expense, income and event-expense lists

These endpoints now return a filtered aggregate next to `pagination`:

```json
{
  "summary": {
    "total_amount": 94832.0,
    "count": 236
  }
}
```

Applies to:

- `GET /expenses`
- `GET /income`
- `GET /events/{event_id}/expenses`

The sum uses exactly the same filters as the rows: search, category, date range, payment method (expenses) and paid-by member (event expenses).

**Mobile rule:** display this server total; do not sum only the current page.

### 2.3 Reports

Every report endpoint accepts optional explicit dates:

- `GET /reports/spending?date_from=&date_to=`
- `GET /reports/income-expense?date_from=&date_to=`
- `GET /reports/savings?date_from=&date_to=`
- `GET /reports/heatmap?date_from=&date_to=`
- `GET /reports/export?date_from=&date_to=&format=csv`

`GET /reports/export-pdf?date_from=&date_to=` was already date-based.

Behaviour:

- `savings` returns monthly buckets clipped to the selected range. A one-month selection returns one bucket.
- `heatmap` uses the selected range; without dates it keeps the last-90-days default.
- CSV and PDF must use the same range as the on-screen report.
- Legacy `period`, `year` and `month` parameters remain supported when dates are omitted.

### 2.4 Event detail aggregation

`GET /events/{event_id}/dashboard` is the single source for event analytics.

Existing fields are standardised:

```json
{
  "summary": {
    "total_spent": 14596.0,
    "budget": null,
    "remaining": null,
    "percent_used": null,
    "member_count": 3,
    "avg_per_member": 4865.33,
    "expense_count": 33,
    "pending_settlements": 1,
    "daily_burn_rate": 3649.0,
    "warnings": []
  },
  "budget": null,
  "category_breakdown": [
    {
      "category_id": 37,
      "name": "Accommodation",
      "color": "#8b5cf6",
      "total": 6833.0,
      "count": 3
    }
  ],
  "member_spending": [
    {
      "member_id": 9,
      "name": "Anirudh",
      "color": "#6366f1",
      "paid": 4406.0,
      "owed": 8362.0,
      "net": -3956.0
    }
  ],
  "daily_spending": [
    { "date": "2026-09-26", "total": 8240.0, "count": 13 }
  ],
  "recent_expenses": []
}
```

When a budget exists:

```json
{
  "budget": {
    "total": 13432.0,
    "spent": 10123.0,
    "remaining": 3309.0,
    "percent_used": 75.4,
    "daily_burn": 2024.6,
    "projected_total": null,
    "days_elapsed": 5,
    "days_remaining": null
  }
}
```

`projected_total` / `days_remaining` are `null` when the event has no end date. `budget` is `null` when no budget was set.

### 2.5 Event statuses

Allowed statuses:

```
planning | active | closed
```

Legacy note:

- Existing `completed` rows are treated as `closed`.
- `archived` is still readable but is no longer exposed as a web filter tab.

Endpoints:

- `PUT /events/{event_id}` accepts `status` (`planning`, `active`, `closed`).
- `GET /events?status=closed` also returns legacy `completed` events.
- `GET /events?status=planning|active` filters normally.

Automatic transition on API fetch:

- `planning` → `active` when `start_date <= today`.
- `planning`/`active` → `closed` when `end_date < today`.
- A manually `closed` event is never reopened.
- Transition happens on the next API request; there is no background cron job.

### 2.6 Join-by-code with an existing member

New preview endpoint:

```
GET /events/join-by-code/{code}
```

Response:

```json
{
  "success": true,
  "data": {
    "event": { "id": 7, "name": "Banglore", "member_count": 3 },
    "members": [
      { "id": 9, "name": "Anirudh", "color": "#6366f1", "linked_user_id": null },
      { "id": 10, "name": "Aishu", "color": "#f59e0b", "linked_user_id": null }
    ],
    "already_joined": false
  }
}
```

Join request:

```
POST /events/join-by-code
Content-Type: application/json

{
  "code": "MGDA9L",
  "member_id": 10
}
```

- `member_id` is optional.
- If supplied, the server links that existing member to the signed-in user instead of creating a duplicate slot.
- The member must belong to the event, must be unclaimed, and cannot be linked to another account.
- Omit `member_id` to create a new member slot.

---

## 3. Web-only changes (no mobile API impact)

These do not need a mobile equivalent, though the Android app may copy the visual intent:

- Login redirects every role to `/dashboard`; admin remains in the sidebar.
- Dashboard period toolbar styling.
- Event status segmented control and badge colours.
- Event detail layout: prominent **Expenses** button, member-spending table, organised recent expenses.
- Settlements wording/cards and theme colours.
- Analytics event-snapshot panel and category amount rows.
- **New FinanceTrack logo** in the sidebar, landing, auth pages, admin panel and favicon.
- Event create-step “Add Custom Category” button sizing.
- Reports “Failed to load reports” flash bug fixed (missing savings title element).

The logo can be reused for the Android launcher icon later, but no Android icon change was made in this round.

---

## 4. Android implementation checklist

### 4.1 Models

| Existing model | Addition |
|---|---|
| `DashboardSummary` | `range`, `period_expenses`, `period_income`, `period_net`, `period_savings_rate`, `expense_count`, `income_count` |
| `DashboardCharts` | `range`, `daily_trend` (or use `weekly_trend`) |
| Expense/income list response | `summary.total_amount`, `summary.count` |
| `AppEvent` | already has `status`, `budget`, `total_spent`, `member_count`; add `closed` handling |
| Event dashboard model | `summary`, `budget`, `category_breakdown[].total`, `member_spending[].paid/owed/net`, `daily_spending[].total`, `recent_expenses` |
| Join preview model | event id/name/member_count; members id/name/color/linked_user_id; `already_joined` |
| Settlement model | already has `from_member_name`, `to_member_name`, `amount`, `is_completed` |

Use `ignoreUnknownKeys = true`; the current app already does.

### 4.2 Screens to add or update

1. **Dashboard**
   - Add a period picker: this month, last month, last 3 months, this year, custom.
   - Send `date_from`/`date_to` to summary and charts.
   - Show period expenses/income/savings rate, not fixed “monthly” values.

2. **Expenses / Income**
   - Under the filter bar or near the Add button, show `Filtered: ₹X · N entries` from `summary`.
   - Hide it when no filter is active.

3. **Reports**
   - One range picker for page + CSV + PDF.
   - Pass dates to all report endpoints.
   - Savings trend: use monthly buckets; one/two buckets should still render (bar chart is a good fallback).

4. **Event detail**
   - Hide the **Remaining** card when `budget == null`.
   - Show a visible **View Expenses** action.
   - Render member spending as Paid / Share / Balance with explanation.
   - Replace the status dropdown with Planning / Active / Closed for organisers.
   - Refresh after status changes; destroy old charts before rebuilding (the web duplicate-chart bug).

5. **Event analytics**
   - Use `/events/{id}/dashboard`.
   - Category chart + category amount rows.
   - Daily spending trend.
   - Budget burn card only when `budget != null`.
   - Member contribution chart: Paid vs Share.

6. **Settlements**
   - Use `from_member_name` / `to_member_name` and plain wording:
     “A pays B ₹X”.
   - Show member balances as Paid / Share / Balance.

7. **Join with code**
   - After entering a code, call the preview endpoint.
   - If `already_joined`, open the event.
   - If unclaimed members exist, show a chooser:
     “I’m already listed as …” or “Join as a new member”.
   - Post `member_id` when selected.

### 4.3 Repository methods

Add to the Android data layer:

```kotlin
suspend fun dashboard(from: String? = null, to: String? = null): DashboardData
suspend fun charts(from: String? = null, to: String? = null): DashboardCharts
suspend fun previewJoinCode(code: String): JoinPreview
suspend fun joinByCode(code: String, memberId: Int?): AppEvent
suspend fun updateEventStatus(eventId: Int, status: String): AppEvent
suspend fun eventDashboard(eventId: Int): EventDashboard
```

Existing `ServerApi.get/post/put` already supports these calls.

---

## 5. Mobile testing checklist

1. Log in as an admin → lands on Dashboard, not Admin.
2. Dashboard: switch each period; verify values change and custom dates work.
3. Expenses/Income: apply one filter, verify server total equals the visible filtered set, not just the page.
4. Reports: select a range; verify summary, charts and CSV/PDF totals agree.
5. Event without budget: Remaining card hidden.
6. Event with budget: Remaining card and burn data shown.
7. Change status Planning → Active → Closed; charts must not duplicate.
8. Event analytics: category amounts, daily trend, member paid/share, budget burn.
9. Join with a code: choose an existing unclaimed member; confirm no duplicate member is created.
10. Confirm legacy `completed` events appear under Closed.

---

## 6. Known backend issues for the mobile work

1. **Forgot-password email is not configured in production.** The APIs exist, but there are no `MAIL_*` variables in `/etc/fintrack/fintrack.env`; the app falls back to `localhost:1025` and logs `Connection refused`. The Android OTP screen should not be built until SMTP works.
2. **OTPs are in memory.** A restart loses them. Move to `OtpToken`/Redis before relying on resets.
3. **`send_email()` swallows failures.** The API currently reports success even when delivery fails.
4. **Event expenses have no `payment_method` column**, so there is no payment-method filter on event expenses. Adding one requires a migration and form field.
5. **Status auto-transition runs on fetch**, not on a scheduler. Mobile should refresh event status before displaying it.

---

## 7. Files touched in the web change

API/services:

- `app/api/dashboard.py`
- `app/api/expenses.py`
- `app/api/income.py`
- `app/api/event_expenses.py`
- `app/api/events.py`
- `app/api/event_dashboard.py`
- `app/api/reports.py`
- `app/services/event_service.py`
- `app/utils/constants.py`

Web UI:

- `app/templates/dashboard/index.html`
- `app/templates/expenses/index.html`
- `app/templates/income/index.html`
- `app/templates/reports/index.html`
- `app/templates/events/{index,detail,analytics,settlements,expenses,join,create}.html`
- `app/static/js/auth.js`
- `app/static/css/app.css` (rebuilt)

Branding:

- `app/static/img/*`
- `app/static/site.webmanifest`
- `app/templates/{base,base_public,admin/base}.html`
- auth/landing/sidebar templates

Docs:

- `Readme.md`
- `Android/README.md`
- `Android-Development.md`
- `Implementation.md`
- `logs.md`
- `docs/WEB_TO_MOBILE_2026-12.md` (this file)

---

## 8. Android 1.2.2 implementation status

Implemented in the Android client (`versionCode 5`, `versionName 1.2.2`):

- Dashboard period chips and API date parameters
- Period expense/income/savings-rate cards and daily trend
- Expense filters (date/payment) and filtered totals
- Income date filters and filtered totals
- Reports comparisons scoped to the selected range
- Event status chips (Planning / Active / Closed) for the organiser
- Prominent View all expenses action
- Member Paid / Share / Balance table
- Event expense search/category/date filters and filtered total
- Event Analytics tab (summary, categories, daily spend, budget burn, member contribution)
- Join dialog with code preview and existing-member chooser
- Clearer settlement wording and colours
- Version labels read from `BuildConfig.VERSION_NAME` (1.2.2)
- In-app update checker: hourly WorkManager, banner, Settings dialog, download/checksum/install
- Participant event status changes
- Clear-all notifications
- Per-user default category removal
- Expense amount calculator
- Budget detail History/Transactions screen
- Launcher icon uses the FinanceTrack wallet mark
- Launcher icon and login-screen logo replaced with the FinanceTrack wallet mark (adaptive icon, legacy/round mipmaps, login drawable)

**Deployment dependency:** the production API must be updated before period selection, join preview, `closed` status and event budget analytics behave live. The APK is backward-compatible but those features fall back to old server behaviour until the web/API change is deployed.

## 9. In-app update checker (Android 1.2.2)

- GitHub repo: `anirudh-m-k/Finance-Track` (public)
- Check: `GET https://api.github.com/repos/anirudh-m-k/Finance-Track/releases/latest`
- Schedule: WorkManager periodic work every 1 hour; network required
- Version source: asset name `FinanceTrack-X.Y.Z-release.apk` (tag fallback)
- Checksum: GitHub asset `digest` (`sha256:...`)
- Download: OkHttp to `cacheDir/updates/`
- Install: Android package installer via FileProvider; `REQUEST_INSTALL_PACKAGES`
- UI: Settings → About → Check for updates; release notes/progress/install
- No silent install is possible; the user confirms every update
- Release ordering: `vX.Y.Z` tag and matching `FinanceTrack-X.Y.Z-release.apk`;
  increment `versionCode`; publish as latest

Current release `v1.0` contains `FinanceTrack-1.1.0-release.apk`, so newer
builds correctly see no update until a correctly-versioned newer release is
published. The repository owner must publish `v1.2.2` (or later) through GitHub using a matching tag and asset name. See `Android/README.md` → “Publishing a release”.

The app also schedules a one-time check at start-up so the update banner appears without waiting for the first hourly run.

## 10. Compatibility statement

- No endpoint removed.
- No database migration.
- Old fields retained.
- Android can continue calling the old shapes; new fields are additive.
- Event status `completed` remains readable as Closed.
