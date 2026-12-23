import { workspace, submissions, payout } from "../../core/routing/workspace.routes";

export const csrRoutes = workspace("CSR", [
    {
      path: "dashboard",
      loadComponent: () =>
        import("./csr-dashboard/csr-dashboard.component").then(
          (m) => m.CsrDashboardComponent,
        ),
    },
    submissions(),
    payout("broker"),
    payout("lender"),
  ]);
