import { Component, inject } from "@angular/core";
import { CurrencyPipe } from "@angular/common";
import { PortalStore } from "../../../core/store/portal.store";
@Component({
  selector: "app-portfolio-summary",
  imports: [CurrencyPipe],
  templateUrl: "./portfolio-summary.component.html",
})
export class PortfolioSummaryComponent {
  readonly store = inject(PortalStore);
}
