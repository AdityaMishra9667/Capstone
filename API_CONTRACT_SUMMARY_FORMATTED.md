# Calderbridge Bank API contract summary

This reference summarizes the implemented backend API for frontend onboarding. It is based on the backend source, with `README.md` and `docs/stakeholder-brief.md` used as context. The stakeholder brief is a set of requests, not an API specification. No capability or field is assumed where the source does not establish it.

## Contents

- [Conventions and authentication](#conventions-and-authentication)
- [Authentication endpoints](#authentication-endpoints)
- [Customers, notes, and customer self-service](#customers-notes-and-customer-self-service)
- [Branches](#branches)
- [Applications](#applications)
- [Credit checks](#credit-checks)
- [In-flight reporting](#in-flight-reporting)
- [Public application status](#public-application-status)
- [Response differences by audience](#response-differences-by-audience)
- [Stakeholder support and gaps](#stakeholder-support-and-gaps)
- [Context documents](#context-documents)

## Conventions and authentication

- Protected operations require a bearer token. The configured roles are `LENDING`, `BRANCH`, and `CUSTOMER`.
- The server reloads the token subject's user from the database for each request and derives permissions from that account, not from an informational role claim in the token. Login tokens are HS256 JWTs with an eight-hour lifetime.
- Missing, invalid, expired, disabled, or unknown accounts result in `401 UNAUTHENTICATED`. Role restrictions result in `403 FORBIDDEN`; service-level checks may return specific errors such as `NOT_YOUR_BRANCH`.
- Error responses generally have `error` and `message` fields. Validation errors have `error: "VALIDATION_FAILED"` and a `fields` object.
- DTO money fields declared as `BigDecimal` serialize as JSON strings with two decimal places. `Instant` values represent UTC instants; `LocalDate` values are date-only.

Evidence: [SecurityConfig](backend/src/main/java/com/calderbridge/banking/auth/config/SecurityConfig.java), [JwtService](backend/src/main/java/com/calderbridge/banking/auth/service/JwtService.java), [AuthService](backend/src/main/java/com/calderbridge/banking/auth/service/AuthService.java), [UserRole](backend/src/main/java/com/calderbridge/banking/auth/domain/UserRole.java), [MoneyJson](backend/src/main/java/com/calderbridge/banking/config/MoneyJson.java), [UkTime](backend/src/main/java/com/calderbridge/banking/config/UkTime.java), [AuthExceptionHandler](backend/src/main/java/com/calderbridge/banking/auth/web/AuthExceptionHandler.java), [BankExceptionHandler](backend/src/main/java/com/calderbridge/banking/onboarding/web/BankExceptionHandler.java), [LendingExceptionHandler](backend/src/main/java/com/calderbridge/banking/lending/web/LendingExceptionHandler.java).

---

## Authentication endpoints

### `POST /api/auth/login`

- **Access:** Public.
- **Request:** `LoginRequest` with `email: String` and `password: String` (both required, non-blank).
- **Response:** `LoginResponse` with `token`, `tokenType` (`"Bearer"`), `expiresAt: Instant`, and `user: UserResponse`.
  - `UserResponse` fields: `username`, `email`, `displayName`, `role`; `branchRef` and `branchName` for branch users; `creditManager` and `approvalLimit` for lending users (`approvalLimit` is absent for credit managers).
- **Statuses:** `200`; `400 VALIDATION_FAILED`; `401 INVALID_CREDENTIALS`.

### `POST /api/auth/register`

- **Access:** Public. Creates a `CUSTOMER`.
- **Request:** `RegisterRequest`
  - `username`: 3–40 lowercase letters, digits, `.`, `-`, `_`
  - `email`: valid, max 160
  - `displayName`: max 120
  - `password`: 8–72 characters
- **Response:** `LoginResponse` with the new customer's `UserResponse`.
- **Statuses:** `201`; `400 VALIDATION_FAILED`; `409 USERNAME_TAKEN` or `EMAIL_TAKEN`.

### `GET /api/auth/me`

- **Access:** Bearer; any authenticated role.
- **Request:** None.
- **Response:** `UserResponse` with the role-specific fields described above.
- **Statuses:** `200`; `401 UNAUTHENTICATED`.

Evidence: [AuthController](backend/src/main/java/com/calderbridge/banking/auth/web/AuthController.java), [LoginRequest](backend/src/main/java/com/calderbridge/banking/auth/web/dto/LoginRequest.java), [RegisterRequest](backend/src/main/java/com/calderbridge/banking/auth/web/dto/RegisterRequest.java), [LoginResponse](backend/src/main/java/com/calderbridge/banking/auth/web/dto/LoginResponse.java), [UserResponse](backend/src/main/java/com/calderbridge/banking/auth/web/dto/UserResponse.java).

---

## Customers, notes, and customer self-service

### Staff endpoints

#### `GET /api/customers`

- **Access:** Bearer; `LENDING`, `BRANCH` (branch scope applies).
- **Query:** `page` (default 0), `size` (default 20), optional `q`, `status`, `branchRef`.
- **Response:** `PageResponse<CustomerSummaryResponse>` with `items`, `page`, `size`, `totalElements`, `totalPages`.
  - Summary fields: `customerRef`, `firstName`, `lastName`, `email`, `phone`, `status`, `branchRef`, `branchName`, `openingDeposit`.
- **Statuses:** `200`; `400 INVALID_PARAMETER`; `401`; `403 FORBIDDEN` or `NOT_YOUR_BRANCH`.

#### `GET /api/customers/{customerRef}`

- **Access:** Bearer; `LENDING`, `BRANCH` (branch access checked).
- **Response:** `CustomerDetailResponse`: `customerRef`, `firstName`, `lastName`, `email`, `phone`, `status`, `branchRef`, `branchName`, `dateOfBirth: LocalDate`, `openingDeposit`, `hasNationalInsuranceNumber`, `onboardedAt`, `lastContactedAt: Instant`, `version`.
- **Statuses:** `200`; `401`; `403 NOT_YOUR_BRANCH`; `404 CUSTOMER_NOT_FOUND`.

#### `PUT /api/customers/{customerRef}`

- **Access:** Bearer; `LENDING`, `BRANCH` (branch access checked).
- **Request:** `CustomerUpdateRequest`
  - Required: `version`, `firstName`, `lastName`, `email`
  - Optional: `phone`
  - Constraints: names max 80; email valid, max 160; phone max 40, limited to digits, spaces, `+`, `(`, `)`, `-`
- **Response:** `CustomerDetailResponse`.
- **Statuses:** `200`; `400 VALIDATION_FAILED`; `401`; `403 NOT_YOUR_BRANCH`; `404 CUSTOMER_NOT_FOUND`; `409 CUSTOMER_CHANGED` for a stale version or concurrent save.

#### `GET /api/customers/{customerRef}/notes`

- **Access:** Bearer; `LENDING`, `BRANCH` (branch access checked).
- **Response:** `List<NoteResponse>`: `id`, `type`, `subject`, `detail`, `recordedBy`, `occurredAt`. `recordedBy` may be null for historical notes.
- **Statuses:** `200`; `401`; `403 NOT_YOUR_BRANCH`; `404 CUSTOMER_NOT_FOUND`.

#### `POST /api/customers/{customerRef}/notes`

- **Access:** Bearer; `LENDING`, `BRANCH` (branch access checked).
- **Request:** `NoteCreateRequest`
  - Required: `type` (`BRANCH_VISIT`, `PHONE_CALL`, `EMAIL`, `KYC_CHECK`), `subject` (max 200)
  - Optional: `detail` (max 2000), `occurredAt: Instant` (defaults to now; at most five minutes in the future)
- **Response:** `NoteResponse` as above.
- **Statuses:** `201`; `400 VALIDATION_FAILED`; `401`; `403 NOT_YOUR_BRANCH`; `404 CUSTOMER_NOT_FOUND`.

#### `GET /api/customers/{customerRef}/applications`

- **Access:** Bearer; `LENDING`, `BRANCH` (branch access checked).
- **Response:** `List<ApplicationSummaryResponse>` (see [Applications](#applications)).
- **Statuses:** `200`; `401`; `403 NOT_YOUR_BRANCH`; `404 CUSTOMER_NOT_FOUND`.

### Customer self-service endpoints

#### `GET /api/my/profile`

- **Access:** Bearer; `CUSTOMER`.
- **Response:** `MyProfileResponse`: `customerRef`, `firstName`, `lastName`, `email`, `branchName`. The customer record is matched by account email.
- **Statuses:** `200`; `401`; `404 NO_CUSTOMER_RECORD`.

#### `GET /api/my/applications`

- **Access:** Bearer; `CUSTOMER`.
- **Response:** `List<MyApplicationSummaryResponse>`: `applicationRef`, `product`, `status`, `requestedAmount`, `agreedAmount`, `termMonths`, `submittedAt`, `lastUpdated`, `disbursedOn`, `canWithdraw`. `agreedAmount` is omitted until approved.
- **Statuses:** `200` (empty list if there is no customer record); `401`.

#### `GET /api/my/applications/{applicationRef}`

- **Access:** Bearer; `CUSTOMER`, own customer record only.
- **Response:** `MyApplicationDetailResponse`: `applicationRef`, `product`, `purpose`, `branchName`, `status`, `message`, `requestedAmount`, `agreedAmount`, `termMonths`, `submittedAt`, `lastUpdated`, `disbursedOn`, `canWithdraw`, and `journey[]` (`status`, `at`).
- **Statuses:** `200`; `401`; `404 APPLICATION_NOT_FOUND` for a missing application or another customer's.

#### `POST /api/my/applications`

- **Access:** Bearer; `CUSTOMER`.
- **Request:** `MyApplicationCreateRequest`: required `product`, `requestedAmount`, `termMonths`, `purpose` (max 500). Product amount and term limits apply.
- **Response:** `MyApplicationDetailResponse`.
- **Statuses:** `201`; `400 VALIDATION_FAILED`; `401`; `404 NO_CUSTOMER_RECORD`; `409 CUSTOMER_CLOSED` or `DUPLICATE_APPLICATION`.

#### `POST /api/my/applications/{applicationRef}/withdraw`

- **Access:** Bearer; `CUSTOMER`, own application only.
- **Request:** Optional `WithdrawRequest` with optional `reason` (max 500). The body may be omitted.
- **Response:** `MyApplicationDetailResponse` with status `WITHDRAWN`.
- **Statuses:** `200`; `401`; `404 APPLICATION_NOT_FOUND`; `409 CANNOT_WITHDRAW` if approved or closed.

Evidence: [CustomerController](backend/src/main/java/com/calderbridge/banking/onboarding/web/CustomerController.java), 
[CustomerService](backend/src/main/java/com/calderbridge/banking/onboarding/service/CustomerService.java), [CustomerUpdateRequest](backend/src/main/java/com/calderbridge/banking/onboarding/web/dto/CustomerUpdateRequest.java), [CustomerNoteController](backend/src/main/java/com/calderbridge/banking/onboarding/web/CustomerNoteController.java), [NoteCreateRequest](backend/src/main/java/com/calderbridge/banking/onboarding/web/dto/NoteCreateRequest.java), [MyApplicationController](backend/src/main/java/com/calderbridge/banking/lending/web/MyApplicationController.java), [CustomerApplicationService](backend/src/main/java/com/calderbridge/banking/lending/service/CustomerApplicationService.java), [BranchAccess](backend/src/main/java/com/calderbridge/banking/onboarding/service/BranchAccess.java).

---

## Branches

### `GET /api/branches`

- **Access:** Bearer; `LENDING` only.
- **Response:** `List<BranchResponse>`: `branchRef`, `name`, `town`, `region`, `sortCode`, `openedOn: LocalDate`, `customerCount`, `totalOnDeposit`.
- **Statuses:** `200`; `401`; `403 FORBIDDEN`.

### `GET /api/branches/{branchRef}`

- **Access:** Bearer; `LENDING` only.
- **Response:** `BranchResponse` as above.
- **Statuses:** `200`; `401`; `403 FORBIDDEN`; `404 BRANCH_NOT_FOUND`.

Evidence: [BranchController](backend/src/main/java/com/calderbridge/banking/onboarding/web/BranchController.java), [BranchResponse](backend/src/main/java/com/calderbridge/banking/onboarding/web/dto/BranchResponse.java), [BranchService](backend/src/main/java/com/calderbridge/banking/onboarding/service/BranchService.java).

---

## Applications

`ApplicationSummaryResponse` fields: `applicationRef`, `customerRef`, `customerName`, `branchRef`, `branchName`, `product`, `stage`, `channel`, `requestedAmount`, `agreedAmount`, `termMonths`, `submittedAt`, `updatedAt`.

Common application detail fields: `applicationRef`, `customerRef`, `customerName`, `branchRef`, `branchName`, `product`, `stage`, `channel`, `purpose`, `requestedAmount`, `agreedAmount`, `termMonths`, `submittedAt`, `updatedAt`, `disbursedOn`.

### `GET /api/applications`

- **Access:** Bearer; `LENDING`, `BRANCH` (branch users are scoped to their branch).
- **Query:** `page` (default 0), `size` (default 20), optional `q`, `stage`, `product`, `branchRef`.
- **Response:** `PageResponse<ApplicationSummaryResponse>` with `items`, `page`, `size`, `totalElements`, `totalPages`.
- **Statuses:** `200`; `400 INVALID_PARAMETER`; `401`; `403 FORBIDDEN` or `NOT_YOUR_BRANCH`.

### `GET /api/applications/{applicationRef}`

- **Access:** Bearer; `LENDING`, `BRANCH` (branch access checked).
- **Response:** Role-dependent detail (see below).
- **Statuses:** `200`; `401`; `403 NOT_YOUR_BRANCH`; `404 APPLICATION_NOT_FOUND`.

### `POST /api/applications`

- **Access:** Bearer; `LENDING`, `BRANCH` (a branch user may apply only for an own-branch customer).
- **Request:** `ApplicationCreateRequest`: required `customerRef`, `product`, `requestedAmount`, `termMonths`, `purpose` (max 500).
- **Response:** Role-dependent detail. A new application starts at `SUBMITTED`.
- **Statuses:** `201`; `400 VALIDATION_FAILED` or `MALFORMED_REQUEST`; `401`; `403 NOT_YOUR_BRANCH`; `404 CUSTOMER_NOT_FOUND`; `409 CUSTOMER_CLOSED` or `DUPLICATE_APPLICATION`.

### `PUT /api/applications/{applicationRef}`

- **Access:** Bearer; `LENDING` only.
- **Request:** `ApplicationUpdateRequest`: `version`, `requestedAmount`, `termMonths`, `purpose` (max 500), optional `agreedAmount`.
  - `agreedAmount` can be set only during underwriting; omitting it during underwriting clears it.
  - Product cannot be changed.
- **Response:** `ApplicationDetailResponse`.
- **Statuses:** `200`; `400 VALIDATION_FAILED`; `401`; `403 FORBIDDEN`; `404 APPLICATION_NOT_FOUND`; `409 APPLICATION_CHANGED`, `APPLICATION_LOCKED` (approved), or `APPLICATION_CLOSED` (final).

### `POST /api/applications/{applicationRef}/stage`

- **Access:** Bearer; `LENDING`, `BRANCH`. Branch users may only withdraw, subject to ownership.
- **Request:** `StageChangeRequest`: required `fromStage`, `toStage`; optional `reason` (max 500), `agreedAmount`.
- **Response:** Role-dependent detail.
- **Statuses:**
  - `200`
  - `400 VALIDATION_FAILED` or `INVALID_PARAMETER`. An agreed amount greater than requested is a validation failure (`400`).
  - `401`
  - `403 NOT_YOUR_BRANCH`, `LENDING_ONLY`, `SELF_APPROVAL`, or `APPROVAL_LIMIT_EXCEEDED`
  - `404 APPLICATION_NOT_FOUND`
  - `409 STALE_STAGE`, `APPLICATION_CLOSED`, `INVALID_STAGE_MOVE`, or `CREDIT_CHECK_REQUIRED`

### Role-dependent detail

- **Lending** receives `ApplicationDetailResponse`: the common fields plus `customerHasNationalInsuranceNumber`, `submittedBy`, `version`, `creditChecks[]` (`score`, `band`, `bureauReference`, `checkedBy`, `checkedAt`), and `history[]` (`fromStage`, `toStage`, `reason`, `changedBy`, `changedAt`).
- **Branch** receives `BranchApplicationDetailResponse`: the common fields plus `customerHasNationalInsuranceNumber`, the latest `creditBand` and `creditCheckedAt`, and `history[]` with `fromStage`, `toStage`, `reason`, `changedAt` (no actor name or score).

### Stage workflow rules

- The workflow goes one stage at a time.
- Underwriting requires a completed credit check.
- Approval requires an agreed amount no greater than the request.
- An officer may approve through £50,000 inclusive.
- Nobody may approve an application they submitted or most recently moved into underwriting.
- `DISBURSED`, `DECLINED`, and `WITHDRAWN` are final.

See [StagePolicy](backend/src/main/java/com/calderbridge/banking/lending/service/StagePolicy.java) and [ApprovalAuthority](backend/src/main/java/com/calderbridge/banking/lending/service/ApprovalAuthority.java).

Evidence: [ApplicationController](backend/src/main/java/com/calderbridge/banking/lending/web/ApplicationController.java), [ApplicationService](backend/src/main/java/com/calderbridge/banking/lending/service/ApplicationService.java), [ApplicationCreateRequest](backend/src/main/java/com/calderbridge/banking/lending/web/dto/ApplicationCreateRequest.java), [ApplicationUpdateRequest](backend/src/main/java/com/calderbridge/banking/lending/web/dto/ApplicationUpdateRequest.java), [StageChangeRequest](backend/src/main/java/com/calderbridge/banking/lending/web/dto/StageChangeRequest.java), [ApplicationMapper](backend/src/main/java/com/calderbridge/banking/lending/web/mapper/ApplicationMapper.java).

---

## Credit checks

### `POST /api/applications/{applicationRef}/credit-check`

- **Access:** Bearer; `LENDING` only.
- **Request:** Path `applicationRef`; no body.
- **Response:** `ApplicationDetailResponse`. The newest `CreditCheckResponse` appears first in `creditChecks[]`: `score`, `band`, `bureauReference`, `checkedBy`, `checkedAt`.
- **Statuses:**
  - `200`
  - `401`
  - `403 FORBIDDEN`
  - `404 APPLICATION_NOT_FOUND`
  - `409 CREDIT_CHECK_NOT_ALLOWED` unless the application is in `SCREENING`, or `NO_NI_NUMBER`
  - `503 BUREAU_UNAVAILABLE` with `Retry-After: 60`. A bureau failure records no check and leaves the application unchanged.

A completed check is required to move to underwriting (`CREDIT_CHECK_REQUIRED`). The API does **not** prevent a second completed check while the application remains in screening.

Evidence: [ApplicationController](backend/src/main/java/com/calderbridge/banking/lending/web/ApplicationController.java), [ApplicationService](backend/src/main/java/com/calderbridge/banking/lending/service/ApplicationService.java), [CreditBureau](backend/src/main/java/com/calderbridge/banking/lending/service/CreditBureau.java), [LendingExceptionHandler](backend/src/main/java/com/calderbridge/banking/lending/web/LendingExceptionHandler.java).

---

## In-flight reporting

### `GET /api/lending/in-flight`

- **Access:** Bearer; `LENDING` only.
- **Request:** No parameters or body.
- **Response:** `InFlightResponse`: `asAt: Instant`, `byStage[]`, `byProduct[]`, `total`.
  - Each line has optional `stage`/`product`, plus `count`, `value`, `requested`.
  - `value` uses the agreed amount when present, otherwise the requested amount; `requested` always uses the requested amount.
  - Zero-count stage/product lines are included.
- **Statuses:** `200`; `401`; `403 FORBIDDEN`.

This is a current snapshot. Open stages are `SUBMITTED`, `SCREENING`, `UNDERWRITING`, and `APPROVED`. There is no historical/as-of query parameter.

Evidence: [ApplicationService](backend/src/main/java/com/calderbridge/banking/lending/service/ApplicationService.java), [InFlightSummary](backend/src/main/java/com/calderbridge/banking/lending/service/InFlightSummary.java), [InFlightResponse](backend/src/main/java/com/calderbridge/banking/lending/web/dto/InFlightResponse.java), [InFlightLineResponse](backend/src/main/java/com/calderbridge/banking/lending/web/dto/InFlightLineResponse.java).

---

## Public application status

### `GET /api/status`

- **Access:** Public; the reference and applicant date of birth must match.
- **Query:** Required `reference: String` and `dateOfBirth: LocalDate` (ISO date).
- **Response:** `StatusLookupResponse`: `applicationRef`, `product`, `status`, `lastUpdated: Instant`.
- **Statuses:** `200`; `400 INVALID_PARAMETER`; `404 APPLICATION_NOT_FOUND` for an unknown reference or non-matching date of birth.

Customer-facing status mapping (short enough for a table):

| Internal stage | Customer-facing status |
|---|---|
| `SUBMITTED` | `RECEIVED` |
| `SCREENING` | `IN_REVIEW` |
| `UNDERWRITING` | `IN_REVIEW` |
| `APPROVED` | `APPROVED` |
| `DISBURSED` | `PAID_OUT` |
| `DECLINED` | `DECLINED` |
| `WITHDRAWN` | `WITHDRAWN` |

Evidence: [StatusController](backend/src/main/java/com/calderbridge/banking/lending/web/StatusController.java), [StatusLookupService](backend/src/main/java/com/calderbridge/banking/lending/service/StatusLookupService.java), [CustomerStatusView](backend/src/main/java/com/calderbridge/banking/lending/domain/CustomerStatusView.java).

---

## Response differences by audience

- **Staff application detail** uses different DTOs by role. Lending receives score, bureau reference, check operator, submitter, version, and named stage-history actors. Branch receives only the latest credit band/check time and history without actor names. This is separate from branch-scoped access.
- **Staff application lists** share a summary DTO; branch users are restricted to their own branch.
- **Customer endpoints** return a reduced, customer-facing view with status/message/journey and withdrawal capability. They omit score/band, internal reasons, and staff names.
- **Public status lookup** returns only application reference, product, customer-facing status, and last-updated time.
- **Customer detail** exposes only `hasNationalInsuranceNumber`, not the National Insurance number itself.

Evidence: [ApplicationMapper](backend/src/main/java/com/calderbridge/banking/lending/web/mapper/ApplicationMapper.java), [BranchAccess](backend/src/main/java/com/calderbridge/banking/onboarding/service/BranchAccess.java), [CustomerMapper](backend/src/main/java/com/calderbridge/banking/onboarding/web/mapper/CustomerMapper.java).

---

## Stakeholder support and gaps

### Supported

- **Lending views/manages applications and pipeline; branches view their own customers/applications and take applications.** Relevant operations exist with role and branch restrictions. The API provides data and operations, not screens or menus.
- **Branches cannot see other branches' customers or credit scores, but need a rough credit view.** Branch detail is scoped and exposes credit band, not score.
- **Manager approval over £50,000; no self-approval.** Approval authority enforces an inclusive £50,000 officer limit and prevents approval by the submitter or the latest actor to move the application into underwriting. A separate sign-off workflow is not established.
- **Pipeline totals by stage/product using agreed amount when available.** The server computes current in-flight totals. No historical snapshot query exists.

### Partially supported

- **Customers apply online and view their own applications without internal comments, score, or staff activity.** Customer endpoints and reduced DTOs exist. "Everything" is broader than the returned fields, and the meaning of "comments" is ambiguous.
- **Keep pipeline current while going easy on the server.** The snapshot includes `asAt`; refresh frequency, push/polling, caching, and load contract are not established.
- **Avoid duplicate credit searches and wait rather than decline when the bureau is unavailable.** Bureau failure returns 503 without recording a check; repeat checks while in screening are not prevented.
- **Explain concurrent application edits.** Stage changes can fail with `STALE_STAGE`; versioned edits can fail with `APPLICATION_CHANGED` or `CUSTOMER_CHANGED`. A broader collaboration/locking protocol is not established.

### Not supported

- **Monthly repayment calculations/product comparisons.** No calculator/quote API found. Rates, fees, formula, and comparison behavior are not established.
- **Upload payslips/bank statements.** No application document operations or DTOs found.
- **SMS approval notification and online agreement signature.** No notification, agreement, or signature operations found.
- **Export figures to spreadsheet or slide.** The in-flight endpoint returns JSON; no export operation found.
- **Financial Crime warning on customer page.** No flag field in the customer DTO/mapping. Flag meaning, source, and lifecycle are not established.
- **Add missing National Insurance numbers.** The customer update request has no NI field; detail only exposes a presence boolean.
- **Managers manage approval limits or add staff.** No user/authority administration operations found; self-registration creates customer accounts.
- **Welsh UI and tablet support.** Not supported by this backend repository: no frontend/localization implementation is present, and translations and browser compatibility are not established.

### Ambiguous

- **Prevent accidental payout.** `DISBURSED` records a date and may activate a customer. Whether it executes a real payment or has safeguards outside this repository is not established.

---

## Context documents

- [README.md](README.md) documents setup, intended workflow, business rules, and an API overview.
- [docs/stakeholder-brief.md](docs/stakeholder-brief.md) records stakeholder requests; it is explicitly not a specification.
