# Calderbridge Bank: customers and loan origination

One place for Calderbridge's branch customers and the loans they apply for:

- **Customers.** 152 customers registered at eighteen branches across the north of England, Wales and Scotland, with
  every visit, call, email and identity check logged against them.
- **Loan applications.** Taken in branch, keyed in by the Lending team, or made online by the customer. Worked through
  screening (with a credit check), underwriting and approval to payout; or declined, or withdrawn. Every stage change
  is kept, with who made it, when and why.
- **In flight.** How much the bank may yet lend, by stage and by product, in one call. The figure Rosalind takes to the
  Thursday credit committee.
- **Approval authority.** Nobody approves their own application, and anything over £50,000 needs a credit manager.
- **Branches** see their own branch's customers and applications.
- **Customers** follow their own applications with an account, and apply online. Anyone can check where an application
  has got to with its reference and the applicant's date of birth.

This repository holds the Spring Boot API (`backend/`, Java 21, MySQL, Flyway). The frontend does not exist yet: you
build it, in `frontend/`. The API and the database use UTC for instants; the interface always shows times in UK time
(`Europe/London`), which is GMT in winter and BST in summer. Money is always sent as a **string** (see
[Money](#money)).

## Contents

1. [What you need](#what-you-need)
2. [Quick start](#quick-start)
3. [Signing in](#signing-in)
4. [Try the whole flow](#try-the-whole-flow)
5. [Screens and rules](#screens-and-rules)
6. [The API at a glance](#the-api-at-a-glance)
7. [Configuration reference](#configuration-reference)
8. [The database](#the-database)
9. [Tests and checks](#tests-and-checks)
10. [Troubleshooting](#troubleshooting)
11. [Security notes](#security-notes)
12. [Project layout](#project-layout)

## What you need

| Tool | Version | Check |
|---|---|---|
| JDK | 21 or newer | `java -version` |
| Maven | 3.9 or newer (there is no wrapper) | `mvn -version` |
| MySQL | 8 or newer | `mysql --version` |
| Node.js | whatever your chosen frontend tooling needs | `node -v` |
| `openssl` | any (makes the signing secret) | `openssl version` |

The commands below are for bash or zsh (macOS, Linux, WSL, Git Bash). On Windows PowerShell, the `mysql` line is
`Get-Content db-setup\01-create-users.sql | mysql -u root -p` (use the full path to `mysql.exe` if it is not on your PATH).

## Quick start

About five minutes. Two things run side by side: the database and the backend. Your frontend is a third, once you have
built it.

### 1. Get a database

With your own MySQL 8+ server running, run the setup script once as root. It creates the empty database, a test
database and the application's user, and lets the application create the triggers its schema needs. It does not load
any data: the backend does that on its first start (step 3).

```bash
mysql -u root -p < db-setup/01-create-users.sql
```

Your own server listens on **3306**, which is what the backend expects by default.

### 2. Configure the backend

The backend will not start without a signing secret for login tokens (32 bytes or more). Keep your local settings in a
file that git ignores:

```bash
cp backend/config/application.properties.example backend/config/application.properties
# put a freshly generated secret in it:
sed -i.bak "s|^calderbridge.jwt.secret=.*|calderbridge.jwt.secret=$(openssl rand -base64 48)|" backend/config/application.properties
rm backend/config/application.properties.bak
```

Spring Boot loads `backend/config/application.properties` by itself **when you run the backend from `backend/`**, so
nothing needs exporting. (Do not leave the example's placeholder secret in place: it is long enough to be accepted, and
it is public.) If port 8080 is taken, add `server.port=8090` to the same file.

### 3. Start the backend (port 8080)

```bash
cd backend
mvn spring-boot:run
```

The first start downloads dependencies, then Flyway builds the schema and loads the sample data: 18 branches, 152
customers with their notes, 102 loan applications with their history and credit checks, and the users. It is ready when
the log says `Started BankingApplication`. Check it:

```bash
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/v3/api-docs     # 200
mysql -u bank_app -pbank_app_pw calderbridge_bank -e "SELECT COUNT(*) FROM loan_application"   # 102
```

### 4. Check it

Open <http://localhost:8080/swagger-ui.html>, call `POST /api/auth/login` with one of the development users (next
section), press **Authorize** and paste the token. Then build the frontend in `frontend/`. Its development server must
proxy `/api` to `http://localhost:8080`: the backend does not allow cross-origin browser calls.

## Signing in

**People log in with their email address and password**, not a username.

| Who | Email | Password | What they are |
|---|---|---|---|
| **Lending officer** | `lending@gmail.com` | `pass@123` | `LENDING`: every customer and application; may approve up to £50,000 |
| **Credit manager** | `manager@gmail.com` | `pass@123` | `LENDING`, credit manager: may approve any amount |
| **Branch** | `branch@gmail.com` | `pass@123` | `BRANCH` at Kingsbridge (`BR-0001`) |
| **Customer** | `customer@gmail.com` | `pass@123` | `CUSTOMER` Carys Pemberton (`CUST-00151`, Calder Vale) |
| Any other customer | whatever they register with | what they choose | `CUSTOMER` |

- **Customers register themselves** (name, email, username, password). That always creates a `CUSTOMER`; staff
  accounts are never self-service. A customer sees the applications of the customer record registered at a branch under
  their account's email. Someone who registers with an email no branch has on file can log in, but has no applications
  and cannot apply (`NO_CUSTOMER_RECORD`).
- `GET /api/auth/me` says who is signed in: a branch user's branch, and a lending user's `creditManager` flag and
  `approvalLimit` (absent for a credit manager, who has no limit).
- **The password `pass@123` is in the repository**, so these accounts are for development only. Before any real use:
  `UPDATE app_user SET enabled = FALSE WHERE email IN ('lending@gmail.com', 'manager@gmail.com', 'branch@gmail.com', 'customer@gmail.com');`

## Try the whole flow

Use separate browser profiles (or private windows) for the people, so there is no need to log in and out.

1. **Apply online.** As the customer, list your applications (`GET /api/my/applications`): an open personal loan and
   two closed ones. Apply for a car loan (`POST /api/my/applications`). Try a second personal loan: refused,
   `DUPLICATE_APPLICATION`.
2. **Screen it.** As the lending officer, move the new application to `SCREENING`
   (`POST /api/applications/{ref}/stage` with the `fromStage` you saw), run a credit check
   (`POST /api/applications/{ref}/credit-check`), then send it to `UNDERWRITING`. Try `LA-00081` first: refused,
   `CREDIT_CHECK_REQUIRED`.
3. **The bureau.** Run a check on `LA-00077`: it takes about four seconds. On `LA-00078`: the bureau never answers,
   `503 BUREAU_UNAVAILABLE`, and nothing changes. On `LA-00079`: `NO_NI_NUMBER`.
4. **Who may approve.** As the lending officer, approve `LA-00082` (refused, `SELF_APPROVAL`: you sent it to
   underwriting) and `LA-00083` (refused, `APPROVAL_LIMIT_EXCEEDED`: £95,000 agreed). As the credit manager, approve
   both.
5. **Two at once.** Try the same move from two windows. The second is refused with `STALE_STAGE`.
6. **Pay out.** As the credit manager, move `LA-00086` to `DISBURSED`. Its customer, who was dormant, is now `ACTIVE`.
7. **The branch.** As the branch, list applications (`GET /api/applications`): only Kingsbridge's. Open `LA-00085`
   and compare it with what the lending officer sees: a credit band, no score, no names. Try `LA-00080`: refused,
   `NOT_YOUR_BRANCH`.
8. **In flight.** As the lending officer, `GET /api/lending/in-flight`. On a fresh database it is 27 applications,
   £519,500.00 (£552,000.00 requested).
9. **Anyone.** Without logging in, `GET /api/status?reference=LA-00076&dateOfBirth=1990-04-12`.

## Screens and rules

**Who may do what.** These rules are enforced by the server, so calling the API directly cannot get round them; the
screens only follow them.

| Who | Can |
|---|---|
| Not logged in | Check an application's status with its reference and the applicant's date of birth; register; log in |
| `CUSTOMER` | Their own customer record and applications (matched by email), in the customer view; apply online; withdraw one of their own applications until it is approved |
| `BRANCH` | The customers registered at their own branch, their notes and their applications, in the branch view; correct a customer's name and contact details; log a note; take an application for one of their customers; withdraw one of their applications |
| `LENDING` | Everything above for every branch, plus: move an application through the workflow, run a credit check, correct an application, approve (within their authority), the in-flight figures, the branches and their deposits |

**The application workflow** (`stage`):

- `SUBMITTED → SCREENING → UNDERWRITING → APPROVED → DISBURSED`, one step at a time, never skipping.
- Back one step (`SCREENING → SUBMITTED`, `UNDERWRITING → SCREENING`, `APPROVED → UNDERWRITING`), with a reason.
- `DECLINED` from `SCREENING` or `UNDERWRITING`, with a reason.
- `WITHDRAWN` from any open stage (`SUBMITTED`, `SCREENING`, `UNDERWRITING`, `APPROVED`), with a reason. A customer may
  withdraw only until approval, and need not give a reason.
- `DISBURSED`, `DECLINED` and `WITHDRAWN` are final. Nothing moves out of them, and a final application cannot be
  edited.
- Only Lending move an application to anything but `WITHDRAWN`. Branches and customers may only withdraw.
- Every staff move sends the stage the user saw (`fromStage`). If the application has moved since, the move is refused
  with `STALE_STAGE`.

**What each move needs:**

- `UNDERWRITING` needs at least one completed credit check on the application (`CREDIT_CHECK_REQUIRED`).
- `APPROVED` needs an `agreedAmount`, sent with the move or set earlier during underwriting, and never more than the
  amount requested. Then two rules of authority:
  - **Four eyes.** Nobody approves an application they submitted, or one they moved into underwriting (the most recent
    move counts). `SELF_APPROVAL`.
  - **Limits.** A lending officer may approve up to **£50,000.00** agreed, inclusive. Above that it takes a credit
    manager. `APPROVAL_LIMIT_EXCEEDED`.
- `DISBURSED` records the UK calendar day it was paid out (`disbursedOn`) and makes an `ONBOARDING` or `DORMANT`
  customer `ACTIVE`. A `CLOSED` customer stays closed.

**Taking an application:**

- The customer's account must not be `CLOSED` (`CUSTOMER_CLOSED`).
- One open application per customer per product (`DUPLICATE_APPLICATION`).
- The amount and the term must be within the product's limits:

  | Product | Amount | Term |
  |---|---|---|
  | `PERSONAL_LOAN` | £1,000 to £25,000 | 12 to 84 months |
  | `CAR_LOAN` | £3,000 to £50,000 | 12 to 60 months |
  | `HOME_IMPROVEMENT` | £5,000 to £100,000 | 12 to 120 months |
  | `SMALL_BUSINESS` | £10,000 to £250,000 | 12 to 120 months |

**Editing** (both need the `version` the record had when it was opened; if it has changed since, in any way, the edit is
refused):

- **An application** (Lending): `PUT /api/applications/{ref}` sends the amount requested, the term, the purpose and,
  during underwriting only, the agreed amount (leave it out to clear it). Not once it is approved (`APPLICATION_LOCKED`:
  send it back to underwriting first) or closed (`APPLICATION_CLOSED`). The product cannot be changed. Refused with
  `APPLICATION_CHANGED` if stale.
- **A customer** (staff): `PUT /api/customers/{ref}` sends the first and last name, email and phone. The status is not
  edited: it follows what the customer does. Refused with `CUSTOMER_CHANGED` if stale.

**The credit check.** `POST /api/applications/{ref}/credit-check`, Lending only, and only at `SCREENING`
(`CREDIT_CHECK_NOT_ALLOWED`). The bureau scores the customer's National Insurance number from 300 to 900, in bands:
`POOR` (300 to 579), `FAIR` (580 to 669), `GOOD` (670 to 739), `VERY_GOOD` (740 to 799), `EXCELLENT` (800 to 900). The
real bureau's credentials have never been issued, so the server uses a stub that gives the same person the same score
every time. It can be slow (several seconds), and for some customers it does not answer at all: `503
BUREAU_UNAVAILABLE`, with a `Retry-After` header; nothing is recorded and the application waits at screening. A
customer with no National Insurance number on file cannot be checked (`NO_NI_NUMBER`). **Every completed check is kept,
and each one is a search on the customer's credit file**, so it is not something to run twice by accident.

**In flight.** `GET /api/lending/in-flight` adds up the open applications (`SUBMITTED`, `SCREENING`, `UNDERWRITING`,
`APPROVED`) by stage and by product. Each counts at its **agreed amount where underwriting has set one, and its
requested amount otherwise** (`value`); `requested` is what was asked for. Every stage and product is listed, zero
included. The figure is always "now": there is no figure for a past date.

**What a branch is shown** (the branch view). The application, its full stage history with the reasons, and the band
of the latest credit check. Never the score, never who on the Lending side did what, never the version: those fields
are **absent** from the response, not empty.

**What a customer is shown** (the customer view). A coarser status than staff see, chosen by the server:

| Stage | Customer status |
|---|---|
| `SUBMITTED` | `RECEIVED` |
| `SCREENING`, `UNDERWRITING` | `IN_REVIEW` |
| `APPROVED` | `APPROVED` |
| `DISBURSED` | `PAID_OUT` |
| `DECLINED` | `DECLINED` |
| `WITHDRAWN` | `WITHDRAWN` |

with the bank's own words for it (`message`), the journey (each customer status in turn, and when), whether they may
still withdraw (`canWithdraw`), and the agreed amount once the loan is approved. Never a credit score or band, never a
name from the bank's side, never a reason. A public lookup is narrower again: the customer status, the product and when
it last changed.

**The customer record.** The sanctions screening note is stored but never returned by the API, to anyone. The National
Insurance number is never returned either; staff are told only whether there is one (`hasNationalInsuranceNumber`).

### Money

Every amount (deposits, amounts requested and agreed, every total) is a JSON **string** with exactly two decimal places:
`"12500.00"`, never `12500` or `12500.0`. A JSON number becomes a binary floating-point value in most clients, and money
is counted, not measured. Send amounts as strings too (`"requestedAmount": "12500.00"`); at most two decimal places. The
server does all the adding up.

## The API at a glance

Swagger (`/swagger-ui.html`) is the reference. In short:

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/login`, `POST /api/auth/register`, `GET /api/auth/me` |
| Public | `GET /api/status?reference=&dateOfBirth=` |
| Customer | `GET /api/my/profile`, `GET /api/my/applications`, `GET /api/my/applications/{ref}`, `POST /api/my/applications`, `POST /api/my/applications/{ref}/withdraw` |
| Customers | `GET /api/customers` (`page`, `size`, `q`, `status`, `branchRef`), `GET /api/customers/{ref}`, `PUT /api/customers/{ref}`, `GET`, `POST /api/customers/{ref}/notes`, `GET /api/customers/{ref}/applications` |
| Applications | `GET /api/applications` (`page`, `size`, `q`, `stage`, `product`, `branchRef`), `GET /api/applications/{ref}`, `POST /api/applications`, `PUT /api/applications/{ref}`, `POST /api/applications/{ref}/stage`, `POST /api/applications/{ref}/credit-check` |
| Lending | `GET /api/lending/in-flight`, `GET /api/branches`, `GET /api/branches/{ref}` |

**Errors** come in two shapes: `{"error": "CODE", "message": "..."}`, or for a form
`{"error": "VALIDATION_FAILED", "fields": {"field": "message"}}`. A missing or bad token is `401 UNAUTHENTICATED`; a
role that may not call the endpoint is `403 FORBIDDEN`. Swagger lists each endpoint's codes.

## Configuration reference

Settings come from the environment, from `backend/config/application.properties`, or from `application.yml` defaults,
with the environment winning.

| Setting | Default | Notes |
|---|---|---|
| `CALDERBRIDGE_JWT_SECRET` (`calderbridge.jwt.secret`) | none | **Required**, 32 bytes or more. Changing it logs everyone out. |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/calderbridge_bank?...` | Keep the `connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true` part. |
| `DB_USERNAME`, `DB_PASSWORD` | `bank_app`, `bank_app_pw` | Development defaults. **Set both anywhere else.** |
| `SERVER_PORT` (`server.port`) | `8080` | |
| `calderbridge.bureau.slow-delay`, `.unavailable-delay` | `4s`, `1s` | How long the stub bureau takes for the slow and unavailable customers listed in `application.yml`. |

Tokens last eight hours.

## The database

**Flyway owns the schema** and runs on every backend start. Hibernate only checks it (`ddl-auto: validate`).

| Migration | What it does |
|---|---|
| `V1__schema.sql` | Every table, index, key and check; and triggers that make `application_stage_change` append-only |
| `V2__seed_data.sql` | The branches, the customers and their notes, the users, the loan applications with their stage history and credit checks, and a "live" block |

**The live block moves with the calendar.** `LA-00001` to `LA-00075` are a fixed 2025 history, every one closed. The
open applications, `LA-00076` to `LA-00102`, are dated relative to the moment the database was created, so a new
database always has work in flight. Whatever you do to them stays done: to get the fresh picture back, start again from
nothing (below).

**Triggers.** `V1` creates triggers. If MySQL has binary logging on (the default), creating them needs
`log_bin_trust_function_creators = 1`, which the setup script sets. It does not survive a restart of MySQL: if a
fresh database fails with error 1419, run the setup script again, or put the setting in `my.cnf` (`my.ini` on
Windows).

**Starting again from nothing.** Drop the database and start the backend:

```sql
DROP DATABASE calderbridge_bank;
CREATE DATABASE calderbridge_bank CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

Everything entered through the app (applications, notes, registered customers) is lost with it. Never edit a migration
that has run; add the next one (`V3__...`).

## Tests and checks

```bash
cd backend && mvn test
```

The `*IT` classes run the real migrations against your local MySQL in a database of their own
(`calderbridge_bank_test`, created by the setup script, dropped and rebuilt on every run; they never touch
`calderbridge_bank`). They **skip themselves if that database cannot be created**, so a green run that skipped them is
not the whole suite.

## Troubleshooting

| You see | Why, and what to do |
|---|---|
| The backend stops at start with "CALDERBRIDGE_JWT_SECRET must be set" | No secret. Fill `backend/config/application.properties` **and run `mvn` from `backend/`**, or set the environment variable. |
| Flyway fails with error 1419 ("You do not have the SUPER privilege and binary logging is enabled") | `log_bin_trust_function_creators` is off again. Run the setup script again (see [Triggers](#the-database)), then start again from nothing. |
| "Detected failed migration to version N" | A migration stopped half way. Start again from nothing (above). |
| "Communications link failure", "Access denied" | MySQL is not running, is not on 3306, or the setup script has not been run. |
| "Port 8080 was already in use" | Another capstone's backend, probably. Stop it, or set `server.port` and point your frontend's proxy at the new port. |
| Cannot log in | Use the **email**, not a username. |
| Everyone is logged out after a restart | The signing secret changed. Keep one in `application.properties`. |
| A credit check takes several seconds, or answers 503 | That is the bureau, on purpose, for the customers listed in `application.yml`. |
| The in-flight figures are not the ones above | Something has been moved, or the database is not fresh. Start again from nothing. |
| Integration tests are skipped | MySQL is not running, or the setup script has not been run. The skip message says which. |

## Security notes

- Every `/api` endpoint needs a bearer token except login, registration, the public status lookup and the Swagger pages.
  The role (and a branch user's branch, and a lending user's approval authority) is read from the database on every
  request, so disabling a user or changing their role takes effect at once.
- Who may do what is decided on the server (`auth/config/SecurityConfig` and the services), not by what a UI hides.
- Logging out discards the token in the browser only. A copied token works until it expires (8 hours) or the user is
  disabled.
- **Anyone can create a customer account**, and the public lookup needs only a reference and a date of birth. There is
  no email verification, password reset, lockout or rate limiting yet.
- The four development accounts share a published password. Never commit a secret: `backend/config/application.properties`
  is git-ignored for that reason. (The contractor once committed a live credit-bureau key; it has been revoked and
  removed.)

## Project layout

```
backend/          Spring Boot API (com.calderbridge.banking)
  auth/             login, registration, JWT, the security rules (SecurityConfig), users
  onboarding/       branches, customers, customer notes, the audit logger, the shared error handler
  lending/          loan applications, the stage rules, approval authority, the credit bureau, in flight,
                    the customer and public views
  config/           the injected Clock, UK dates, money as text
  (each slice: domain, repository, service, web with dto/ and mapper/)
  src/main/resources/db/migration   the two Flyway migrations
  config/           your local, git-ignored application.properties (copy the .example)
frontend/         you build this
db-setup/         SQL for your own MySQL server
docs/             the stakeholder brief, the spec template (docs/specs), the review checklist
```
