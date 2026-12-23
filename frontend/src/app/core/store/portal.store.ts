import { computed, inject } from '@angular/core';
import { signalStore, withState, withComputed, withMethods, patchState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { Bank, Loan, Payout, Role, Submission } from '../models/api.models';
import { AdminApiService } from "../../features/admin/admin-api.service";
import { BorrowerApiService } from "../../features/borrower/borrower-api.service";
import { BrokerApiService } from "../../features/broker/broker-api.service";
import { LenderApiService } from "../../features/lender/lender-api.service";
import { CsrApiService } from "../../features/csr/csr-api.service";
import { HttpErrorResponse } from "@angular/common/http";
import { errorText } from '../utils/error-text';
const empty = { loans: [] as Loan[], brokerPayouts: [] as Payout[], lenderPayouts: [] as Payout[],
  submissions: [] as Submission[], banks: [] as Bank[], busy: false, error: '' };
export const PortalStore = signalStore({ providedIn: 'root' }, withState(empty), withComputed(s => ({
  balance: computed(() => s.loans().reduce((a,l) => a + Number(l.principalBalance), 0)),
  overdue: computed(() => s.loans().filter(l => l.status !== 'PAID_OFF' && l.daysPastDue > 0).length),
  brokerPaid: computed(() => s.brokerPayouts().filter(p => p.status === 'PAID').reduce((a,p) => a + Number(p.totalAmount), 0)),
  lenderPaid: computed(() => s.lenderPayouts().filter(p => p.status === 'PAID').reduce((a,p) => a + Number(p.totalAmount), 0)),
  pendingSubmissions: computed(() => s.submissions().filter(s => s.status === 'SUBMITTED').length),
})), withMethods((s) => {
  const apiByRole = {
    ADMIN: inject(AdminApiService),
    BORROWER: inject(BorrowerApiService),
    BROKER: inject(BrokerApiService),
    LENDER: inject(LenderApiService),
    CSR: inject(CsrApiService),
  };
  let generation = 0;
  return {
    reset() { generation++; patchState(s, empty); },
    async load(role: Role) {
      const current = ++generation;
      patchState(s, { busy: true, error: '' });
      try {
        const data = await firstValueFrom(apiByRole[role].loadPortfolio());
        if (current === generation) patchState(s, { ...data, busy: false });
      } catch (e) {
        if (current !== generation) return;
        const error = e instanceof HttpErrorResponse && [0, 401, 403, 502, 503, 504].includes(e.status)
          ? 'Portfolio data is unavailable. You are still signed in.'
          : errorText(e);
        patchState(s, { ...empty, error });
      }
    },
  };
}));
