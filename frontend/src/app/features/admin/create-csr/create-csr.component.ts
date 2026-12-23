import { Component, DestroyRef, inject, signal } from "@angular/core";
import { FormBuilder, ReactiveFormsModule, Validators } from "@angular/forms";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { finalize } from "rxjs";
import { AdminApiService } from "../admin-api.service";
import { errorText } from "../../../core/utils/error-text";

@Component({
  selector: "app-create-csr",
  imports: [ReactiveFormsModule],
  templateUrl: "./create-csr.component.html",
  styleUrl: "./create-csr.component.css",
})
export class CreateCsrComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(AdminApiService);
  private readonly destroy = inject(DestroyRef);
  readonly loading = signal(false);
  readonly success = signal("");
  readonly error = signal("");
  readonly form = this.fb.nonNullable.group({
    email: ["", [Validators.required, Validators.email]],
    password: ["", [Validators.required, Validators.minLength(8)]],
  });

  submit(): void {
    if (this.loading()) return;
    this.success.set("");
    this.error.set("");
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.loading.set(true);
    this.api.createCsr(this.form.getRawValue()).pipe(
      takeUntilDestroyed(this.destroy),
      finalize(() => this.loading.set(false)),
    ).subscribe({
      next: result => { this.form.reset(); this.success.set(result.message); },
      error: err => this.error.set(err.status === 401 ? "Session expired or missing. Sign in again."
        : err.status === 403 ? "Only an authorized administrator can create a CSR."
        : err.status === 409 ? "Email already exists."
        : err.status === 404 ? "CSR creation API not found. Check the backend endpoint."
        : errorText(err)),
    });
  }
}
