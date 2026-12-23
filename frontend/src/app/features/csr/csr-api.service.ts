import { inject, Injectable } from "@angular/core";
import { ApiService } from "../../core/services/api.service";

@Injectable({ providedIn: "root" })
export class CsrApiService {
  private readonly portfolio = inject(ApiService);


  loadPortfolio() { return this.portfolio.loadPortfolio({ brokerPayouts: true, lenderPayouts: true, submissions: true }); }

}
