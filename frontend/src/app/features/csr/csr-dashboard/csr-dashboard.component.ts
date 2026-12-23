import { Component } from "@angular/core";
import { RouterLink } from "@angular/router";
import { PortfolioSummaryComponent } from "../../../shared/components/portfolio-summary/portfolio-summary.component";

@Component({
  selector: "app-csr-dashboard",
  imports: [RouterLink, PortfolioSummaryComponent],
  templateUrl: "./csr-dashboard.component.html",
})
export class CsrDashboardComponent {}
