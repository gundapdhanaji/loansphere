import { workspace, submissions, payout } from "../../core/routing/workspace.routes";

export const brokerRoutes = workspace("BROKER", [
    {
      path: "dashboard",
      loadComponent: () =>
        import("./broker-dashboard/broker-dashboard.component").then(
          (m) => m.BrokerDashboardComponent,
        ),
    },
    {
      path: "submit-loan",
      loadComponent: () =>
        import("./submit-loan/submit-loan.component").then(
          (m) => m.SubmitLoanComponent,
        ),
    },
    submissions(),
    payout("broker"),
  ]);
