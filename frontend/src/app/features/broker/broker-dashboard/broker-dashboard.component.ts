import { Component, inject } from "@angular/core";
import { RouterLink } from "@angular/router";
import { PortfolioSummaryComponent } from "../../../shared/components/portfolio-summary/portfolio-summary.component";
import { CurrencyPipe } from "@angular/common";
import { PortalStore } from "../../../core/store/portal.store";
@Component({
  selector: "app-broker-dashboard",
  imports: [RouterLink, PortfolioSummaryComponent, CurrencyPipe],
  templateUrl: "./broker-dashboard.component.html",
})
export class BrokerDashboardComponent {
  readonly store = inject(PortalStore);
}
