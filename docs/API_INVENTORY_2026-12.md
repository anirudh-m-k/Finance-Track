# FinanceTrack API Inventory

**Generated from the Flask URL map — 2026-12-07**

This is the completeness checklist for the API. It lists every registered API route; the detailed request/response contracts are in `Readme.md` and `docs/WEB_TO_MOBILE_2026-12.md`.

## Health

| Method | Path | Auth | Notes |
|---|---|---|---|
| GET | `/health` | Public | Root alias; returns status/database/time |
| GET | `/api/v1/health` | Public | Same response; 503 when the database check fails |

## Routes

| Methods | Path | Auth | Notes |
|---|---|---|---|
| GET | `/api/docs` | Public |  |
| GET | `/api/spec` | Public |  |
| GET | `/api/v1/accounts` | JWT |  |
| POST | `/api/v1/accounts` | JWT |  |
| DELETE | `/api/v1/accounts/<int:account_id>` | JWT |  |
| GET | `/api/v1/accounts/<int:account_id>` | JWT |  |
| PUT | `/api/v1/accounts/<int:account_id>` | JWT |  |
| POST | `/api/v1/accounts/transfer` | JWT |  |
| GET | `/api/v1/admin/audit-logs` | Admin JWT |  |
| GET | `/api/v1/admin/dashboard` | Admin JWT |  |
| GET | `/api/v1/admin/users` | Admin JWT |  |
| DELETE | `/api/v1/admin/users/<user_id>` | Admin JWT |  |
| GET | `/api/v1/admin/users/<user_id>` | Admin JWT |  |
| PUT | `/api/v1/admin/users/<user_id>/role` | Admin JWT |  |
| PUT | `/api/v1/admin/users/<user_id>/status` | Admin JWT |  |
| POST | `/api/v1/auth/forgot-password` | Public |  |
| POST | `/api/v1/auth/login` | Public |  |
| POST | `/api/v1/auth/logout` | JWT |  |
| POST | `/api/v1/auth/register` | Public |  |
| POST | `/api/v1/auth/reset-password` | Public |  |
| POST | `/api/v1/auth/verify-reset-otp` | Public |  |
| GET | `/api/v1/budgets` | JWT |  |
| POST | `/api/v1/budgets` | JWT |  |
| DELETE | `/api/v1/budgets/<int:budget_id>` | JWT |  |
| GET | `/api/v1/budgets/<int:budget_id>` | JWT |  |
| PUT | `/api/v1/budgets/<int:budget_id>` | JWT |  |
| GET | `/api/v1/budgets/<int:budget_id>/history` | JWT |  |
| GET | `/api/v1/budgets/<int:budget_id>/transactions` | JWT |  |
| GET | `/api/v1/calendar/events` | JWT |  |
| GET | `/api/v1/dashboard/charts` | JWT | Optional `date_from`, `date_to`; adds `range`, `daily_trend`; monthly comparison follows range. |
| GET | `/api/v1/dashboard/insights` | JWT |  |
| GET | `/api/v1/dashboard/summary` | JWT | Optional `date_from`, `date_to`; adds range/period totals. |
| GET | `/api/v1/events` | JWT | `status=closed` includes legacy completed events. |
| POST | `/api/v1/events` | JWT | `status=closed` includes legacy completed events. |
| DELETE | `/api/v1/events/<int:event_id>` | JWT | `PUT` accepts status planning/active/closed. |
| GET | `/api/v1/events/<int:event_id>` | JWT | `PUT` accepts status planning/active/closed. |
| PUT | `/api/v1/events/<int:event_id>` | JWT | Owner can edit all fields; participants may change status only. |
| GET | `/api/v1/events/<int:event_id>/categories` | JWT |  |
| POST | `/api/v1/events/<int:event_id>/categories` | JWT |  |
| DELETE | `/api/v1/events/<int:event_id>/categories/<int:category_id>` | JWT |  |
| PUT | `/api/v1/events/<int:event_id>/categories/<int:category_id>` | JWT |  |
| GET | `/api/v1/events/<int:event_id>/dashboard` | JWT | Adds `budget`, standardised category/daily/member fields. |
| GET | `/api/v1/events/<int:event_id>/expenses` | JWT | Adds filtered `summary.total_amount`, `summary.count`. |
| POST | `/api/v1/events/<int:event_id>/expenses` | JWT | Adds filtered `summary.total_amount`, `summary.count`. |
| DELETE | `/api/v1/events/<int:event_id>/expenses/<int:expense_id>` | JWT |  |
| GET | `/api/v1/events/<int:event_id>/expenses/<int:expense_id>` | JWT |  |
| PUT | `/api/v1/events/<int:event_id>/expenses/<int:expense_id>` | JWT |  |
| GET | `/api/v1/events/<int:event_id>/expenses/download-bills` | JWT |  |
| GET | `/api/v1/events/<int:event_id>/export` | JWT |  |
| GET | `/api/v1/events/<int:event_id>/join-codes` | JWT |  |
| POST | `/api/v1/events/<int:event_id>/join-codes` | JWT |  |
| DELETE | `/api/v1/events/<int:event_id>/join-codes/<int:code_id>` | JWT |  |
| GET | `/api/v1/events/<int:event_id>/join-codes/<int:code_id>` | JWT |  |
| GET | `/api/v1/events/<int:event_id>/members` | JWT |  |
| POST | `/api/v1/events/<int:event_id>/members` | JWT |  |
| DELETE | `/api/v1/events/<int:event_id>/members/<int:member_id>` | JWT |  |
| PUT | `/api/v1/events/<int:event_id>/members/<int:member_id>` | JWT |  |
| GET | `/api/v1/events/<int:event_id>/participation` | JWT |  |
| GET | `/api/v1/events/<int:event_id>/settlements` | JWT |  |
| PUT | `/api/v1/events/<int:event_id>/settlements/<int:settlement_id>` | JWT |  |
| POST | `/api/v1/events/<int:event_id>/settlements/calculate` | JWT |  |
| POST | `/api/v1/events/join-by-code` | JWT | Optional `member_id` links an existing member. |
| GET | `/api/v1/events/join-by-code/<string:code>` | JWT | Preview event + unclaimed members. |
| GET | `/api/v1/expenses` | JWT | Adds filtered `summary.total_amount`, `summary.count`. |
| POST | `/api/v1/expenses` | JWT | Adds filtered `summary.total_amount`, `summary.count`. |
| DELETE | `/api/v1/expenses/<int:expense_id>` | JWT |  |
| GET | `/api/v1/expenses/<int:expense_id>` | JWT |  |
| PUT | `/api/v1/expenses/<int:expense_id>` | JWT |  |
| POST | `/api/v1/expenses/<int:expense_id>/duplicate` | JWT |  |
| POST | `/api/v1/expenses/bulk` | JWT |  |
| GET | `/api/v1/goals` | JWT |  |
| POST | `/api/v1/goals` | JWT |  |
| DELETE | `/api/v1/goals/<int:goal_id>` | JWT |  |
| GET | `/api/v1/goals/<int:goal_id>` | JWT |  |
| PUT | `/api/v1/goals/<int:goal_id>` | JWT |  |
| POST | `/api/v1/goals/<int:goal_id>/contribute` | JWT |  |
| POST | `/api/v1/goals/<int:goal_id>/withdraw` | JWT |  |
| GET | `/api/v1/income` | JWT | Adds filtered `summary.total_amount`, `summary.count`. |
| POST | `/api/v1/income` | JWT | Adds filtered `summary.total_amount`, `summary.count`. |
| DELETE | `/api/v1/income/<int:income_id>` | JWT |  |
| GET | `/api/v1/income/<int:income_id>` | JWT |  |
| PUT | `/api/v1/income/<int:income_id>` | JWT |  |
| GET | `/api/v1/notifications` | JWT |  |
| DELETE | `/api/v1/notifications` | JWT | Delete all notifications for the signed-in user (`deleted` count). |
| DELETE | `/api/v1/notifications/<int:notif_id>` | JWT |  |
| PUT | `/api/v1/notifications/<int:notif_id>/read` | JWT |  |
| PUT | `/api/v1/notifications/read-all` | JWT |  |
| GET | `/api/v1/recurring` | JWT |  |
| POST | `/api/v1/recurring` | JWT |  |
| DELETE | `/api/v1/recurring/<int:rt_id>` | JWT |  |
| GET | `/api/v1/recurring/<int:rt_id>` | JWT |  |
| PUT | `/api/v1/recurring/<int:rt_id>` | JWT |  |
| POST | `/api/v1/recurring/<int:rt_id>/pause` | JWT |  |
| POST | `/api/v1/recurring/<int:rt_id>/skip` | JWT |  |
| GET | `/api/v1/reports/export` | JWT | Optional `date_from`, `date_to`; CSV range. |
| GET | `/api/v1/reports/export-pdf` | JWT |  |
| GET | `/api/v1/reports/heatmap` | JWT | Optional `date_from`, `date_to`; default last 90 days. |
| GET | `/api/v1/reports/income-expense` | JWT | Optional `date_from`, `date_to`. |
| GET | `/api/v1/reports/savings` | JWT | Optional `date_from`, `date_to`; monthly buckets for the range. |
| GET | `/api/v1/reports/spending` | JWT | Optional `date_from`, `date_to`. |
| GET | `/api/v1/savings-pots` | JWT |  |
| POST | `/api/v1/savings-pots` | JWT |  |
| DELETE | `/api/v1/savings-pots/<int:pot_id>` | JWT |  |
| GET | `/api/v1/savings-pots/<int:pot_id>` | JWT |  |
| PUT | `/api/v1/savings-pots/<int:pot_id>` | JWT |  |
| POST | `/api/v1/savings-pots/<int:pot_id>/deposit` | JWT |  |
| GET | `/api/v1/savings-pots/<int:pot_id>/transactions` | JWT |  |
| POST | `/api/v1/savings-pots/<int:pot_id>/withdraw` | JWT |  |
| GET | `/api/v1/settings` | JWT |  |
| PUT | `/api/v1/settings` | JWT |  |
| POST | `/api/v1/settings/backup` | JWT |  |
| GET | `/api/v1/settings/categories` | JWT | Excludes categories hidden by this user. |
| POST | `/api/v1/settings/categories` | JWT |  |
| DELETE | `/api/v1/settings/categories/<int:cat_id>` | JWT | Deletes a custom category or hides a default category for this user. |
| POST | `/api/v1/settings/change-password` | JWT |  |
| POST | `/api/v1/settings/delete-account` | JWT |  |
| POST | `/api/v1/settings/export-data` | JWT |  |
| POST | `/api/v1/settings/request-delete-otp` | JWT |  |
| POST | `/api/v1/settings/restore-backup` | JWT |  |

## New/changed contracts in this release

- Dashboard: `date_from`/`date_to`; `range`, `period_expenses`, `period_income`, `period_net`, `period_savings_rate`, `expense_count`, `income_count`, `daily_trend`.
- Expenses/income/event expenses: `summary.total_amount`, `summary.count`.
- Reports: explicit date range on all endpoints, including CSV export.
- Event dashboard: `budget` object, `category_breakdown[].total`, `daily_spending[].total`, `member_spending[].paid/owed/net`.
- Join: `GET /events/join-by-code/{code}`, optional `member_id` on POST.
- Event status: planning/active/closed; legacy completed maps to closed; auto-transition on fetch.
- Health: `/health` and `/api/v1/health`, unauthenticated and rate-limit exempt.
- Notifications: `DELETE /notifications` removes all notifications.
- Categories: default categories can be hidden per user; `GET /settings/categories` omits hidden IDs.
- Event status: participants may change status; other fields remain owner-only.
