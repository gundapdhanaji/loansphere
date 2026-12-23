
import {
  Component,
  DestroyRef,
  inject,
  signal,
} from "@angular/core";

import {
  FormBuilder,
  ReactiveFormsModule,
  Validators,
  ValidatorFn,
} from "@angular/forms";

import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { finalize } from "rxjs";

import { AdminApiService } from "../admin-api.service";
import { errorText } from "../../../core/utils/error-text";

// ==========================================
// USA Validation Patterns
// ==========================================

const US_PHONE_PATTERN = /^[2-9][0-9]{2}[2-9][0-9]{6}$/;

const US_ZIP_PATTERN =
  /^[0-9]{5}(?:-[0-9]{4})?$/;

const US_STATE_PATTERN =
  /^(AL|AK|AZ|AR|CA|CO|CT|DE|FL|GA|HI|ID|IL|IN|IA|KS|KY|LA|ME|MD|MA|MI|MN|MS|MO|MT|NE|NV|NH|NJ|NM|NY|NC|ND|OH|OK|OR|PA|RI|SC|SD|TN|TX|UT|VT|VA|WA|WV|WI|WY|DC)$/;

const SSN_PATTERN =
  /^(?:[0-9]{9}|[0-9]{3}-[0-9]{2}-[0-9]{4})$/;

const EIN_PATTERN =
  /^(?:[0-9]{9}|[0-9]{2}-[0-9]{7})$/;

// Dynamic Tax ID Validator
const taxIdValidator: ValidatorFn = (control) => {

  const tinType =
    control.parent?.get("tinType")?.value ?? "SSN";

  const pattern =
    tinType === "EIN" ? EIN_PATTERN : SSN_PATTERN;

  return Validators.pattern(pattern)(control);
};

@Component({
  selector: "app-create-borrower",
  imports: [ReactiveFormsModule],
  templateUrl: "./create-borrower.component.html",
})
export class CreateBorrowerComponent {

  // ==========================================
  // Dependency Injection
  // ==========================================

  private readonly fb = inject(FormBuilder);
  private readonly api = inject(AdminApiService);
  private readonly destroy = inject(DestroyRef);

  // ==========================================
  // Component Signals
  // ==========================================

  readonly loading = signal(false);
  readonly success = signal("");
  readonly error = signal("");

  restrictPhone(event: Event): void {
  const input = event.target as HTMLInputElement;

  const value = input.value
    .replace(/[^0-9]/g, "")
    .slice(0, 10);

  input.value = value;

  this.form.controls.phone.setValue(value);
}

  // ==========================================
  // Reactive Form
  // ==========================================

  readonly form = this.fb.nonNullable.group({

    firstName: [
      "",
      [
        Validators.required,
        Validators.maxLength(50),
      ],
    ],

    lastName: [
      "",
      [
        Validators.required,
        Validators.maxLength(50),
      ],
    ],

    email: [
      "",
      [
        Validators.required,
        Validators.email,
      ],
    ],

    password: [
      "",
      [
        Validators.required,
        Validators.minLength(8),
      ],
    ],

    phone: [
  "",
  [
    Validators.required,
    Validators.minLength(10),
    Validators.maxLength(10),
    Validators.pattern(US_PHONE_PATTERN),
  ],
],

    street: [
      "",
      [
        Validators.required,
        Validators.maxLength(200),
      ],
    ],

    city: [
      "",
      [
        Validators.required,
        Validators.maxLength(100),
      ],
    ],

    state: [
      "",
      [
        Validators.required,
        Validators.pattern(US_STATE_PATTERN),
      ],
    ],

    zipCode: [
      "",
      [
        Validators.required,
        Validators.maxLength(8),
        Validators.pattern(US_ZIP_PATTERN),
      ],
    ],

    tinType: this.fb.nonNullable.control<"SSN" | "EIN">(
      "SSN",
      Validators.required,
    ),

    taxId: [
      "",
      [
        Validators.required,
        taxIdValidator,
      ],
    ],

    sendLateNotices: [true],

    sendPaymentReceipts: [true],

  });

  // ==========================================
  // Personal Information Fields
  // ==========================================

  readonly personalFields = [

    {
      name: "firstName",
      label: "First name",
      type: "text",
      autocomplete: "given-name",
    },

    {
      name: "lastName",
      label: "Last name",
      type: "text",
      autocomplete: "family-name",
    },

    {
      name: "email",
      label: "Email address",
      type: "email",
      autocomplete: "off",
    },

    {
      name: "password",
      label: "Password",
      type: "password",
      autocomplete: "new-password",
    },

    {
      name: "phone",
      label: "Phone number",
      type: "tel",
      autocomplete: "tel",
    },

  ] as const;

  // ==========================================
  // Address Information Fields
  // ==========================================

  readonly addressFields = [

    {
      name: "street",
      label: "Street address",
      autocomplete: "street-address",
    },

    {
      name: "city",
      label: "City",
      autocomplete: "address-level2",
    },

    {
      name: "state",
      label: "State",
      autocomplete: "address-level1",
    },

    {
      name: "zipCode",
      label: "ZIP code",
      autocomplete: "postal-code",
    },

  ] as const;

  // ==========================================
  // Constructor
  // ==========================================

  constructor() {

    // Revalidate Tax ID whenever TIN type changes
    this.form.controls.tinType.valueChanges
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe(() => {

        this.form.controls.taxId.updateValueAndValidity({
          emitEvent: false,
        });

      });

  }

  // ==========================================
  // Check Invalid Form Control
  // ==========================================

  invalid(name: keyof typeof this.form.controls): boolean {

    const control = this.form.controls[name];

    return control.touched && control.invalid;

  }

  // ==========================================
  // Reset Form
  // ==========================================

  reset(): void {

    if (this.loading()) {
      return;
    }

    this.form.reset();

    this.success.set("");
    this.error.set("");

  }

  // ==========================================
  // Submit Borrower Form
  // ==========================================

  submit(): void {

    // Prevent multiple submissions
    if (this.loading()) {
      return;
    }

    // Clear previous messages
    this.success.set("");
    this.error.set("");

    // Validate complete form
    if (this.form.invalid) {

      // Display all validation errors
      this.form.markAllAsTouched();

      this.error.set(
        "Please fill in all required fields correctly."
      );

      return;

    }

    // Get form data
    const request = this.form.getRawValue();

    // Start loading
    this.loading.set(true);

    // Call backend API
    this.api.createBorrower(request)
      .pipe(

        takeUntilDestroyed(this.destroy),

        finalize(() => {
          this.loading.set(false);
        }),

      )
      .subscribe({

        // Success Response
        next: (result) => {

          this.form.reset();

          this.success.set(
            `${result.message} (ID: ${result.id})`
          );

        },

        // Error Response
        error: (err) => {

          switch (err.status) {

            case 0:

              this.error.set(
                "Unable to connect to the server."
              );

              break;

            case 400:

              this.error.set(
                "Invalid borrower details. Please check the entered information."
              );

              break;

            case 401:

              this.error.set(
                "Your session has expired or is invalid. Please sign in again."
              );

              break;

            case 403:

              this.error.set(
                "Only an authorized administrator can create a borrower."
              );

              break;

            case 404:

              this.error.set(
                "Borrower creation API not found. Check the backend endpoint."
              );

              break;

            case 409:

              this.error.set(
                "A borrower with these details may already exist."
              );

              break;

            case 500:

              this.error.set(
                "An internal server error occurred. Please try again."
              );

              break;

            default:

              this.error.set(errorText(err));

          }

        },

      });

  }

}
