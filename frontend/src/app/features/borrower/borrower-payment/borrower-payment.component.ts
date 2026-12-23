import { Component, inject, input, output, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { SessionStore } from '../../../core/store/session.store';
import { PortalStore } from '../../../core/store/portal.store';
import { BorrowerApiService } from '../borrower-api.service';
import { ActionService } from '../../../core/services/action.service';
import { PaymentAttemptService } from '../../../core/services/payment-attempt.service';
@Component({ selector: 'app-borrower-payment', imports: [FormsModule, RouterLink], templateUrl: './borrower-payment.component.html' })
export class BorrowerPaymentComponent implements OnInit {
  readonly loanId = input.required<number>(); readonly minimumDue = input.required<number>();
  readonly posted = output<void>();
  readonly store = inject(PortalStore); readonly action = inject(ActionService);
  private readonly session = inject(SessionStore); private readonly api = inject(BorrowerApiService);
  private readonly attempts = inject(PaymentAttemptService);
  bankId: number | null = null; amount: number | null = null;
  ngOnInit() { this.bankId = this.store.banks()[0]?.id ?? null; this.amount = this.minimumDue(); }
  async pay() {
    const session = this.session.session();
    if (session?.role !== 'BORROWER' || !this.bankId || !this.store.banks().some(b => b.id === this.bankId) || !this.amount || this.amount <= 0) return;
    const body = { loanId: this.loanId(), bankAccountId: this.bankId, amount: this.amount };
    await this.action.run(async () => {
      const key = this.attempts.key(session.userid, body);
      await firstValueFrom(this.api.makePayment(body, key));
      this.attempts.complete(session.userid, body);
      await this.store.load(session.role);
      this.posted.emit();
      this.action.notice.set('Payment posted using fake ACH. Payout records are pending.');
    });
  }
}
