# Calderbridge Bank API contract summary

This reference summarizes the implemented backend API for frontend onboarding. It is based on the backend source, with
`README.md` and `docs/stakeholder-brief.md` used as context. The stakeholder brief is a set of requests, not an API
specification. No capability or field is assumed where the source does not establish it.

## Conventions and authentication

- Protected operations require a bearer token. The configured roles are `LENDING`, `BRANCH`, and `CUSTOMER`.
- The server reloads the token subject's user from the database for each request and derives permissions from that
  account, not from an informational role claim in the token. Login tokens are HS256 JWTs with an eight-hour lifetime.
- Missing, invalid, expired, disabled, or unknown accounts result in `401 UNAUTHENTICATED`. Role restrictions result in
  `403 FORBIDDEN`; service-level checks may return specific errors such as `NOT_YOUR_BRANCH`.
- Error responses generally have `error` and `message` fields. Validation errors have `error: "VALIDATION_FAILED"`
  and a `fields` object.
- DTO money fields declared as `BigDecimal` serialize as JSON strings with two decimal places. `Instant` values
  represent UTC instants; `LocalDate` values are date-only.

Evidence: [SecurityConfig](backend/src/main/java/com/calderbridge/banking/auth/config/SecurityConfig.java),
[JwtService](backend/src/main/java/com/calderbridge/banking/auth/service/JwtService.java),
[AuthService](backend/src/main/java/com/calderbridge/banking/auth/service/AuthService.java),
[UserRole](backend/src/main/java/com/calderbridge/banking/auth/domain/UserRole.java),
[MoneyJson](backend/src/main/java/com/calderbridge/banking/config/MoneyJson.java),
[UkTime](backend/src/main/java/com/calderbridge/banking/config/UkTime.java),
[AuthExceptionHandler](backend/src/main/java/com/calderbridge/banking/auth/web/AuthExceptionHandler.java),
[BankExceptionHandler](backend/src/main/java/com/calderbridge/banking/onboarding/web/BankExceptionHandler.java),
[LendingExceptionHandler](backend/src/main/java/com/calderbridge/banking/lending/web/LendingExceptionHandler.java).

## Authentication

| Method and endpoint | Authentication / permitted roles | Request | Response | Statuses and errors |
|---|---|---|---|---|
| `POST /api/auth/login` | Public | `LoginRequest`: `email: String`, `password: String` (required, non-blank). | `LoginResponse`: `token`, `tokenType` (`"Bearer"`), `expiresAt: Instant`, `user: UserResponse`. User fields: `username`, `email`, `displayName`, `role`; `branchRef`, `branchName` for branch users; `creditManager`, `approvalLimit` for lending users (`approvalLimit` absent for credit managers). | `200`; `400 VALIDATION_FAILED`; `401 INVALID_CREDENTIALS`. |
| `POST /api/auth/register` | Public; creates a `CUSTOMER`. | `RegisterRequest`: `username` (3–40 lowercase letters, digits, `.`, `-`, `_`); `email` (valid, max 160); `displayName` (max 120); `password` (8–72 characters). | `LoginResponse` with the new customer's `UserResponse`. | `201`; `400 VALIDATION_FAILED`; `409 USERNAME_TAKEN` or `EMAIL_TAKEN`. |
| `GET /api/auth/me` | Bearer; any authenticated role. | None. | `UserResponse` with the role-specific fields described above. | `200`; `401 UNAUTHENTICATED`. |

Evidence: [AuthController](backend/src/main/java/com/calderbridge/banking/auth/web/AuthController.java),
[LoginRequest](backend/src/main/java/com/calderbridge/banking/auth/web/dto/LoginRequest.java),
[RegisterRequest](backend/src/main/java/com/calderbridge/banking/auth/web/dto/RegisterRequest.java),
[LoginResponse](backend/src/main/java/com/calderbridge/banking/auth/web/dto/LoginResponse.java),
[UserResponse](backend/src/main/java/com/calderbridge/banking/auth/web/dto/UserResponse.java).

## Customers, notes, and customer self-service

