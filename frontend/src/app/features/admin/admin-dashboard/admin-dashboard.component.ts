import { Component, inject } from "@angular/core";
import { RouterLink } from "@angular/router";
import { CurrencyPipe } from "@angular/common";

import {
  PortfolioSummaryComponent
} from "../../../shared/components/portfolio-summary/portfolio-summary.component";

import {
  PortalStore
} from "../../../core/store/portal.store";

@Component({
  selector: "app-admin-dashboard",

  imports: [
    RouterLink,
    PortfolioSummaryComponent,
    CurrencyPipe,
  ],

  templateUrl: "./admin-dashboard.component.html",

  styleUrl: "./admin-dashboard.component.css",
})
export class AdminDashboardComponent {

  readonly store = inject(PortalStore);

}