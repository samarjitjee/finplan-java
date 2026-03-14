# FinPlan Java Migration

## What this project is

FinPlan is a personal financial planning application. The original is a VB.NET WinForms desktop app
located at `Z:\My Drive\FinPlan\FinPlan1.0\FinPlan1.0\`. It is being migrated screen by screen to a
Spring Boot + React web application running on localhost, backed by the same MySQL database.

## Repository layout

```
D:\finplanjava\
├── finplan-api\        ← Spring Boot 3.x REST API (Java 17, Maven)
└── finplan-ui\         ← React 19 + Vite frontend
```

The Google Drive copy of the source is at `Z:\My Drive\FinPlan\FinplanJava\`. Edits should be made
in `D:\finplanjava\` (local) because `node_modules` cannot be installed on Google Drive due to
filesystem locking.

## Database

- Engine: MySQL 8.0.41
- Schema: `sch_finplan`
- Connection: configured in `finplan-api\src\main\resources\application.properties`
- DB access pattern: **JdbcTemplate only** (no JPA/Hibernate) — the schema has complex hand-written
  SQL and stored procedures that JPA would fight with.

### Key DB objects

**Tables (relevant to transaction tab):**
- `t_transaction_record` — main ledger (soft delete via `tr_rec_status`: Insert/Update/Delete)
- `t_schedule_master` / `t_schedule_detail` — recurring scheduled transactions
- `t_account_master` / `t_account_version` / `t_account_version_modes` — account definitions
- `t_category_master` / `t_category_version` — expense/income/transfer categories
- `t_account_checks` — check number inventory per account
- `t_transaction_attachments` / `t_transaction_attachments_gdrive` — file attachments
- `t_parameter_details` — app config (currencies, log level, etc.)
- `t_configuration` — key/value config (transaction modes, etc.)

**Views (created as part of this migration work):**
- `v_current_account_version` — latest version row per account (avoids repeated double-subquery
  `WHERE (av_name, av_date) IN (SELECT av_name, MAX(av_date) ... GROUP BY av_name)`)
- `v_transaction_attachments` — existing view from VB app
- `v_account_transactions` — existing view from VB app

**Stored procedures (called from Java, not rewritten yet):**
- `getAccountsBalanceOnNonFutureDate`
- `popDailyAssetData`
- `buildRollingBalanceSmartly`
- `getDailyTrans`
- `getAccountTransactionInRange`
- `getAccountTransactionInRangeOnGroup`
- `getEntryRulesForDay`
- `getZeroBalanceAccounts`
- `getdtaccountspread`

**Stored functions (called inline in SQL):**
- `get_acc_status(am_name)` — returns 'Active' or 'Closed'
- `get_acc_balance(am_name, date)` — current balance
- `get_unitsOnDate(symbol, date)` — units held on a date
- `get_currency_conversion_rate(from, to, date)` — exchange rate

**Indexes added during this session (run on DB if not already applied):**
```sql
DROP INDEX idx_av_name_date ON t_account_version;  -- redundant, duplicates PK

ALTER TABLE t_reminder_detail
  ADD INDEX idx_rd_next_reminder_date (rd_next_reminder_date);

ALTER TABLE t_account_master
  ADD INDEX idx_am_base_currency (am_base, am_currency);
```

**View created during this session:**
```sql
CREATE OR REPLACE VIEW v_current_account_version AS
SELECT t1.*
FROM t_account_version t1
INNER JOIN (
    SELECT av_name, MAX(av_date) AS max_date
    FROM t_account_version
    GROUP BY av_name
) t2 ON t1.av_name = t2.av_name AND t1.av_date = t2.max_date;
```

## Spring Boot API structure

```
finplan-api\src\main\java\com\finplan\
├── FinplanApiApplication.java
├── config\
│   └── CorsConfig.java             — allows localhost:5173 and localhost:3000
├── controller\
│   ├── HealthController.java       — GET /api/health
│   ├── ReferenceController.java    — categories, accounts, modes, currencies, checks
│   └── TransactionController.java  — full CRUD + scheduled transactions
├── model\
│   ├── Transaction.java
│   ├── TransactionRequest.java     — create/update payload from React
│   ├── TransactionFilter.java      — all filter params for the list query
│   ├── ScheduledTransaction.java
│   └── PagedResult.java            — { data, page, size, totalCount }
├── repository\
│   ├── ReferenceRepository.java    — dropdown data queries
│   └── TransactionRepository.java  — list (dynamic WHERE), insert, soft-delete,
│                                     check management, scheduled CRUD
└── service\
    ├── ReferenceService.java
    └── TransactionService.java     — split transaction logic, check open/close,
                                      update = softDelete old + insert new with ref_key
