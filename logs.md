# Finance-Track Development Log

## Phase 1: Project Scaffolding & Database Foundation

### Initial Setup
- Created project directory structure with all necessary folders
- Configured Flask application factory pattern
- Implemented all database models (User, Category, Account, Expense, Income, RecurringTransaction, Budget, Goal, GoalContribution, SavingsPot, SavingsPotTransaction, Notification, Setting, AuditLog, ReportsCache, OtpToken)
- Set up REST API endpoints for all 13 modules (auth, expenses, income, accounts, recurring, budgets, goals, savings pots, dashboard, reports, calendar, notifications, settings)
- Implemented JWT Bearer token authentication with UUID user identification
- Set up Tailwind CSS build pipeline
- Created utility files (constants, filters, helpers, decorators, validators)
- Created services (email, audit, scheduler jobs, export, backup)
- Set up pytest infrastructure with fixtures
- Created Implementation.md and logs.md

### Key Architecture Decisions
- Flask application factory pattern for clean configuration
- JWT Bearer token for all API authentication
- UUID for user identification
- Ownership verification on all endpoints
- REST API architecture with JSON responses
- Tailwind CSS for premium UI
- ApexCharts for data visualization
- APScheduler for recurring task automation

## Phase 2: Authentication & Frontend

### Landing Page & Auth Pages
- Built landing page with hero section, features, benefits, testimonials, CTA
- Created login page with email/password form
- Created registration page with same-page OTP verification
- Created forgot password page with OTP-based reset flow
- Implemented password strength checker

### Base Layout & Components
- Created base_public.html for public pages
- Created base.html for authenticated pages with sidebar + topbar
- Built sidebar component with navigation links
- Built topbar component with theme toggle, notifications, user menu
- Built flash messages component for toast notifications

### JavaScript Files
- Created api.js - Fetch wrapper with JWT auth headers and error handling
- Created app.js - Theme toggle, sidebar toggle, user menu, auth check
- Created auth.js - Login, register, forgot password form handlers

### Swagger UI
- Configured Flasgger for OpenAPI documentation
- Swagger UI accessible at /api/docs
- OpenAPI spec available at /api/spec

### Error Pages
- Created 404.html and 500.html error pages

---

## December 2026 — Period analytics, report ranges & event UX

- Dashboard: period selector (this/last month, last 3 months, this year, custom)
- API: `date_from` / `date_to` added to dashboard summary and charts
- Expenses/income/event expenses: filtered `summary.total_amount` + `count`; web badges
- Reports: one shared range for page, CSV and PDF; savings/heatmap honour explicit dates
- Event analytics: fixed field mismatches, added budget burn/projection and member paid/share chart
- Event status: added `closed`, removed silent auto-transition, owner Active/Closed selector
- Event list: filters simplified to All / Planning / Active / Closed; theme-consistent badges
- Join by code: preview endpoint + optional `member_id` links an existing member instead of duplicating
- Event detail: remaining card hidden without budget, View Expenses button, member table, cleaner recent expenses
- Settlements: plain-language payer/receiver cards, paid/share/balance table, theme colours
- Create event: status selector and compact Add Custom Category button
- Documentation: Readme, Android README, Android-Development and Implementation updated

- Dashboard period toolbar aligned and restyled to match the application theme
- Reports savings trend now follows the selected range (bar for one/two buckets, line for longer ranges)
- Event status changes no longer duplicate ApexCharts; charts are destroyed and rebuilt
- Planned events auto-activate at their start date and auto-close after their end date
- Event status control replaced with a segmented Planning / Active / Closed control
- Event analytics added an event snapshot panel and category amount rows
- Reports: fixed the false "Failed to load reports" flash caused by a missing savings title element; savings chart is now range-aware and shows a single-month bar

- Replaced the placeholder wallet SVG with the supplied FinanceTrack logo across the sidebar, landing, auth, terms/privacy and admin pages
- Added generated favicon.ico, PNG favicons, Apple touch icon and web manifest links

- Added `docs/WEB_TO_MOBILE_2026-12.md` documenting all web/API changes and the Android implementation checklist

- Android 1.2.0 implemented: period dashboard, filtered totals, range-aware reports, event status/analytics, join-existing-member, clearer settlements
- Built `FinanceTrack-1.2.0-debug.apk` and `FinanceTrack-1.2.0-release.apk`

- Android launcher icon replaced with the FinanceTrack wallet mark (adaptive icon and legacy/round mipmaps); rebuilt 1.2.0 artifacts

- Added Android in-app update checker (GitHub Releases, hourly WorkManager), Settings About UI, download/checksum/install flow, REQUEST_INSTALL_PACKAGES
- Version bumped to 1.2.1 / versionCode 4; release assets built

- Replaced the dashboard/login Material icon with the FinanceTrack wallet logo on the Android login screen; rebuilt 1.2.1 artifacts

- Added unauthenticated `/health` and `/api/v1/health` endpoints (DB check, 503 on failure, rate-limit exempt)
- Generated `docs/API_INVENTORY_2026-12.md` from the Flask URL map (120 routes) and linked it from the README

- Event status: joined participants can update status; owner-only fields protected; clients show can_update_status
- Notifications: DELETE /notifications clears all; web and Android Clear all actions
- Categories: Rental/Gifts moved to expense defaults; income history reassigned to Other; per-user default category hiding via settings.hidden_categories
- Android: expense calculator, budget detail/history/transactions screen, participant status UI

- Mobile bugfix branch `mobile-bugfix-1`: participant status updates, clear-all notifications, category removal/move, calculator, budget history; version 1.2.2 / code 5
