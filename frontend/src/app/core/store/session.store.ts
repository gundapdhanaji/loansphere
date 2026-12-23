import { effect, inject } from '@angular/core';
import { patchState, signalStore, withHooks, withMethods, withState } from '@ngrx/signals';
import { map, tap } from 'rxjs';
import { AuthTokenResponse, ROLES, Session } from '../models/api.models';
import { AuthApiService } from '../services/auth-api.service';

// Never restore the legacy one-step login from localStorage.
const key = 'loan-servicing.verified.v1';

function valid(session: Session | null): session is Session {
  return !!session && typeof session.token === 'string' && !!session.token.trim()
    && Number.isSafeInteger(session.userid) && session.userid > 0
    && typeof session.email === 'string' && !!session.email.trim()
    && ROLES.includes(session.role)
    && Number.isFinite(session.expiresAt) && session.expiresAt > Date.now();
}

function read(): Session | null {
  try {
    const stored = JSON.parse(sessionStorage.getItem(key) ?? 'null');
    if (valid(stored)) return stored;
    sessionStorage.removeItem(key);
  } catch { /* Storage can be unavailable. Keep the active session in memory. */ }
  return null;
}

function verified(result: AuthTokenResponse, email: string): Session {
  // The payment screens use lowercase userid. Auth Service returns userId.
  const session: Session = {
    token: result?.token,
    userid: result?.userId,
    email: result?.email,
    role: result?.role,
    expiresAt: Date.now() + result?.expiresIn * 1000
  };
  if (!Number.isFinite(result?.expiresIn) || !valid(session)
      || session.email.trim().toLowerCase() !== email.trim().toLowerCase()) {
    throw new Error('Invalid verification response');
  }
  return session;
}

export const SessionStore = signalStore(
  { providedIn: 'root' },
  withState({ session: read() }),
  withMethods((store, api = inject(AuthApiService)) => ({
    requestLoginOtp(email: string, password: string) {
      return api.requestLoginOtp(email, password);
    },
    verifyLoginOtp(email: string, otp: string) {
      return api.verifyLoginOtp(email, otp).pipe(
        map(result => verified(result, email)),
        tap(session => {
          try { sessionStorage.setItem(key, JSON.stringify(session)); } catch { /* memory only */ }
          patchState(store, { session });
        })
      );
    },
    logout(expectedToken?: string) {
      if (expectedToken && expectedToken !== store.session()?.token) return;
      try { sessionStorage.removeItem(key); } catch { /* memory only */ }
      patchState(store, { session: null });
    }
  })),
  withHooks({
    onInit(store) {
      // Auth Service currently supplies a fixed expiry, without /me or /activity.
      effect(onCleanup => {
        const session = store.session();
        if (!session) return;
        const expire = () => {
          if (Date.now() >= session.expiresAt) store.logout(session.token);
        };
        const timeout = window.setTimeout(expire, Math.max(0, session.expiresAt - Date.now()) + 1);
        document.addEventListener('visibilitychange', expire);
        onCleanup(() => {
          clearTimeout(timeout);
          document.removeEventListener('visibilitychange', expire);
        });
      });
    }
  })
);