| Method and endpoint | Authentication / permitted roles | Parameters and request | Response | Statuses and errors |
|---|---|---|---|---|
| `GET /api/customers` | Bearer; `LENDING`, `BRANCH` (branch scope applies). | Query: `page` (default 0), `size` (default 20), optional `q`, `status`, `branchRef`. | `PageResponse<CustomerSummaryResponse>`: `items`, `page`, `size`, `totalElements`, `totalPages`. Summary fields: `customerRef`, `firstName`, `lastName`, `email`, `phone`, `status`, `branchRef`, `branchName`, `openingDeposit`. | `200`; `400 INVALID_PARAMETER`; `401`; `403 FORBIDDEN` or `NOT_YOUR_BRANCH`. |
| `GET /api/customers/{customerRef}` | Bearer; `LENDING`, `BRANCH` (branch access checked). | Path: `customerRef`. | `CustomerDetailResponse`: `customerRef`, `firstName`, `lastName`, `email`, `phone`, `status`, `branchRef`, `branchName`, `dateOfBirth: LocalDate`, `openingDeposit`, `hasNationalInsuranceNumber`, `onboardedAt`, `lastContactedAt: Instant`, `version`. | `200`; `401`; `403 NOT_YOUR_BRANCH`; `404 CUSTOMER_NOT_FOUND`. |
| `PUT /api/customers/{customerRef}` | Bearer; `LENDING`, `BRANCH` (branch access checked). | Path: `customerRef`. `CustomerUpdateRequest`: required `version`, `firstName`, `lastName`, `email`; optional `phone`. Name max 80; email valid, max 160; phone max 40 and limited to digits, spaces, `+`, `(`, `)`, `-`. | `CustomerDetailResponse`. | `200`; `400 VALIDATION_FAILED`; `401`; `403 NOT_YOUR_BRANCH`; `404 CUSTOMER_NOT_FOUND`; `409 CUSTOMER_CHANGED` for stale version/concurrent save. |
| `GET /api/customers/{customerRef}/notes` | Bearer; `LENDING`, `BRANCH` (branch access checked). | Path: `customerRef`. | `List<NoteResponse>`: `id`, `type`, `subject`, `detail`, `recordedBy`, `occurredAt`. `recordedBy` may be null for historical notes. | `200`; `401`; `403 NOT_YOUR_BRANCH`; `404 CUSTOMER_NOT_FOUND`. |
| `POST /api/customers/{customerRef}/notes` | Bearer; `LENDING`, `BRANCH` (branch access checked). | Path: `customerRef`. `NoteCreateRequest`: required `type` (`BRANCH_VISIT`, `PHONE_CALL`, `EMAIL`, `KYC_CHECK`), required `subject` (max 200); optional `detail` (max 2000), optional `occurredAt: Instant` (defaults to now; at most five minutes in the future). | `NoteResponse` as above. | `201`; `400 VALIDATION_FAILED`; `401`; `403 NOT_YOUR_BRANCH`; `404 CUSTOMER_NOT_FOUND`. |
| `GET /api/customers/{customerRef}/applications` | Bearer; `LENDING`, `BRANCH` (branch access checked). | Path: `customerRef`. | `List<ApplicationSummaryResponse>` (see Applications). | `200`; `401`; `403 NOT_YOUR_BRANCH`; `404 CUSTOMER_NOT_FOUND`. |
| `GET /api/my/profile` | Bearer; `CUSTOMER`. | None. | `MyProfileResponse`: `customerRef`, `firstName`, `lastName`, `email`, `branchName`. Customer record is matched by account email. | `200`; `401`; `404 NO_CUSTOMER_RECORD`. |
| `GET /api/my/applications` | Bearer; `CUSTOMER`. | None. | `List<MyApplicationSummaryResponse>`: `applicationRef`, `product`, `status`, `requestedAmount`, `agreedAmount`, `termMonths`, `submittedAt`, `lastUpdated`, `disbursedOn`, `canWithdraw`. `agreedAmount` is omitted until approved. | `200` (empty list if no customer record); `401`. |
| `GET /api/my/applications/{applicationRef}` | Bearer; `CUSTOMER`, own customer record only. | Path: `applicationRef`. | `MyApplicationDetailResponse`: `applicationRef`, `product`, `purpose`, `branchName`, `status`, `message`, `requestedAmount`, `agreedAmount`, `termMonths`, `submittedAt`, `lastUpdated`, `disbursedOn`, `canWithdraw`, `journey[]` (`status`, `at`). | `200`; `401`; `404 APPLICATION_NOT_FOUND` for missing or another customer's application. |
| `POST /api/my/applications` | Bearer; `CUSTOMER`. | `MyApplicationCreateRequest`: required `product`, `requestedAmount`, `termMonths`, `purpose` (max 500). Product amount and term limits apply. | `MyApplicationDetailResponse`. | `201`; `400 VALIDATION_FAILED`; `401`; `404 NO_CUSTOMER_RECORD`; `409 CUSTOMER_CLOSED` or `DUPLICATE_APPLICATION`. |
| `POST /api/my/applications/{applicationRef}/withdraw` | Bearer; `CUSTOMER`, own application only. | Path: `applicationRef`. Optional `WithdrawRequest`: optional `reason` (max 500); body may be omitted. | `MyApplicationDetailResponse` with status `WITHDRAWN`. | `200`; `401`; `404 APPLICATION_NOT_FOUND`; `409 CANNOT_WITHDRAW` if approved or closed. |

