import { Routes } from "@angular/router";
import { loginGuard } from "./core/guards/auth.guard";
import { borrowerRoutes } from "./features/borrower/borrower.routes";
import { lenderRoutes } from "./features/lender/lender.routes";
import { brokerRoutes } from "./features/broker/broker.routes";
import { adminRoutes } from "./features/admin/admin.routes";
import { csrRoutes } from "./features/csr/csr.routes";

export const routes: Routes = [
  { path: "", pathMatch: "full", redirectTo: "login" },
  {
    path: "login", canActivate: [loginGuard],
    loadComponent: () => import("./features/auth/login/login.component").then(m => m.LoginComponent),
  },
  {
    path: "forgot-password", canActivate: [loginGuard], data: { recovery: true },
    loadComponent: () => import("./features/auth/login/login.component").then(m => m.LoginComponent),
  },
  borrowerRoutes, lenderRoutes, brokerRoutes, adminRoutes, csrRoutes,
  { path: "**", redirectTo: "login" },
];
