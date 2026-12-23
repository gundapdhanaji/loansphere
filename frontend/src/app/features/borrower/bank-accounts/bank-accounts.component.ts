import { Component, DestroyRef, OnInit, inject, signal } from "@angular/core";
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidatorFn, Validators } from "@angular/forms";
import { takeUntilDestroyed } from "@angular/core/rxjs-interop";
import { finalize } from "rxjs";
import { AccountType, AddBankAccountRequest, Bank } from "../../../core/models/api.models";
import { PortalStore } from "../../../core/store/portal.store";
import { SessionStore } from "../../../core/store/session.store";
import { BorrowerApiService } from "../borrower-api.service";

const nonBlank: ValidatorFn = (control: AbstractControl) =>
  typeof control.value === "string" && control.value.trim().length > 0 ? null : { required: true };

const matchingAccountNumbers: ValidatorFn = (group: AbstractControl) =>
  group.get("accountNumber")?.value === group.get("confirmAccountNumber")?.value
    ? null : { accountMismatch: true };

@Component({
  selector: "app-bank-accounts",
  imports: [ReactiveFormsModule],
  templateUrl: "./bank-accounts.component.html",
  styleUrl: "./bank-accounts.component.css",
})
export class BankAccountsComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(BorrowerApiService);
  private readonly destroy = inject(DestroyRef);
  private readonly store = inject(PortalStore);
  private readonly session = inject(SessionStore);
  readonly accounts = signal<Bank[]>([]);
  readonly busy = signal(false);
  readonly loaded = signal(false);
  readonly error = signal("");
  readonly success = signal("");
  readonly formOpen = signal(false);
  readonly removal = signal<Bank | null>(null);

  readonly form = this.fb.nonNullable.group({
    bankName: ["", [nonBlank, Validators.maxLength(100)]],
    accountHolderName: ["", [nonBlank, Validators.maxLength(150)]],
    routingNumber: ["", [Validators.required, Validators.pattern(/^\d{9}$/)]],
    accountNumber: ["", [Validators.required, Validators.pattern(/^\d{4,17}$/)]],
    confirmAccountNumber: ["", [Validators.required, Validators.pattern(/^\d{4,17}$/)]],
    accountType: this.fb.nonNullable.control<AccountType>("CHECKING", [Validators.required, Validators.pattern(/^(CHECKING|SAVINGS)$/)]),
  }, { validators: matchingAccountNumbers });

  ngOnInit(): void { this.refresh(); }

  invalid(name: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[name];
    return control.invalid && (control.touched || control.dirty);
  }

  private currentToken(): string | undefined {
    const session = this.session.session();
    return session?.role === "BORROWER" ? session.token : undefined;
  }

  private refreshPortfolio(token: string): void {
    if (this.currentToken() === token) void this.store.load("BORROWER");
  }

  // Avoid echoing server validation messages that may contain financial data.
  private failure(error: unknown): string {
    const status = (error as { status?: number })?.status;
    switch (status) {
      case 0: return "Could not reach the server. Refresh the list before retrying.";
      case 400: return "Bank account details were rejected. Check the required fields and formats.";
      case 401: return "Session expired. Sign in again.";
      case 403: return "You are not authorized to manage this bank account.";
      case 404: return "Account or borrower profile not found. Refresh the list.";
      case 409: return "The request conflicts with existing data. Refresh the list before retrying.";
      default: return "Bank account request failed. Refresh the list before retrying.";
    }
  }

  refresh(): void {
    const token = this.currentToken();
    if (this.busy() || !token) return;
    this.error.set("");
    this.success.set("");
    this.removal.set(null);
    this.busy.set(true);
    this.api.getBankAccounts().pipe(
      takeUntilDestroyed(this.destroy), finalize(() => this.busy.set(false)),
    ).subscribe({
      next: accounts => {
        if (this.currentToken() !== token) return;
        this.accounts.set(accounts);
        this.loaded.set(true);
        this.refreshPortfolio(token);
      },
      error: error => {
        if (this.currentToken() !== token) return;
        this.loaded.set(false);
        this.accounts.set([]);
        this.error.set(this.failure(error));
      },
    });
  }

  openForm(): void {
    if (this.busy() || !this.loaded()) return;
    this.form.reset();
    this.formOpen.set(true);
    this.removal.set(null);
    this.error.set("");
    this.success.set("");
  }

  cancelForm(): void {
    if (this.busy()) return;
    this.form.reset();
    this.formOpen.set(false);
  }

  submit(): void {
    const token = this.currentToken();
    if (this.busy() || !this.loaded() || !this.formOpen() || !token) return;
    this.error.set("");
    this.success.set("");
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    const value = this.form.getRawValue();
    // Confirmation is UI-only; never send it to the API.
    const body: AddBankAccountRequest = {
      bankName: value.bankName.trim(),
      accountHolderName: value.accountHolderName.trim(),
      routingNumber: value.routingNumber,
      accountNumber: value.accountNumber,
      accountType: value.accountType,
    };
    this.busy.set(true);
    this.api.addBankAccount(body).pipe(
      takeUntilDestroyed(this.destroy), finalize(() => this.busy.set(false)),
    ).subscribe({
      next: account => {
        if (this.currentToken() !== token) return;
        this.accounts.update(accounts => [...accounts.filter(a => a.id !== account.id), account]);
        this.form.reset();
        this.formOpen.set(false);
        this.success.set("Bank account added successfully.");
        this.refreshPortfolio(token);
      },
      error: error => {
        if (this.currentToken() !== token) return;
        this.error.set(this.failure(error));
        this.form.controls.accountNumber.reset();
        this.form.controls.confirmAccountNumber.reset();
        // The server may have committed before a network/server failure.
        if (!([400, 401, 403, 404, 409].includes((error as {status?: number})?.status ?? -1))) {
          this.loaded.set(false);
          this.accounts.set([]);
        }
      },
    });
  }

  askRemove(account: Bank): void {
    if (this.busy() || !this.loaded()) return;
    this.removal.set(account);
    this.form.reset();
    this.formOpen.set(false);
    this.error.set("");
    this.success.set("");
  }

  cancelRemoval(): void { if (!this.busy()) this.removal.set(null); }

  remove(): void {
    const account = this.removal();
    const token = this.currentToken();
    if (!account || !token || this.busy() || !this.loaded()) return;
    this.busy.set(true);
    this.error.set("");
    this.success.set("");
    this.api.removeBankAccount(account.id).pipe(
      takeUntilDestroyed(this.destroy), finalize(() => this.busy.set(false)),
    ).subscribe({
      next: () => {
        if (this.currentToken() !== token) return;
        this.accounts.update(accounts => accounts.filter(a => a.id !== account.id));
        this.removal.set(null);
        this.success.set("Bank account removed. Previous payments are retained.");
        this.refreshPortfolio(token);
      },
      error: error => {
        if (this.currentToken() !== token) return;
        this.error.set(this.failure(error));
        this.removal.set(null);
        this.loaded.set(false);
        this.accounts.set([]);
      },
    });
  }
}
