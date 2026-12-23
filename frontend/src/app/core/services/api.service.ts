import { inject, Injectable } from "@angular/core";
import { Loan, Due, Payment, Payout, Submission, Bank } from "../models/api.models";
import { ApiClientService } from "../services/api-client.service";
import { API_ENDPOINTS } from "../services/api.config";
import { forkJoin, of, Observable } from "rxjs";

@Injectable({ providedIn: "root" })
export class ApiService {
  private readonly client = inject(ApiClientService);
  getLoans() {
    return this.client.http.get<Loan[]>(this.client.url(API_ENDPOINTS.loans));
  }

  getLoan(id: number) {
    return this.client.http.get<Loan>(this.client.url(API_ENDPOINTS.loan(id)));
  }

  getAmountDue(id: number) {
    return this.client.http.get<Due>(this.client.url(API_ENDPOINTS.amountDue(id)));
  }

  getPaymentHistory(loanId: number) {
    return this.client.http.get<Payment[]>(this.client.url(API_ENDPOINTS.payments), {
      params: { loanId },
    });
  }

  getBrokerPayouts() {
    return this.client.http.get<Payout[]>(this.client.url(API_ENDPOINTS.brokerPayouts));
  }

  getLenderPayouts() {
    return this.client.http.get<Payout[]>(this.client.url(API_ENDPOINTS.lenderPayouts));
  }

  getSubmissions() {
    return this.client.http.get<Submission[]>(this.client.url(API_ENDPOINTS.submissions));
  }

  /** Shared portfolio reads, selected by each role service. */
  loadPortfolio(options: { brokerPayouts?: boolean; lenderPayouts?: boolean;
    submissions?: boolean; banks?: Observable<Bank[]> } = {}) {
    return forkJoin({
      loans: this.getLoans(),
      brokerPayouts: options.brokerPayouts ? this.getBrokerPayouts() : of([] as Payout[]),
      lenderPayouts: options.lenderPayouts ? this.getLenderPayouts() : of([] as Payout[]),
      submissions: options.submissions ? this.getSubmissions() : of([] as Submission[]),
      banks: options.banks ?? of([] as Bank[]),
    });
  }
}