Evidence: [CustomerController](backend/src/main/java/com/calderbridge/banking/onboarding/web/CustomerController.java),
[CustomerService](backend/src/main/java/com/calderbridge/banking/onboarding/service/CustomerService.java),
[CustomerUpdateRequest](backend/src/main/java/com/calderbridge/banking/onboarding/web/dto/CustomerUpdateRequest.java),
[CustomerNoteController](backend/src/main/java/com/calderbridge/banking/onboarding/web/CustomerNoteController.java),
[NoteCreateRequest](backend/src/main/java/com/calderbridge/banking/onboarding/web/dto/NoteCreateRequest.java),
[MyApplicationController](backend/src/main/java/com/calderbridge/banking/lending/web/MyApplicationController.java),
[CustomerApplicationService](backend/src/main/java/com/calderbridge/banking/lending/service/CustomerApplicationService.java),
[BranchAccess](backend/src/main/java/com/calderbridge/banking/onboarding/service/BranchAccess.java).

## Branches

| Method and endpoint | Authentication / permitted roles | Request | Response | Statuses and errors |
|---|---|---|---|---|
| `GET /api/branches` | Bearer; `LENDING` only. | None. | `List<BranchResponse>`: `branchRef`, `name`, `town`, `region`, `sortCode`, `openedOn: LocalDate`, `customerCount`, `totalOnDeposit`. | `200`; `401`; `403 FORBIDDEN`. |
| `GET /api/branches/{branchRef}` | Bearer; `LENDING` only. | Path: `branchRef`. | `BranchResponse` as above. | `200`; `401`; `403 FORBIDDEN`; `404 BRANCH_NOT_FOUND`. |

Evidence: [BranchController](backend/src/main/java/com/calderbridge/banking/onboarding/web/BranchController.java),
[BranchResponse](backend/src/main/java/com/calderbridge/banking/onboarding/web/dto/BranchResponse.java),
[BranchService](backend/src/main/java/com/calderbridge/banking/onboarding/service/BranchService.java).

## Applications

`ApplicationSummaryResponse` fields: `applicationRef`, `customerRef`, `customerName`, `branchRef`, `branchName`,
`product`, `stage`, `channel`, `requestedAmount`, `agreedAmount`, `termMonths`, `submittedAt`, `updatedAt`.

Common application detail fields: `applicationRef`, `customerRef`, `customerName`, `branchRef`, `branchName`,
`product`, `stage`, `channel`, `purpose`, `requestedAmount`, `agreedAmount`, `termMonths`, `submittedAt`,
`updatedAt`, `disbursedOn`.

