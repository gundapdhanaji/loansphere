export const ROLES = ["ADMIN", "CSR", "BROKER", "LENDER", "BORROWER"] as const;
export type Role = (typeof ROLES)[number];

export interface AuthTokenResponse {
  token: string;
  userId: number;
  email: string;
  role: Role;
  expiresIn: number;
}

export interface Session {
  token: string;
  userid: number;
  expiresAt: number;
  email: string;
  role: Role;
}
export interface Loan {
  id: number;
  loanNumber: string;
  borrowerId: number;
  principalBalance: number;
  monthlyPiPayment: number;
  unpaidCharges: number;
  nextDueDate: string | null;
  status: string;
  daysPastDue: number;
  brokerTerms: {
    brokerId: number | null;
    skimPercent: number;
    lateFeePercent: number;
    lenderLateFeePercent: number;
  };
}
export interface Payout {
  id: number;
  loanId: number;
  paymentId: number;
  totalAmount: number;
  status: string;
  skimAmount?: number;
  lateFeeAmount?: number;
  principalAmount?: number;
  interestAmount?: number;
}
export interface Submission {
  id: number;
  brokerId: number;
  status: string;
  loanId: number | null;
  reviewNote: string | null;
  request: unknown;
}
export type AccountType = "CHECKING" | "SAVINGS";
export interface Bank {
  id: number;
  bankName: string;
  accountHolderName: string;
  routingNumber: string;
  accountNumberMasked: string;
  accountType: AccountType;
}
export interface AddBankAccountRequest {
  bankName: string;
  accountHolderName: string;
  routingNumber: string;
  accountNumber: string;
  accountType: AccountType;
}
export interface Due {
  totalDue: number;
  unpaidCharges: number;
  interest: number;
  principal: number;
  reserve: number;
  impound: number;
  payoffAmount: number;
}
export interface Payment {
  id: number;
  amount: number;
  status: string;
  paymentDate: string;
  principalPaid: number;
  interestPaid: number;
  chargesPaid: number;
  extraPrincipalPaid: number;
}

export interface FundingRequest {
  lenderId: number;
  fundedAmount: number;
  lenderRate: number;
}
export interface PropertyRequest {
  street: string; city: string; state: string; zipCode: string;
  propertyType: string; occupancy: string; appraisedValue: number;
  floodZone: string; legalDescription: string; primary: boolean;
  appraisalDate: string | null; recordingNumber: string; recordingDate: string | null;
  recordingJurisdiction: string; mortgageDocumentReference: string;
}
export interface InsuranceRequest {
  companyName: string; policyNumber: string; coverageAmount: number;
  expirationDate: string | null; agentName: string; agentPhone: string; agentEmail: string;
}
export interface LoanSubmissionRequest {
  loan: {
    borrowerId: number;
    loanNumber: string;
    originalBalance: number;
    noteRate: number;
    termMonths: number;
    monthlyPiPayment: number;
    graceDays: number;
    lateChargePercent: number;
    lateChargeMinimum: number;
    reservePayment: number;
    impoundPayment: number;
    closingDate: string;
    firstPaymentDate: string;
    category: "RESIDENTIAL" | "COMMERCIAL" | "CONSTRUCTION" | "LAND";
    purpose: "PURCHASE" | "REFINANCE" | "CONSTRUCTION" | "CASH_OUT";
    lienPriority: number;
    fundings: FundingRequest[];
    properties: PropertyRequest[];
    insurances: InsuranceRequest[];
  };
  skimPercent: number;
  lateFeePercent: number;
  lenderLateFeePercent: number;
}
export interface MakePaymentRequest {
  loanId: number;
  bankAccountId: number;
  amount: number;
}
export type LocalJob =
  | "clock/advance"
  | "clock/reset"
  | "jobs/late-charges"
  | "jobs/defaults"
  | "jobs/ach-returns"
  | "jobs/disbursements"
  | "jobs/run-all";

export interface DailyRun {
  today: string;
  paymentsReturned: number;
  lateFeesAdded: number;
  loansDefaulted: number;
  lendersPaid: number;
  brokersPaid: number;
}
export interface SimulationClock {
  today: string;
  offsetDays: number;
  retryRequired: boolean;
  history: DailyRun[];
}
export interface LoanDay {
  loanId: number;
  loanNumber: string;
  loanStatus: string;
  nextDueDate: string | null;
  graceEnds: string | null;
  lastPaymentDate: string | null;
  daysPastDue: number;
  graceDaysRemaining: number;
  paymentState:
    | "UPCOMING"
    | "DUE_TODAY"
    | "IN_GRACE"
    | "GRACE_EXPIRED"
    | "PAID_OFF"
    | "NO_DUE_DATE";
  principalBalance: number;
  monthlyPi: number;
  totalDue: number;
  assessedLateFeesOutstanding: number;
  allAssessedChargesOutstanding: number;
  pendingLateFee: number;
}
export interface ServicingDay {
  clock: SimulationClock;
  loans: LoanDay[];
}

export interface CreateBorrowerRequest {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  phone: string;
  street: string;
  city: string;
  state: string;
  zipCode: string;
  tinType: "SSN" | "EIN";
  taxId: string;
  sendLateNotices: boolean;
  sendPaymentReceipts: boolean;
}

export interface CreateBorrowerResponse {
  id: number;
  email: string;
  role: "BORROWER";
  message: string;
}

/** Admin onboarding contracts; match CreateLenderRequest/CreateBrokerRequest in Java. */
export interface CreateBrokerRequest {
  name: string;
  email: string;
  password: string;
  phone: string;
  routingNumber: string;
  accountNumber: string;
}
export interface CreateLenderRequest extends CreateBrokerRequest {
  taxId: string;
}
export interface BrokerProfile {
  id: number;
  userId: number;
  name: string;
  email: string;
  phone: string | null;
  maskedAccountNumber: string;
}
export interface LenderProfile {
  id: number;
  userId: number;
  name: string;
  email: string;
  phone: string | null;
  taxIdMasked: string;
  routingNumber: string;
  accountNumberMasked: string;
  createdAt: string;
}