```

## REST API endpoints (implemented)

```
GET    /api/health
GET    /api/categories?secureLevel={n}
GET    /api/accounts?secureLevel={n}&mode={m}&direction={In|Out}   ← cascaded (entry form)
GET    /api/accounts?secureLevel={n}                               ← all active (filter)
GET    /api/accounts/{name}/currency
GET    /api/accounts/{name}/checks
GET    /api/modes
GET    /api/currencies
GET    /api/transactions?page=&size=&secureLevel=&fromDate=&toDate=
                        &accounts=&categories=&currencies=&modes=
                        &amountLow=&amountHigh=&checkLow=&checkHigh=&checksNa=
                        &group=&description=&attachmentOnly=
POST   /api/transactions
PUT    /api/transactions/{key}
DELETE /api/transactions/{key}
GET    /api/transactions/scheduled?secureLevel={n}
DELETE /api/transactions/scheduled/{key}
```

## React UI structure

```
finplan-ui\src\
├── App.jsx
├── api\
│   ├── client.js                   — Axios base client (baseURL: localhost:8080/api)
│   ├── transactions.js             — CRUD + scheduled API calls
│   └── reference.js                — dropdown API calls
└── pages\transactions\
    ├── TransactionPage.jsx         — main page: state, pagination, filter, load orchestration
    ├── TransactionGrid.jsx         — TanStack Table v8 grid with edit + delete per row
    ├── TransactionForm.jsx         — entry/edit form, cascading dropdowns, split months, check field
    ├── ScheduledGrid.jsx           — upcoming scheduled transactions
    └── FilterPanel.jsx             — full filter modal (all filter fields matching VB app)
```

## Auth / security (current state)

Auth is **not yet implemented**. `secureLevel` and `userId` are hardcoded in `TransactionController.java`:
```java
private static final String DEV_USER   = "dev";
private static final int    DEV_SECURE = 1;
```
When auth is added later, replace these with values from the session/JWT.

## How to run

**API:**
```
cd D:\finplanjava\finplan-api
mvn spring-boot:run
# runs on http://localhost:8080
```

**UI:**
```
cd D:\finplanjava\finplan-ui
npm install       # only needed once / after package.json changes
npm run dev
# runs on http://localhost:5173
```

## Migration status

| Phase | Description | Status |
|-------|-------------|--------|
| 1 | Scaffolding, DB connection, health endpoint | ✅ Done |
| 2 | Reference data APIs (categories, accounts, modes, currencies, checks) | ✅ Done |
| 3 | Transaction list API + grid with pagination | ✅ Done |
| 4 | Transaction CRUD (add, edit, soft-delete, split, check management) | ✅ Done |
| 5 | Scheduled transactions panel | ✅ Done |
| 6 | Filter dialog | ✅ Done |
| 7 | File attachments | ⏳ Not started |
| — | Overview tab | ⏳ Not started |
| — | Reports tab | ⏳ Not started |
| — | Admin tab | ⏳ Not started |
| — | Utilities tab | ⏳ Not started |
| — | Auth / login screen | ⏳ Not started |
| — | NSE Python script → Java | ⏳ Not started |

## Original VB.NET app — key context

- `Frm_BaseForm.vb` is the monolithic main form (~11,500 lines). All tabs live in it.
- Transaction logic is in the `#Region "TRN"` section around lines 4057–5436.
- `TransactionFilterForm.vb` is the filter dialog (427 lines).
- `Common.vb` holds shared utilities: `getSQLResultSetInDataTable`, `executeNonQuery`, DB helpers.
- Security: `isUserSecure` (0 = standard, 1 = secure/admin). All queries filter by this.
- Soft delete pattern: `tr_rec_status` = 'Insert' | 'Update' | 'Delete'. Updates insert a new row
  with `tr_rec_status='Update'` and `tr_ref_key` pointing to the old row, then mark old as 'Delete'.

## Decisions made

- JdbcTemplate over JPA — existing stored procs and complex queries make JPA impractical.
- No complex Java patterns for now — straightforward controller → service → repository layering only.
- Stored procedures kept as-is in DB, called from Java via `jdbc.call(...)` when needed.
- Python NSE stock script deferred — will be converted to Java when the Overview tab is migrated.
- `v_current_account_version` view created to replace repeated double-subquery pattern in code.
- `node_modules` must stay local (D:\) — cannot install on Google Drive (filesystem locking).
