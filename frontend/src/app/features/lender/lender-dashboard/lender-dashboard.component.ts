import { Component, inject } from "@angular/core";
import { RouterLink } from "@angular/router";
import { PortfolioSummaryComponent } from "../../../shared/components/portfolio-summary/portfolio-summary.component";
import { CurrencyPipe } from "@angular/common";
import { PortalStore } from "../../../core/store/portal.store";
@Component({
  selector: "app-lender-dashboard",
  imports: [RouterLink, PortfolioSummaryComponent, CurrencyPipe],
  templateUrl: "./lender-dashboard.component.html",
})
export class LenderDashboardComponent {
  readonly store = inject(PortalStore);
}
