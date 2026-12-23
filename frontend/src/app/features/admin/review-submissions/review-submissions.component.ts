import { Component, inject } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { JsonPipe } from "@angular/common";
import { firstValueFrom } from "rxjs";
import { AdminApiService } from "../admin-api.service";
import { PortalStore } from "../../../core/store/portal.store";
import { ActionService } from "../../../core/services/action.service";
@Component({
  selector: "app-review-submissions",
  imports: [FormsModule, JsonPipe],
  templateUrl: "./review-submissions.component.html",
})
export class ReviewSubmissionsComponent {
  readonly store = inject(PortalStore);
  readonly action = inject(ActionService);
  private readonly api = inject(AdminApiService);
  rejection = "";
  async review(id: number, decision: "board" | "reject") {
    await this.action.run(async () => {
      if (decision === "reject" && !this.rejection.trim())
        throw new Error("Rejection reason is required.");
      await firstValueFrom(
        decision === "board"
          ? this.api.boardLoan(id)
          : this.api.rejectLoan(id, this.rejection.trim()),
      );
      await this.store.load("ADMIN");
      this.rejection = "";
      this.action.notice.set(
        decision === "board" ? "Loan boarded." : "Submission rejected.",
      );
    });
  }
}
