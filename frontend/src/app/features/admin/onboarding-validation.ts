import { AbstractControl, ValidationErrors, ValidatorFn } from "@angular/forms";

/** Confirmation is client-side only; never send this field to the backend. */
export const accountsMatch: ValidatorFn = (group: AbstractControl): ValidationErrors | null =>
  group.get("accountNumber")?.value === group.get("confirmAccountNumber")?.value
    ? null : { accountMismatch: true };

/** Keep passwords within BCrypt's 72-byte input limit. */
export const bcryptLength: ValidatorFn = (control: AbstractControl): ValidationErrors | null =>
  new TextEncoder().encode(String(control.value ?? "")).length > 72
    ? { passwordBytes: true } : null;

export function onboardingError(err: { status?: number; error?: { message?: string; fieldErrors?: Record<string, string> } }): string {
  switch (err.status) {
    case 0: return "Unable to connect to the backend.";
    case 400: return "Invalid details. Check the required fields and formats.";
    case 401: return "Session expired. Sign in again.";
    case 403: return "Only an authorized administrator can create this account.";
    case 404: return "Creation API not found. Check the backend endpoint.";
    case 409: return "Conflict. Check whether this account already exists.";
    case 422: return /already exists/i.test(err.error?.message ?? "")
      ? "An account with this email already exists. Use a different email."
      : "The backend rejected this request. Check the entered details.";
    default: return "Creation failed. Check the server logs and try again.";
  }
}
