import { workspace } from "../../core/routing/workspace.routes";

export const borrowerRoutes = workspace("BORROWER", [
    {
      path: "dashboard",
      loadComponent: () =>
        import("./borrower-dashboard/borrower-dashboard.component").then(
          (m) => m.BorrowerDashboardComponent,
        ),
    },
    {
      path: "bank-accounts",
      loadComponent: () =>
        import("./bank-accounts/bank-accounts.component").then(
          (m) => m.BankAccountsComponent,
        ),
    },
  ]);
