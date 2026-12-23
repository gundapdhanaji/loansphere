import { Role } from "../core/models/api.models";
export interface NavItem {
  label: string;
  path: string;
}
const base: NavItem[] = [
  { label: "Dashboard", path: "dashboard" },
  { label: "Loans", path: "loans" },
  { label: "Reports", path: "reports" },
];
const submissions: NavItem = { label: "Submissions", path: "submissions" };
const broker: NavItem = { label: "Broker payouts", path: "broker-payouts" };
const lender: NavItem = { label: "Lender payouts", path: "lender-payouts" };
export const NAVIGATION: Record<Role, NavItem[]> = {
  BORROWER: [...base.slice(0, 2), { label: "Bank Accounts", path: "bank-accounts" }, ...base.slice(2)],
  LENDER: [...base, lender],
  BROKER: [
    ...base,
    { label: "Submit loan", path: "submit-loan" },
    submissions,
    broker,
  ],
  ADMIN: [
    ...base,
    { label: "Create CSR", path: "create-csr" },
    { label: "Create Borrower", path: "create-borrower" },
    { label: "Create Lender", path: "create-lender" },
    { label: "Create Broker", path: "create-broker" },
    submissions,
    broker,
    lender,
    { label: "Email records", path: "email-records" },
    { label: "Local jobs", path: "local-jobs" },
  ],
  CSR: [...base, submissions, broker, lender, {label:"Email records",path:"email-records"}],
};
export interface NavGroup {
  label: string;
  icon: string;
  children: NavItem[];
}

export type SidebarItem = NavItem | NavGroup;

const group = (
  label: string,
  icon: string,
  children: NavItem[]
): NavGroup => ({
  label,
  icon,
  children,
});

export const GROUPED_NAVIGATION: Record<Role, SidebarItem[]> = {
  ADMIN: [
    base[0],
    base[1],
    submissions,

    group("User Management", "users", [
      { label: "Create CSR", path: "create-csr" },
      { label: "Create Borrower", path: "create-borrower" },
      { label: "Create Lender", path: "create-lender" },
      { label: "Create Broker", path: "create-broker" },
    ]),

    group("Payouts", "payments", [
      broker,
      lender,
    ]),

    base[2],

    group("Administration", "settings", [
      { label: "Email records", path: "email-records" },
      { label: "Local jobs", path: "local-jobs" },
    ]),
  ],

  CSR: [
    base[0],
    base[1],
    submissions,

    group("Payouts", "payments", [
      broker,
      lender,
    ]),

    base[2],
    { label: "Email records", path: "email-records" },
  ],

  BORROWER: NAVIGATION.BORROWER,

  LENDER: NAVIGATION.LENDER,

  BROKER: NAVIGATION.BROKER,
};