import { Component } from "@angular/core";
import { RouterLink } from "@angular/router";
import { PortfolioSummaryComponent } from "../../../shared/components/portfolio-summary/portfolio-summary.component";

@Component({
  selector: "app-borrower-dashboard",
  imports: [RouterLink, PortfolioSummaryComponent],
  templateUrl: "./borrower-dashboard.component.html",
})
export class BorrowerDashboardComponent {}
