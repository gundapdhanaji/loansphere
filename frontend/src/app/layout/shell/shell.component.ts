
import {
  Component,
  inject,
  OnInit,
  OnDestroy,
  signal,
  computed,
  effect,
} from "@angular/core";

import {
  Router,
  RouterLink,
  RouterLinkActive,
  RouterOutlet,
  NavigationEnd,
} from "@angular/router";

import { toSignal } from "@angular/core/rxjs-interop";
import { filter, map } from "rxjs";

import { SessionStore } from "../../core/store/session.store";
import { PortalStore } from "../../core/store/portal.store";
import { ActionService } from "../../core/services/action.service";
import { PaymentAttemptService } from "../../core/services/payment-attempt.service";

import {
  GROUPED_NAVIGATION,
  SidebarItem,
  NavGroup,
} from "../navigation";

@Component({
  selector: "app-shell",
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: "./shell.component.html",
  styleUrl: "./shell.component.css",
})
export class ShellComponent implements OnInit, OnDestroy {

  // ==========================================
  // DEPENDENCY INJECTION
  // ==========================================

  readonly session = inject(SessionStore);
  readonly store = inject(PortalStore);
  readonly action = inject(ActionService);

  private readonly router = inject(Router);
  private readonly attempts = inject(PaymentAttemptService);

  // ==========================================
  // SESSION MANAGEMENT
  // ==========================================

  constructor() {
    effect(() => {
      if (this.session.session()) return;

      this.store.reset();
      this.attempts.clear();
      this.action.clear();

      void this.router.navigateByUrl("/login", {
        replaceUrl: true,
      });
    });
  }

  // ==========================================
  // CURRENT ROUTE TRACKING
  // ==========================================

  readonly currentUrl = toSignal(
    this.router.events.pipe(
      filter(
        (event): event is NavigationEnd =>
          event instanceof NavigationEnd
      ),
      map((event) => event.urlAfterRedirects)
    ),
    {
      initialValue: this.router.url,
    }
  );

  // Show portfolio heading only on dashboard

