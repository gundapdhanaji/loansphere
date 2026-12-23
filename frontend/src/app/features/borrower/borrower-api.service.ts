import { inject, Injectable } from "@angular/core";
import { AddBankAccountRequest, Bank, MakePaymentRequest, Payment } from "../../core/models/api.models";
import { ApiClientService } from "../../core/services/api-client.service";
import { API_ENDPOINTS } from "../../core/services/api.config";
import { ApiService } from "../../core/services/api.service";

@Injectable({ providedIn: "root" })
export class BorrowerApiService {
  private readonly client = inject(ApiClientService);
  private readonly portfolio = inject(ApiService);
  getBankAccounts() {
    return this.client.http.get<Bank[]>(this.client.url(API_ENDPOINTS.banks));
  }

  addBankAccount(body: AddBankAccountRequest) {
    return this.client.http.post<Bank>(this.client.url(API_ENDPOINTS.banks), body);
  }

  removeBankAccount(id: number) {
    return this.client.http.delete<void>(this.client.url(API_ENDPOINTS.bank(id)));
  }

  makePayment(body: MakePaymentRequest, key: string) {
    return this.client.http.post<Payment>(this.client.url(API_ENDPOINTS.payments), body, {
      headers: { "Idempotency-Key": key },
    });
  }

  loadPortfolio() { return this.portfolio.loadPortfolio({ banks: this.getBankAccounts() }); }

}
