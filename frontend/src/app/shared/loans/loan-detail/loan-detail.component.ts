import { Component, DestroyRef, inject, signal } from "@angular/core";
import { CurrencyPipe } from "@angular/common";
import { ActivatedRoute, RouterLink } from "@angular/router";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import {
  catchError,
  forkJoin,
  of,
  switchMap,
  Subject,
  combineLatest,
  startWith,
  map,
} from "rxjs";
import { ApiService } from "../../../core/services/api.service";
import { SessionStore } from "../../../core/store/session.store";
import { ActionService } from "../../../core/services/action.service";
import { Due, Loan, Payment } from "../../../core/models/api.models";
import { errorText } from "../../../core/utils/error-text";
import { BorrowerPaymentComponent } from "../../../features/borrower/borrower-payment/borrower-payment.component";
@Component({
  selector: "app-loan-detail",
  imports: [CurrencyPipe, RouterLink, BorrowerPaymentComponent],
  templateUrl: "./loan-detail.component.html",
})
export class LoanDetailComponent {
  private readonly api = inject(ApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly destroy = inject(DestroyRef);
  private readonly refresh = new Subject<void>();
  readonly session = inject(SessionStore);
  readonly action = inject(ActionService);
  readonly selected = signal<Loan | null>(null);
  readonly due = signal<Due | null>(null);
  readonly history = signal<Payment[]>([]);
  readonly error = signal("");
  readonly loading = signal(false);
  constructor() {
    combineLatest([
      this.route.paramMap,
      this.refresh.pipe(startWith(undefined)),
    ])
      .pipe(
        switchMap(([params]) => {
          this.selected.set(null);
          this.due.set(null);
          this.history.set([]);
          this.error.set("");
          this.loading.set(true);
          const id = Number(params.get("id"));
          if (!Number.isSafeInteger(id) || id <= 0)
            return of({ ok: false as const, error: "Invalid loan ID" });
          return forkJoin({
            loan: this.api.getLoan(id),
            due: this.api.getAmountDue(id),
            history: this.api.getPaymentHistory(id),
          }).pipe(
            map((data) => ({ ok: true as const, data })),
            catchError((e) => of({ ok: false as const, error: errorText(e) })),
          );
        }),
        takeUntilDestroyed(this.destroy),
      )
      .subscribe((result) => {
        this.loading.set(false);
        if (!result.ok) this.error.set(result.error);
        else {
          this.selected.set(result.data.loan);
          this.due.set(result.data.due);
          this.history.set(result.data.history);
        }
      });
  }
  reload() {
    this.refresh.next();
  }
  paymentPosted() {
    this.reload();
  }
}
