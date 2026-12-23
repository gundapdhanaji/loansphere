import { Component, inject, OnInit, signal } from "@angular/core";
import { CurrencyPipe, DecimalPipe } from "@angular/common";
import { FormsModule } from "@angular/forms";
import { Router } from "@angular/router";
import { firstValueFrom } from "rxjs";
import { BrokerApiService, PartyOption } from "../broker-api.service";
import { ActionService } from "../../../core/services/action.service";
import { PortalStore } from "../../../core/store/portal.store";
import { errorText } from "../../../core/utils/error-text";
import { LoanSubmissionRequest } from "../../../core/models/api.models";
@Component({
  selector: "app-submit-loan",
  imports: [FormsModule, CurrencyPipe, DecimalPipe],
  templateUrl: "./submit-loan.component.html",
})
export class SubmitLoanComponent implements OnInit {
  private readonly api = inject(BrokerApiService);
  private readonly router = inject(Router);
  private readonly store = inject(PortalStore);
  readonly action = inject(ActionService);
  submission = {
    borrowerId: null as number | null,
    originalBalance: 100000,
    noteRate: 12,
    termMonths: 120,
    monthlyPiPayment: 0,
    graceDays: 10,
    lateChargePercent: 5,
    lateChargeMinimum: 25,
    reservePayment: 0,
    impoundPayment: 0,
    closingDate: "",
    firstPaymentDate: "",
    lenderId: null as number | null,
    lenderRate: 10,
    secondLenderId: null as number | null,
    secondLenderAmount: 0,
    secondLenderRate: 10,
    skimPercent: 100,
    lateFeePercent: 0,
    lenderLateFeePercent: 0,
  };
  category: LoanSubmissionRequest["loan"]["category"] = "RESIDENTIAL";
  purpose: LoanSubmissionRequest["loan"]["purpose"] = "PURCHASE";
  lienPriority = 1;
  property = { street:"", city:"", state:"", zipCode:"", propertyType:"Single Family", occupancy:"Owner Occupied",
    appraisedValue: 0, floodZone:"", legalDescription:"", appraisalDate:"", recordingNumber:"", recordingDate:"",
    recordingJurisdiction:"", mortgageDocumentReference:"" };
  includeInsurance = false;
  insurance = {companyName:"",policyNumber:"",coverageAmount:0,expirationDate:"",agentName:"",agentPhone:"",agentEmail:""};
  readonly borrowers = signal<PartyOption[]>([]);
  readonly lenders = signal<PartyOption[]>([]);
  readonly optionsLoading = signal(false);
  readonly optionsError = signal("");
  readonly optionsReady = signal(false);

  ngOnInit() { void this.loadOptions(); }

  async loadOptions() {
    if (this.optionsLoading() || this.action.busy()) return;
    this.optionsLoading.set(true);
    this.optionsReady.set(false);
    this.optionsError.set("");
    try {
      const options = await firstValueFrom(this.api.submissionOptions());
      this.borrowers.set(options.borrowers);
      this.lenders.set(options.lenders);
      if (!options.borrowers.some(b => b.id === this.submission.borrowerId)) this.submission.borrowerId = null;
      if (!options.lenders.some(l => l.id === this.submission.lenderId)) this.submission.lenderId = null;
      if (!options.lenders.some(l => l.id === this.submission.secondLenderId)) this.selectSecondLender(null);
      this.optionsReady.set(true);
    } catch (e) {
      this.optionsError.set(errorText(e));
    } finally {
      this.optionsLoading.set(false);
    }
  }

  selectFirstLender(id: number | null) {
    this.submission.lenderId = id;
    if (id !== null && id === this.submission.secondLenderId) this.selectSecondLender(null);
  }

  selectSecondLender(id: number | null) {
    this.submission.secondLenderId = id;
    if (id === null) this.submission.secondLenderAmount = 0;
  }

