import { inject, Injectable } from "@angular/core";
import { ApiService } from "../../core/services/api.service";

@Injectable({ providedIn: "root" })
export class LenderApiService {
  private readonly portfolio = inject(ApiService);


  loadPortfolio() { return this.portfolio.loadPortfolio({ lenderPayouts: true }); }

}
