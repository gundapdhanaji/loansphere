import { Route, Routes } from "@angular/router";
import { Role } from "../models/api.models";
import { roleGuard } from "../guards/auth.guard";
import { ShellComponent } from "../../layout/shell/shell.component";

const commonLoanRoutes = (): Routes => [
  {
    path: "loans",
    loadComponent: () =>
      import("../../shared/loans/loan-list/loan-list.component").then(
        (m) => m.LoanListComponent,
      ),
  },
  {
    path: "loans/:id",
    loadComponent: () =>
      import("../../shared/loans/loan-detail/loan-detail.component").then(
        (m) => m.LoanDetailComponent,
      ),
  },
];
export const submissions = (): Route => ({
  path: "submissions",
  loadComponent: () =>
    import("../../shared/submissions/submission-list/submission-list.component").then(
      (m) => m.SubmissionListComponent,
    ),
});
export const payout = (kind: "broker" | "lender"): Route => ({
  path: `${kind}-payouts`,
  data: { kind },
  loadComponent: () =>
    import("../../shared/payouts/payout-list/payout-list.component").then(
      (m) => m.PayoutListComponent,
    ),
});
export function workspace(role: Role, children: Routes): Route {
  return {
    path: role.toLowerCase(),
    component: ShellComponent,
    canActivate: [roleGuard],
    data: { role },
    children: [
      { path: "", pathMatch: "full", redirectTo: "dashboard" },
      ...commonLoanRoutes(),
      {path:'reports',loadComponent:()=>import('../../shared/reports/loan-reports.component').then(m=>m.LoanReportsComponent)},
      ...((role==='ADMIN'||role==='CSR')?[{path:'email-records',loadComponent:()=>import('../../shared/reports/email-records.component').then(m=>m.EmailRecordsComponent)}]:[]),
      ...children,
      { path: "**", redirectTo: "dashboard" },
    ],
  };
}
