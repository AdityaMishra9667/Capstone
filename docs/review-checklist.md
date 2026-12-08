# Review checklist

Use this checklist when you ask Copilot (or a colleague) to review the frontend you wrote. Work through every
section. For each finding, record the file, what is wrong, how serious it is, and whether you fixed it,
deferred it or rejected it. The findings go in `docs/review-report.md`.

A finding needs evidence: a file and line, a request you saw, or a test that fails. "Looks fine" and "might be a
problem" are not findings.

## 1. Specification

- Every acceptance criterion (`AC-nn`) is met. Name any that are not.
- Every acceptance criterion appears in the traceability table with a test or a manual script.
- Every place the brief asked for something this server cannot do is recorded, with the answer you gave.

## 2. Security

- **Token.** The place where the token is kept is the one you defended in the review report. It is never logged,
  never put in a URL, and never sent anywhere except to the server's own API.
- **Untrusted text.** Notes, reasons, purposes, names and any other text typed by another person are rendered as
  text and never as markup. Search for raw HTML insertion and for any link built from user input.
- **Personal data in URLs.** A date of birth, an email address or a National Insurance number never goes into the
  browser's address bar or history, except where the API itself requires it as a query parameter.
- **Secrets.** No password, key, token or real credential is committed, including in tests, fixtures and docs.
- **Unexpected responses.** A response with a missing field, an unknown code, a wrong type or an unexpected
  status does not crash the screen or leak internals to the user.
- **Server authority.** No rule is enforced only in the interface. List each rule the interface enforces, and
  whether the server enforces it too.

## 3. Roles and what each person sees

- Each role has its own menu, and nobody is shown a link they cannot use.
- Route guards cover visitors, signed-in users and each role. Typing a URL by hand gets the right result for every
  role.
- A signed-in user is not shown the login or registration page.
- A customer, and a visitor looking up an application, see only what the server sent them: never a credit score or
  band, never a name from the bank's side, never a reason, never a staff stage. Nothing is worked out from fields they
  were not sent.
- A branch user sees only their own branch's customers and applications, a credit band and never a score, and never
  who on the Lending side did what. A field that is absent from a branch response is not shown as empty, zero or "no".
- A branch user cannot reach the actions that belong to the Lending team (moving an application on, running a credit
  check, correcting an application, approving, the in-flight figures, the branches).
- A lending officer is not offered an approval the server will refuse (their own application, one they sent to
  underwriting, or one above their limit), and the screen says why.
- Logging out, an expired token and an account that stops being valid mid-session all end in a clean sign-in
  state, with no stale data left on screen.

## 4. Network calls and error handling

- Every HTTP call goes through the one API module, and nothing else calls the network.
- Both of the server's error shapes (a code and a message, and a map of field messages) are handled.
- Every error code the server can return has a message a person can act on, and an unknown code has a sensible
  fallback.
- The base path and the token header are set in one place.
- Requests that fail because of a refusal, a timeout or a lost connection are told apart, and each gives the user a
  way forward.
- A slow call (the credit bureau can take several seconds) shows that it is working, cannot be sent twice, and does
  not time out before the server would answer. A `503 BUREAU_UNAVAILABLE` tells the user nothing changed and lets them
  try again.
- Two people acting on the same record at once is handled, and the loser is told clearly.

## 5. Screens and states

- Every screen handles loading, empty, error and forbidden states, and each looks different from the others.
- Forms validate before they submit, and their rules agree with the server's. Server messages appear next to the
  field they concern.
- Buttons that change data cannot be pressed twice while a request is running.
- Actions the rules do not allow are not offered, and the interface explains the ones it hides or disables.
- Actions that cannot be undone (pay out, decline, withdraw) ask for confirmation, and collect a reason or an amount
  where the server requires one. Everyday moves do not.
- Running a credit check again is confirmed: every check is a search on the customer's credit file.
- Screens that refresh on an interval pause when the tab is hidden or a form is open, and never stack requests.

## 6. Time

- Times from the server are UTC instants and are always shown in UK time (`Europe/London`), with no screen showing UTC or
  the browser's own zone. A time either side of the clocks changing (last Sunday of March and of October) shows the right
  offset, BST or GMT, and the hour that happens twice in October can be told apart.
- Calendar dates from the server (`1990-04-12`: a date of birth, the day a loan was paid out) are days, not instants,
  and are never shifted by a zone conversion, whatever zone the browser is in.
- A date of birth typed into the status lookup is sent as the day typed.
- A time a person types (when a note's contact happened) is read as UK time.
- Nothing compares or sorts times as text, except ISO dates of the same form.

## 6a. Money

- Amounts arrive as strings with two decimal places and are shown as pounds and pence, unchanged.
- Nothing adds, subtracts or compares money as JavaScript numbers. Every total on screen is one the server sent: the
  value of a pipeline column, the in-flight figures, a branch's deposits. (A float is how ONB-309 happened.)
- Amounts a person types are checked for pounds and pence (at most two decimal places, within the product's limits, an
  agreed amount no more than the amount requested) and sent as strings.
- The in-flight figures say what they include: open applications only, at the agreed amount where there is one and the
  requested amount otherwise, as at when.

## 7. Domain rules

- An application moves one step at a time, never skips, and goes back at most one step, with a reason. Paid out,
  declined and withdrawn are final, and nothing is offered after them.
- Underwriting needs a credit check; approving needs an agreed amount and the authority to approve it; declining,
  withdrawing and going back need a reason.
- Branches are offered only "withdraw". Customers may withdraw only until approval.
- A new application is offered only for a customer whose account is not closed, and the screen copes with a duplicate
  being refused.
- Every move sends the stage the user saw. When someone else got there first, the user is told and sees the
  application as it is now.
- An edit sends the version it was made from; a conflicting edit is not lost silently.
- The in-flight figures and the branch totals are shown as the server gives them, never recalculated.

## 8. Code quality

- A screen is built the way your conventions say, and the folders and names follow them.
- No duplicated logic that should be shared, and no shared component with only one user.
- No dead code, commented-out code or leftover debugging output.
- Types describe what the server actually returns, and there is no unchecked cast that hides a mismatch.
- Names say what a thing is for. Comments explain why, not what.

## 9. Tests

- The API module is tested against every error shape the server returns.
- Guards and navigation are tested for every role and for a visitor.
- The message catalogue, money formatting and time formatting are tested.
- At least four screens from different parts of the application are tested with the server mocked, and each has a
  happy path and every refusal path you can name.
- Tests are named after the acceptance criteria they prove.
- A test that never fails is not a test. Check that the important ones fail when you break the code.

## 10. Accessibility

- Every control can be reached and used with the keyboard, and focus is visible.
- Every form field has a label, and every error is tied to its field.
- Status is never shown by colour alone.
- Dialogs trap focus while open and give it back when they close.

## How to use Copilot on this checklist

1. Give Copilot one section at a time, with the files it concerns, rather than the whole project at once.
2. Ask it to quote the line behind every finding, and to say which checklist item it breaks.
3. Check every finding yourself before you accept it. Copilot is sometimes wrong, and some suggestions will make
   the code worse. Keep one you were right to reject, with your reason.
4. Record every finding, accepted or not, in `docs/review-report.md`.