  get secondLenders() { return this.lenders().filter(l => l.id !== this.submission.lenderId); }
  get firstLenders() { return this.lenders().filter(l => l.id !== this.submission.secondLenderId); }
  get firstLenderAmount() {
    return (Math.round((this.submission.originalBalance || 0) * 100) - Math.round((this.submission.secondLenderAmount || 0) * 100)) / 100;
  }
  get secondLenderShare() {
    return this.submission.originalBalance > 0 ? (this.submission.secondLenderAmount || 0) / this.submission.originalBalance * 100 : 0;
  }
  get firstLenderShare() { return this.submission.originalBalance > 0 ? 100 - this.secondLenderShare : 0; }
  get selectionError(): string {
    const s = this.submission;
    if (!this.optionsReady()) return "Borrower and lender lists must load first.";
    if (!this.borrowers().some(b => b.id === s.borrowerId)) return "Select a borrower.";
    if (!this.lenders().some(l => l.id === s.lenderId)) return "Select Lender A.";
    if (!Number.isFinite(s.originalBalance) || s.originalBalance < 1000) return "Enter a valid original loan balance.";
    if (!Number.isFinite(s.noteRate) || s.noteRate < 0) return "Enter a valid note rate.";
    if (!Number.isFinite(s.lenderRate) || s.lenderRate < 0 || s.lenderRate > s.noteRate) return "Lender A rate must be between 0 and the note rate.";
    if (s.secondLenderId !== null) {
      if (s.secondLenderId === s.lenderId || !this.lenders().some(l => l.id === s.secondLenderId)) return "Select a different Lender B.";
      if (!Number.isFinite(s.secondLenderAmount) || Math.round(s.secondLenderAmount * 100) <= 0 || this.firstLenderAmount <= 0) return "Lender B funding must be positive and less than the loan balance.";
      if (!Number.isFinite(s.secondLenderRate) || s.secondLenderRate < 0 || s.secondLenderRate > s.noteRate) return "Lender B rate must be between 0 and the note rate.";
    } else if (s.secondLenderAmount !== 0) return "Select Lender B or set its funding to zero.";
    return "";
  }

  async submit() {
    const s = this.submission;
    await this.action.run(async () => {
      if (this.selectionError) throw new Error(this.selectionError);
      const borrowerId = s.borrowerId;
      const lenderId = s.lenderId;
      if (borrowerId === null || lenderId === null) throw new Error("Select borrower and lender.");
      if (s.lateFeePercent !== 0 || s.lenderLateFeePercent !== 0)
        throw new Error("All late fees belong to the servicer.");
      const fundings = [
        { lenderId, fundedAmount: this.firstLenderAmount, lenderRate: s.lenderRate },
        ...(s.secondLenderId !== null ? [{
          lenderId: s.secondLenderId,
          fundedAmount: Math.round(s.secondLenderAmount * 100) / 100,
          lenderRate: s.secondLenderRate,
        }] : []),
      ];
      const {
        originalBalance,
        noteRate,
        termMonths,
        monthlyPiPayment,
        graceDays,
        lateChargePercent,
        lateChargeMinimum,
        reservePayment,
        impoundPayment,
        closingDate,
        firstPaymentDate,
        skimPercent,
        lateFeePercent,
        lenderLateFeePercent,
      } = s;
      const body: LoanSubmissionRequest = {
        loan: {
          borrowerId,
          loanNumber: "", // backend assigns the number when Admin boards the submission
          originalBalance,
          noteRate,
          termMonths,
          monthlyPiPayment,
          graceDays,
          lateChargePercent,
          lateChargeMinimum,
          reservePayment,
          impoundPayment,
          closingDate,
          firstPaymentDate,
          category: this.category,
          purpose: this.purpose,
          lienPriority: this.lienPriority,
          fundings,
          properties: [{...this.property, primary:true, appraisalDate:this.property.appraisalDate || null,
            recordingDate:this.property.recordingDate || null}],
          insurances: this.includeInsurance ? [{...this.insurance, expirationDate:this.insurance.expirationDate || null}] : [],
        },
        skimPercent,
        lateFeePercent,
        lenderLateFeePercent,
      };
      await firstValueFrom(this.api.submitLoan(body));
      await this.store.load("BROKER");
      await this.router.navigateByUrl("/broker/submissions");
      this.action.notice.set(
        "Submitted. Admin approval is required before boarding.",
      );
    });
  }
}
