import { inject, Injectable } from "@angular/core";
import { LoanSubmissionRequest, Submission } from "../../core/models/api.models";
import { ApiClientService } from "../../core/services/api-client.service";
import { API_ENDPOINTS } from "../../core/services/api.config";
import { ApiService } from "../../core/services/api.service";

export interface PartyOption { id: number; name: string; }
export interface SubmissionOptions { borrowers: PartyOption[]; lenders: PartyOption[]; }

@Injectable({ providedIn: "root" })
export class BrokerApiService {
  private readonly client = inject(ApiClientService);
  private readonly portfolio = inject(ApiService);
  submissionOptions() {
    return this.client.http.get<SubmissionOptions>(
      this.client.url(`${API_ENDPOINTS.submissions}/options`),
    );
  }

  submitLoan(body: LoanSubmissionRequest) {
    return this.client.http.post<Submission>(
      this.client.url(API_ENDPOINTS.submissions),
      body,
    );
  }

  loadPortfolio() { return this.portfolio.loadPortfolio({ brokerPayouts: true, submissions: true }); }

}
