import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { SessionStore } from '../store/session.store';
import { Role } from '../models/api.models';
export const roleHome = (role: Role) => `/${role.toLowerCase()}/dashboard`;
export const roleGuard: CanActivateFn = route => {
  const session = inject(SessionStore).session();
  const router = inject(Router);
  if (!session) return router.parseUrl('/login');
  const expected = route.data['role'] as Role;
  return session.role === expected ? true : router.parseUrl(roleHome(session.role));
};
export const loginGuard: CanActivateFn = () => {
  const session = inject(SessionStore).session();
  return session ? inject(Router).parseUrl(roleHome(session.role)) : true;
};
