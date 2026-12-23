import { Component, DestroyRef, inject, signal } from "@angular/core";
import { FormBuilder, ReactiveFormsModule, Validators } from "@angular/forms";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { finalize } from "rxjs";
import { CreateLenderRequest } from "../../../core/models/api.models";
import { AdminApiService } from "../admin-api.service";
import { accountsMatch, bcryptLength, onboardingError } from "../onboarding-validation";

@Component({
  selector: "app-create-lender",
  imports: [ReactiveFormsModule],
  templateUrl: "./create-lender.component.html",
  styleUrl: "./create-lender.component.css",
})
export class CreateLenderComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(AdminApiService);
  private readonly destroy = inject(DestroyRef);

  readonly loading = signal(false);
  readonly success = signal("");
  readonly error = signal("");

  readonly form = this.fb.nonNullable.group({
    name: ["", [Validators.required, Validators.pattern(/\S/), Validators.maxLength(150)]],
    email: ["", [Validators.required, Validators.email, Validators.maxLength(150)]],
    password: ["", [Validators.required, Validators.pattern(/\S/), Validators.minLength(8), bcryptLength]],
    phone: ["", Validators.maxLength(30)],
    taxId: ["", [Validators.required, Validators.pattern(/\S/), Validators.maxLength(20)]],
    routingNumber: ["", [Validators.required, Validators.pattern(/^\d{9}$/)]],
    accountNumber: ["", [Validators.required, Validators.pattern(/^\d{4,17}$/)]],
    confirmAccountNumber: ["", Validators.required],
  }, { validators: accountsMatch });

  invalid(name: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[name];
    return control.touched && control.invalid;
  }

  reset(): void {
    if (this.loading()) return;
    this.form.reset();
    this.success.set("");
    this.error.set("");
  }

  submit(): void {
    if (this.loading()) return;
    this.success.set("");
    this.error.set("");
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.error.set("Please correct the highlighted fields.");
      return;
    }
    const values = this.form.getRawValue();
    const request: CreateLenderRequest = {
      name: values.name.trim(),
      email: values.email.trim().toLowerCase(),
      password: values.password,
      phone: values.phone.trim(),
      taxId: values.taxId.trim(),
      routingNumber: values.routingNumber,
      accountNumber: values.accountNumber,
    };
    this.loading.set(true);
    this.api.createLender(request).pipe(
      takeUntilDestroyed(this.destroy),
      finalize(() => this.loading.set(false)),
    ).subscribe({
      next: result => {
        this.form.reset();
        this.success.set(`Lender created successfully (profile ID: ${result.id}, user ID: ${result.userId}).`);
      },
      error: err => this.error.set(onboardingError(err)),
    });
  }
}
