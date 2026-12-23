import { LocalJob } from "../models/api.models";

// Change this one URL when moving from the monolith to an API gateway.
export const API_BASE_URL = "http://localhost:8080/api/v1";
export const API_ENDPOINTS = {
  createCsr: "/admin/users/csr",
  createBorrower: "/admin/borrowers",
  createLender: "/lenders",
  createBroker: "/brokers",login: "/api/v1/auth/login",
  verifyOtp: "/api/v1/auth/verify-otp",
  loans: "/loans",
  loan: (id: number) => `/loans/${id}`,
  amountDue: (id: number) => `/loans/${id}/amount-due`,
  banks: "/borrowers/me/bank-accounts",
  bank: (id: number) => `/borrowers/me/bank-accounts/${id}`,
  payments: "/payments",
  brokerPayouts: "/broker-disbursements",
  lenderPayouts: "/disbursements",
  submissions: "/loan-submissions",
  review: (id: number, action: "board" | "reject") =>
    `/loan-submissions/${id}/${action}`,
  servicingDay: "/dev/servicing-day",
  nextDay: "/dev/clock/next-day",
  localJob: (job: LocalJob) => `/dev/${job}`,

} as const;
