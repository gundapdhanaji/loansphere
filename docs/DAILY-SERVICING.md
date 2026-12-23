# Daily servicing and disbursement

## Change log

Backend: `payment/internal` now contains `collection`, `disbursement`, `gateway`, `reversal`, and `scheduler`. Payout and NSF controllers were separated without changing their public REST paths. `DistributionService` returns separate lender and broker payout counts. The fake ACH return queue is non-destructive on fetch; each successful or safely ignored return is acknowledged after its service transaction finishes. A failed return is retained and the pipeline stops before payouts. This avoids duplicating returns on retry. A new `DailyServicingSimulation` coordinates the local Admin endpoints. `AppClock` uses calendar-day increments and a fixed local base clock so waiting in real life does not unexpectedly advance simulated dates. The existing loan allocation and late-charge rules remain intact.

Frontend: only the Admin Local Jobs component (TS, HTML, CSS), API models and centralized API service were changed; other role components, guards, navigation and styles are retained. The loan table includes next due date, grace end, days until grace end, days past due, last payment, principal balance, P&I, amount due and assessed/unposted charges. Nightly history shows separate recipient counts (not number of payout records). Refresh does not run jobs.

## Processing flow

```mermaid
flowchart TD
    A[Admin: Next day] --> B[Validate expected business date]
    B --> C[Advance calendar by one day]
    C --> D[ACH returns and NSF reversal]
    D --> E[Assess late fees for unpaid installments]
    E --> F[Flag eligible defaults]
    F --> G[Net lender and broker disbursements]
    G --> H[Update daily history and loan table]
```

Due date is inclusive. With a due date of Dec 1 and ten grace days, Dec 11 is the last grace day and Dec 12 is the first late-fee day. If paid before the grace period expires, that installment's fee is not assessed. A late fee is assessed once per unpaid due date, not daily. Default eligibility is more than 30 days past due. A full payment advances the due date. The original model does not create a separate installment ledger or accumulate all monthly installments automatically.

## APIs (local profile, ADMIN only)

| Method | Path (relative to /api/v1) | Description |
|---|---|---|
| GET | /dev/servicing-day | Clock state, history, loan balances and due/grace status |
| GET | /dev/clock | Clock and completed run history |
| POST | /dev/clock/next-day?expectedToday=YYYY-MM-DD | One-day advancement and jobs |
| POST | /dev/jobs/run-all | Run/retry today's jobs |
| POST | /dev/clock/advance?days=N | Compatibility endpoint; 1–90 days, executes jobs for every day |
| POST | /dev/jobs/late-charges, /defaults, /ach-returns, /disbursements (all under /dev/jobs) | Existing manual job endpoints |

`expectedToday` prevents repeated clicks with stale dates. The reset endpoint refuses to undo an advanced date or a run; use a fresh database. In the UI a failed run blocks further date advancement until retry; the successful steps from a failed run may already be committed, and the completed-run history counts only operations on the successful attempt. The nightly pipeline is not one distributed transaction. Local wall-clock cron jobs remain disabled; Next day executes the simulated nightly run for the newly opened day.

## Disbursement flow

Borrower payment → allocate open charges, interest, principal, escrow, extra principal → update loan → record pending payouts → nightly job nets eligible amounts by recipient → fake ACH credit. Principal is distributed by funding share; interest is distributed by funding share and lender-rate/note-rate ratio; contractual late-fee and broker skim allocations use collected amounts only. NSF cancels pending payouts or creates negative clawback records for paid payouts. The calculations have not been replaced with new business rules.

## Limitations and safety

Use a single local testing session. Clock, job history (up to 90 completed runs) and fake ACH return queue are in memory; a restart resets the simulation clock/history but leaves database transactions committed. Use a fresh disposable database to start again. The service uses fake ACH, not confirmed bank settlement; the existing approach creates payout records after debit acceptance. No automatic borrower debits, complete installment ledger, durable job scheduler, production payout idempotency or bank reconciliation are introduced. Full Maven/Spring Boot, Angular template compilation and live integration tests remain to be run locally.