| Method and endpoint | Authentication / permitted roles | Parameters and request | Response | Statuses and errors |
|---|---|---|---|---|
| `GET /api/applications` | Bearer; `LENDING`, `BRANCH` (branch users scoped to their branch). | Query: `page` (default 0), `size` (default 20), optional `q`, `stage`, `product`, `branchRef`. | `PageResponse<ApplicationSummaryResponse>`: `items`, `page`, `size`, `totalElements`, `totalPages`. | `200`; `400 INVALID_PARAMETER`; `401`; `403 FORBIDDEN` or `NOT_YOUR_BRANCH`. |
| `GET /api/applications/{applicationRef}` | Bearer; `LENDING`, `BRANCH` (branch access checked). | Path: `applicationRef`. | Role-dependent detail described below. | `200`; `401`; `403 NOT_YOUR_BRANCH`; `404 APPLICATION_NOT_FOUND`. |
| `POST /api/applications` | Bearer; `LENDING`, `BRANCH` (branch user may apply only for own-branch customer). | `ApplicationCreateRequest`: required `customerRef`, `product`, `requestedAmount`, `termMonths`, `purpose` (max 500). | Role-dependent detail; new application starts at `SUBMITTED`. | `201`; `400 VALIDATION_FAILED` or `MALFORMED_REQUEST`; `401`; `403 NOT_YOUR_BRANCH`; `404 CUSTOMER_NOT_FOUND`; `409 CUSTOMER_CLOSED` or `DUPLICATE_APPLICATION`. |
| `PUT /api/applications/{applicationRef}` | Bearer; `LENDING` only. | Path: `applicationRef`. `ApplicationUpdateRequest`: `version`, `requestedAmount`, `termMonths`, `purpose` (max 500), optional `agreedAmount`. Agreed amount can be set only during underwriting; omitting it during underwriting clears it. Product cannot be changed. | `ApplicationDetailResponse`. | `200`; `400 VALIDATION_FAILED`; `401`; `403 FORBIDDEN`; `404 APPLICATION_NOT_FOUND`; `409 APPLICATION_CHANGED`, `APPLICATION_LOCKED` (approved), or `APPLICATION_CLOSED` (final). |
| `POST /api/applications/{applicationRef}/stage` | Bearer; `LENDING`, `BRANCH`; branch users may only withdraw, subject to ownership. | Path: `applicationRef`. `StageChangeRequest`: required `fromStage`, `toStage`; optional `reason` (max 500), `agreedAmount`. | Role-dependent detail. | `200`; `400 VALIDATION_FAILED` or `INVALID_PARAMETER`; `401`; `403 NOT_YOUR_BRANCH`, `LENDING_ONLY`, `SELF_APPROVAL`, or `APPROVAL_LIMIT_EXCEEDED`; `404 APPLICATION_NOT_FOUND`; `409 STALE_STAGE`, `APPLICATION_CLOSED`, `INVALID_STAGE_MOVE`, or `CREDIT_CHECK_REQUIRED`. An agreed amount greater than requested is a validation failure (`400`). |

Lending's `ApplicationDetailResponse` additionally has `customerHasNationalInsuranceNumber`, `submittedBy`, `version`,
`creditChecks[]` (`score`, `band`, `bureauReference`, `checkedBy`, `checkedAt`) and `history[]` (`fromStage`,
`toStage`, `reason`, `changedBy`, `changedAt`). Branches receive `BranchApplicationDetailResponse`: common fields
plus `customerHasNationalInsuranceNumber`, latest `creditBand` and `creditCheckedAt`, and `history[]` with
`fromStage`, `toStage`, `reason`, `changedAt` (no actor name or score).

The workflow goes one stage at a time. Underwriting requires a completed credit check. Approval requires an agreed
amount no greater than the request; an officer may approve through £50,000 inclusive, and nobody may approve an
application they submitted or most recently moved into underwriting. `DISBURSED`, `DECLINED`, and `WITHDRAWN` are
final. See [StagePolicy](backend/src/main/java/com/calderbridge/banking/lending/service/StagePolicy.java) and
[ApprovalAuthority](backend/src/main/java/com/calderbridge/banking/lending/service/ApprovalAuthority.java).

