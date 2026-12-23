import { workspace, payout } from "../../core/routing/workspace.routes";

export const lenderRoutes = workspace("LENDER", [
    {
      path: "dashboard",
      loadComponent: () =>
        import("./lender-dashboard/lender-dashboard.component").then(
          (m) => m.LenderDashboardComponent,
        ),
    },
    payout("lender"),
  ]);