  readonly isDashboard = computed(() => {
    const url = this.currentUrl()
      .split(/[?#]/)[0]
      .replace(/\/+$/, "");

    return url === `${this.prefix}/dashboard`;
  });

  // ==========================================
  // SIDEBAR CONFIGURATION - UPDATED
  // ==========================================

  readonly minSidebarWidth = 200;
  readonly maxSidebarWidth = 420;
  readonly defaultSidebarWidth = 235;

  private readonly widthKey =
    "loan-servicing.sidebar-width.v2";

  readonly sidebarWidth = signal(this.loadSidebarWidth());
  readonly mobileMenuOpen = signal(false);
  readonly resizing = signal(false);

  // NEW: Track the currently expanded dropdown

  readonly expandedGroup = signal<string | null>(null);

  // ==========================================
  // DROPDOWN MENU MANAGEMENT - NEW
  // ==========================================

  toggleGroup(label: string): void {
    this.expandedGroup.update(current =>
      current === label ? null : label
    );
  }

  // Identify whether navigation item is a group
  // or a normal navigation link

  isGroup(item: SidebarItem): item is NavGroup {
    return "children" in item;
  }

  // Highlight parent menu when a child route is active

  isGroupActive(group: NavGroup): boolean {

    const url = this.currentUrl()
      .split(/[?#]/)[0]
      .replace(/\/+$/, "");

    return group.children.some(child => {

      const path = `${this.prefix}/${child.path}`;

      return url === path || url.startsWith(path + "/");

    });
  }

  // ==========================================
  // SIDEBAR MENU ICONS - NEW
  // ==========================================

  getMenuIcon(path: string): string {

    const icons: Record<string, string> = {

      dashboard: "▦",
      loans: "▤",
      reports: "▥",
      submissions: "☷",

      "bank-accounts": "▣",
      "submit-loan": "+",

      "broker-payouts": "$",
      "lender-payouts": "$",

      "email-records": "✉",
      "local-jobs": "⚙",

      "create-csr": "+",
      "create-borrower": "+",
      "create-lender": "+",
      "create-broker": "+",

      users: "♙",
      payments: "$",
      settings: "⚙",

    };

    return icons[path] || "•";
  }

  // ==========================================
  // SIDEBAR RESIZING
  // ==========================================

  private drag: {
    id: number;
    startX: number;
    startWidth: number;
  } | null = null;

  private clampWidth(value: number): number {

    return Math.min(
      this.maxSidebarWidth,
      Math.max(
        this.minSidebarWidth,
        Math.round(value)
      )
    );

  }

  private loadSidebarWidth(): number {

    try {

      const saved = localStorage.getItem(this.widthKey);
      const value = saved === null ? NaN : Number(saved);

      if (Number.isFinite(value)) {
        return this.clampWidth(value);
      }

    } catch {
      /* Storage may be blocked. */
    }

    return this.defaultSidebarWidth;
  }

  private saveSidebarWidth(): void {

    try {

      localStorage.setItem(
        this.widthKey,
        String(this.sidebarWidth())
      );

    } catch {
      /* Resizing still works without storage. */
    }

  }

  startResize(event: PointerEvent): void {

    if (
      event.button !== 0 ||
      !event.isPrimary ||
      this.drag
    ) {
      return;
    }

    const handle = event.currentTarget as HTMLElement;

    handle.setPointerCapture(event.pointerId);

    this.drag = {
      id: event.pointerId,
      startX: event.clientX,
      startWidth: this.sidebarWidth(),
    };

    this.resizing.set(true);

    event.preventDefault();

    handle.focus({ preventScroll: true });
  }

  moveResize(event: PointerEvent): void {

    const drag = this.drag;

    if (!drag || drag.id !== event.pointerId) {
      return;
    }

    this.sidebarWidth.set(
      this.clampWidth(
        drag.startWidth +
        event.clientX -
        drag.startX
      )
    );

  }

  endResize(event: PointerEvent): void {

    if (this.drag?.id !== event.pointerId) {
      return;
    }

    this.drag = null;

    this.resizing.set(false);

    this.saveSidebarWidth();

  }

  resizeWithKeyboard(event: KeyboardEvent): void {

    const step = event.shiftKey ? 40 : 10;

    let width: number;

    switch (event.key) {

      case "ArrowLeft":
        width = this.sidebarWidth() - step;
        break;

      case "ArrowRight":
        width = this.sidebarWidth() + step;
        break;

      case "Home":
        width = this.minSidebarWidth;
        break;

      case "End":
        width = this.maxSidebarWidth;
        break;

      default:
        return;

    }

    event.preventDefault();

    this.sidebarWidth.set(this.clampWidth(width));

    this.saveSidebarWidth();

  }

  resetSidebarWidth(): void {

    this.sidebarWidth.set(this.defaultSidebarWidth);

    this.saveSidebarWidth();

  }

  // ==========================================
  // NAVIGATION MANAGEMENT - UPDATED
  // ==========================================

  onNavigate(): void {

    // Close mobile menu after navigation
    this.mobileMenuOpen.set(false);

    // Close expanded dropdown after navigation
    this.expandedGroup.set(null);

    // Clear previous action messages
    this.action.clear();

  }

  // Get logged-in user role

  get role() {
    return this.session.session()?.role;
  }

  // UPDATED: Get role-specific grouped navigation

  get nav(): SidebarItem[] {

    return this.role
      ? GROUPED_NAVIGATION[this.role]
      : [];

  }

  // Get role-specific route prefix

  get prefix() {
    return "/" + (this.role || "").toLowerCase();
  }

  // ==========================================
  // ANGULAR LIFECYCLE HOOKS
  // ==========================================

  ngOnInit(): void {
    void this.reload();
  }

  ngOnDestroy(): void {
    this.store.reset();
  }

  // ==========================================
  // PORTFOLIO MANAGEMENT
  // ==========================================

  async reload(): Promise<void> {

    const role = this.role;

    if (role) {
      await this.store.load(role);
    }

  }

  // ==========================================
  // LOGOUT
  // ==========================================

  logout(): void {

    if (!this.action.busy()) {
      this.session.logout();
    }

  }

}
