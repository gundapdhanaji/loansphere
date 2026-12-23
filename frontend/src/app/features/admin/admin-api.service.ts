import { inject, Injectable } from "@angular/core";
import {
  CreateBorrowerRequest,
  CreateBorrowerResponse,
  CreateLenderRequest,
  CreateBrokerRequest,
  LenderProfile,
  BrokerProfile,
  DailyRun,
  LocalJob,
  ServicingDay,
  Submission,
} from "../../core/models/api.models";
import { ApiClientService } from "../../core/services/api-client.service";
import { API_ENDPOINTS } from "../../core/services/api.config";
import { ApiService } from "../../core/services/api.service";

@Injectable({ providedIn: "root" })
export class AdminApiService {
  private readonly client = inject(ApiClientService);
  private readonly portfolio = inject(ApiService);
  boardLoan(id: number) {
    return this.client.http.post<Submission>(
      this.client.url(API_ENDPOINTS.review(id, "board")),
      {},
    );
  }

  rejectLoan(id: number, reason: string) {
    return this.client.http.post<Submission>(
      this.client.url(API_ENDPOINTS.review(id, "reject")),
      { reason },
    );
  }

  getServicingDay() {
    return this.client.http.get<ServicingDay>(
      this.client.url(API_ENDPOINTS.servicingDay),
    );
  }

  advanceOneDay(expectedToday: string) {
    return this.client.http.post<DailyRun>(
      this.client.url(API_ENDPOINTS.nextDay),
      {},
      { params: { expectedToday } },
    );
  }

  runNightlyJobs() {
    return this.client.http.post<DailyRun>(
      this.client.url(API_ENDPOINTS.localJob("jobs/run-all")),
      {},
    );
  }

  runLocalJob(job: LocalJob, days = 1) {
    return this.client.http.post<Record<string, unknown>>(
      this.client.url(API_ENDPOINTS.localJob(job)),
      {},
      job === "clock/advance" ? { params: { days } } : {},
    );
  }

  loadPortfolio() {
    return this.portfolio.loadPortfolio({
      brokerPayouts: true,
      lenderPayouts: true,
      submissions: true,
    });
  }

  createCsr(body: { email: string; password: string }) {
    return this.client.http.post<{
      message: string;
      email: string;
      role: "CSR";
    }>(this.client.url(API_ENDPOINTS.createCsr), body);
  }

  createBorrower(body: CreateBorrowerRequest) {
  return this.client.http.post<CreateBorrowerResponse>(
    this.client.url(API_ENDPOINTS.createBorrower),
    body
  );
}

  createLender(body: CreateLenderRequest) {
    return this.client.http.post<LenderProfile>(
      this.client.url(API_ENDPOINTS.createLender), body,
    );
  }

  createBroker(body: CreateBrokerRequest) {
    return this.client.http.post<BrokerProfile>(
      this.client.url(API_ENDPOINTS.createBroker), body,
    );
  }
}