Evidence: [ApplicationController](backend/src/main/java/com/calderbridge/banking/lending/web/ApplicationController.java),
[ApplicationService](backend/src/main/java/com/calderbridge/banking/lending/service/ApplicationService.java),
[ApplicationCreateRequest](backend/src/main/java/com/calderbridge/banking/lending/web/dto/ApplicationCreateRequest.java),
[ApplicationUpdateRequest](backend/src/main/java/com/calderbridge/banking/lending/web/dto/ApplicationUpdateRequest.java),
[StageChangeRequest](backend/src/main/java/com/calderbridge/banking/lending/web/dto/StageChangeRequest.java),
[ApplicationMapper](backend/src/main/java/com/calderbridge/banking/lending/web/mapper/ApplicationMapper.java).

## Credit checks

| Method and endpoint | Authentication / permitted roles | Request | Response | Statuses and errors |
|---|---|---|---|---|
| `POST /api/applications/{applicationRef}/credit-check` | Bearer; `LENDING` only. | Path: `applicationRef`; no body. | `ApplicationDetailResponse`; the newest `CreditCheckResponse` appears first in `creditChecks[]`: `score`, `band`, `bureauReference`, `checkedBy`, `checkedAt`. | `200`; `401`; `403 FORBIDDEN`; `404 APPLICATION_NOT_FOUND`; `409 CREDIT_CHECK_NOT_ALLOWED` unless in `SCREENING`, or `NO_NI_NUMBER`; `503 BUREAU_UNAVAILABLE` with `Retry-After: 60`. Bureau failure records no check and leaves the application unchanged. |

A completed check is required to move to underwriting (`CREDIT_CHECK_REQUIRED`). The API does **not** prevent a
second completed check while the application remains in screening.

Evidence: [ApplicationController](backend/src/main/java/com/calderbridge/banking/lending/web/ApplicationController.java),
[ApplicationService](backend/src/main/java/com/calderbridge/banking/lending/service/ApplicationService.java),
[CreditBureau](backend/src/main/java/com/calderbridge/banking/lending/service/CreditBureau.java),
[LendingExceptionHandler](backend/src/main/java/com/calderbridge/banking/lending/web/LendingExceptionHandler.java).

## In-flight reporting

| Method and endpoint | Authentication / permitted roles | Request | Response | Statuses and errors |
|---|---|---|---|---|
| `GET /api/lending/in-flight` | Bearer; `LENDING` only. | No parameters or body. | `InFlightResponse`: `asAt: Instant`, `byStage[]`, `byProduct[]`, `total`. Each line has optional `stage`/`product`, `count`, `value`, `requested`. `value` uses agreed amount when present, otherwise requested amount; `requested` always uses requested amount. Zero-count stage/product lines are included. | `200`; `401`; `403 FORBIDDEN`. |

This is a current snapshot. Open stages are `SUBMITTED`, `SCREENING`, `UNDERWRITING`, and `APPROVED`. There is no
historical/as-of query parameter.

Evidence: [ApplicationService](backend/src/main/java/com/calderbridge/banking/lending/service/ApplicationService.java),
[InFlightSummary](backend/src/main/java/com/calderbridge/banking/lending/service/InFlightSummary.java),
[InFlightResponse](backend/src/main/java/com/calderbridge/banking/lending/web/dto/InFlightResponse.java),
[InFlightLineResponse](backend/src/main/java/com/calderbridge/banking/lending/web/dto/InFlightLineResponse.java).

## Public application status

| Method and endpoint | Authentication / permitted caller | Query | Response | Statuses and errors |
|---|---|---|---|---|
| `GET /api/status` | Public; reference and applicant date of birth must match. | Required `reference: String`, `dateOfBirth: LocalDate` (ISO date). | `StatusLookupResponse`: `applicationRef`, `product`, `status`, `lastUpdated: Instant`. | `200`; `400 INVALID_PARAMETER`; `404 APPLICATION_NOT_FOUND` for unknown reference or non-matching DOB. |

The customer-facing status mapping is `SUBMITTED → RECEIVED`; `SCREENING`/`UNDERWRITING → IN_REVIEW`;
`APPROVED → APPROVED`; `DISBURSED → PAID_OUT`; `DECLINED → DECLINED`; `WITHDRAWN → WITHDRAWN`. Evidence:
[StatusController](backend/src/main/java/com/calderbridge/banking/lending/web/StatusController.java),
[StatusLookupService](backend/src/main/java/com/calderbridge/banking/lending/service/StatusLookupService.java),
[CustomerStatusView](backend/src/main/java/com/calderbridge/banking/lending/domain/CustomerStatusView.java).

