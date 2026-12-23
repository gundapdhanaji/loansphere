import { inject } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { SessionStore } from '../store/session.store';
import { API_BASE_URL } from '../services/api.config';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  // Login and verification are relative URLs, outside the lending API.
  if (!request.url.startsWith(API_BASE_URL + '/')) return next(request);
  const store = inject(SessionStore);
  const session = store.session();
  if (!session) return next(request);
  if (session.expiresAt <= Date.now()) {
    store.logout(session.token);
    return next(request);
  }
  // A portfolio 401 from the separate monolith is not an Auth Service logout.
  return next(request.clone({ setHeaders: { Authorization: 'Bearer ' + session.token } }));
};
