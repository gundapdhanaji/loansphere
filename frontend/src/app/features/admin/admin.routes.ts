import { workspace, payout } from "../../core/routing/workspace.routes";

export const adminRoutes = workspace("ADMIN", [
  {
    path: "dashboard",
    loadComponent: () =>
      import("./admin-dashboard/admin-dashboard.component").then(
        (m) => m.AdminDashboardComponent,
      ),
  },
  {
    path: "submissions",
    loadComponent: () =>
      import("./review-submissions/review-submissions.component").then(
        (m) => m.ReviewSubmissionsComponent,
      ),
  },
  {
    path: "local-jobs",
    loadComponent: () =>
      import("./local-jobs/local-jobs.component").then(
        (m) => m.LocalJobsComponent,
      ),
  },
  {
    path: "create-csr",
    loadComponent: () =>
      import("./create-csr/create-csr.component").then(
        (m) => m.CreateCsrComponent,
      ),
  },
  {
    path: "create-borrower",
    loadComponent: () =>
      import("./create-borrower/create-borrower.component").then(
        (m) => m.CreateBorrowerComponent,
      ),
  },
  {
    path: "create-lender",
    loadComponent: () =>
      import("./create-lender/create-lender.component").then(
        (m) => m.CreateLenderComponent,
      ),
  },
  {
    path: "create-broker",
    loadComponent: () =>
      import("./create-broker/create-broker.component").then(
        (m) => m.CreateBrokerComponent,
      ),
  },
  payout("broker"),
  payout("lender"),
]);