## Response differences by audience

- Staff application detail uses different DTOs by role. Lending receives score, bureau reference, check operator,
  submitter, version, and named stage-history actors. Branch receives only the latest credit band/check time and
  history without actor names. This is separate from branch-scoped access.
- Staff application lists share a summary DTO; branch users are restricted to their own branch.
- Customer endpoints return a reduced, customer-facing view with status/message/journey and withdrawal capability.
  They omit score/band, internal reasons, and staff names.
- Public status lookup returns only application reference, product, customer-facing status, and last-updated time.
- Customer detail exposes only `hasNationalInsuranceNumber`, not the National Insurance number itself.

Evidence: [ApplicationMapper](backend/src/main/java/com/calderbridge/banking/lending/web/mapper/ApplicationMapper.java),
[BranchAccess](backend/src/main/java/com/calderbridge/banking/onboarding/service/BranchAccess.java),
[CustomerMapper](backend/src/main/java/com/calderbridge/banking/onboarding/web/mapper/CustomerMapper.java).

## Stakeholder support and gaps

| Request | Assessment | What the API establishes / gap |
|---|---|---|
| Lending views/manages applications and pipeline; branches view their own customers/applications and take applications. | Supported | Relevant operations exist with role and branch restrictions. The API provides data and operations, not screens or menus. |
| Branches cannot see other branches' customers or credit scores, but need a rough credit view. | Supported | Branch detail is scoped and exposes credit band, not score. |
| Customers apply online and view their own applications without internal comments, score, or staff activity. | Partially supported | Customer endpoints and reduced DTOs exist. “Everything” is broader than the returned fields; the meaning of “comments” is ambiguous. |
| Manager approval over £50,000; no self-approval. | Supported | Approval authority enforces an inclusive £50,000 officer limit and prevents approval by the submitter or latest actor to move the application into underwriting. A separate sign-off workflow is not established. |
| Pipeline totals by stage/product using agreed amount when available. | Supported | Server computes current in-flight totals. No historical snapshot query exists. |
| Keep pipeline current while going easy on the server. | Partially supported | Snapshot includes `asAt`; refresh frequency, push/polling, caching, and load contract are not established. |
| Avoid duplicate credit searches and wait rather than decline when bureau is unavailable. | Partially supported | Bureau failure returns 503 without recording a check; repeat checks while in screening are not prevented. |
| Monthly repayment calculations/product comparisons. | Not supported | No calculator/quote API found. Rates, fees, formula, and comparison behavior are not established. |
| Upload payslips/bank statements. | Not supported | No application document operations or DTOs found. |
| SMS approval notification and online agreement signature. | Not supported | No notification, agreement, or signature operations found. |
| Export figures to spreadsheet or slide. | Not supported | In-flight endpoint returns JSON; no export operation found. |
| Financial Crime warning on customer page. | Not supported | No flag field in customer DTO/mapping. Flag meaning, source, and lifecycle are not established. |
| Add missing National Insurance numbers. | Not supported | Customer update request has no NI field; detail only exposes a presence boolean. |
| Managers manage approval limits or add staff. | Not supported | No user/authority administration operations found; self-registration creates customer accounts. |
| Explain concurrent application edits. | Partially supported | Stage changes can fail with `STALE_STAGE`; versioned edits can fail with `APPLICATION_CHANGED` or `CUSTOMER_CHANGED`. A broader collaboration/locking protocol is not established. |
| Welsh UI and tablet support. | Not supported by this backend repository | No frontend/localization implementation is present; translations and browser compatibility are not established. |
| Prevent accidental payout. | Ambiguous | `DISBURSED` records a date and may activate a customer. Whether it executes a real payment or has safeguards outside this repository is not established. |

## Context documents

- [README.md](README.md) documents setup, intended workflow, business rules, and an API overview.
- [docs/stakeholder-brief.md](docs/stakeholder-brief.md) records stakeholder requests; it is explicitly not a specification.
