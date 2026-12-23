import {
  afterNextRender, Component, computed, DestroyRef, ElementRef, inject,
  Injector, signal, viewChild, viewChildren
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthApiService } from '../../../core/services/auth-api.service';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { firstValueFrom } from 'rxjs';
import { SessionStore } from '../../../core/store/session.store';
import { roleHome } from '../../../core/guards/auth.guard';

const blankCode = (): string[] => Array(6).fill('');

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.css',
})
export class LoginComponent {
  private readonly session = inject(SessionStore);
  private readonly auth = inject(AuthApiService);
  private readonly router = inject(Router);
  readonly recovery = inject(ActivatedRoute).snapshot.data['recovery'] === true;
  private readonly destroy = inject(DestroyRef);
  private readonly injector = inject(Injector);
  private readonly boxes = viewChildren<ElementRef<HTMLInputElement>>('box');
  private readonly emailField = viewChild<ElementRef<HTMLInputElement>>('emailField');
  private readonly passwordField = viewChild<ElementRef<HTMLInputElement>>('passwordField');
  private timer?: number;

  email = '';
  password = '';
  newPassword = '';
  confirmation = '';
  readonly passwordChanged = signal(false);
  readonly showPassword = signal(false);
  readonly pendingEmail = signal('');
  readonly busy = signal(false);
  readonly error = signal('');
  readonly digits = signal(blankCode());
  readonly complete = computed(() => /^[0-9]{6}$/.test(this.digits().join('')));
  readonly seconds = signal(0);
  readonly countdown = computed(() => {
    const remaining = this.seconds();
    return Math.floor(remaining / 60) + ':' + String(remaining % 60).padStart(2, '0');
  });

  constructor() {
    // Pass only a transient email and success flag. Keep credentials out of browser history.
    const info = this.router.currentNavigation()?.extras.info as
      { email?: string; passwordChanged?: boolean } | undefined;
    if (typeof info?.email === 'string') this.email = info.email;
    this.passwordChanged.set(!this.recovery && info?.passwordChanged === true);
    if (this.recovery || this.passwordChanged()) this.focusAfterRender();
    this.destroy.onDestroy(() => window.clearInterval(this.timer));
  }

  async requestCode() {
    const email = this.email.trim();
    if (this.busy() || this.pendingEmail() || !email || (!this.recovery && !this.password)) return;
    this.busy.set(true);
    this.passwordChanged.set(false);
    this.error.set('');
    const sentAt = Date.now();
    try {
      const request = this.recovery
        ? this.auth.forgotPassword(email)
        : this.session.requestLoginOtp(email, this.password);
      const result = await firstValueFrom(request.pipe(takeUntilDestroyed(this.destroy)));
      if (!result?.message || typeof result.message !== 'string') throw new Error('Unexpected response');
      this.pendingEmail.set(email);
      this.email = email;
      this.password = '';
      this.showPassword.set(false);
      this.digits.set(blankCode());
      // The server enforces its five-minute validity. This countdown is an estimate.
      const tick = () => {
        const left = Math.ceil((sentAt + 300000 - Date.now()) / 1000);
        this.seconds.set(Math.max(left, 0));
        if (left <= 0) window.clearInterval(this.timer);
      };
      this.timer = window.setInterval(tick, 1000);
      tick();
      this.focusAfterRender(0);
    } catch (e) {
      if (!this.destroy.destroyed) this.reportError(e, false);
    } finally {
      this.busy.set(false);
    }
  }

  get validPassword() {
    return this.newPassword.length >= 8 && this.newPassword.length <= 72
      && !!this.newPassword.trim() && new TextEncoder().encode(this.newPassword).length <= 72;
  }

  get readyToVerify() {
    return this.complete() && this.seconds() > 0 && !this.busy()
      && (!this.recovery || (this.validPassword && this.confirmation === this.newPassword));
  }

  async verify() {
    if (!this.readyToVerify || !this.pendingEmail()) return;
    this.error.set('');
    this.busy.set(true);
    try {
      if (this.recovery) {
        const result = await firstValueFrom(
          this.auth.resetPassword(this.pendingEmail(), this.digits().join(''), this.newPassword)
            .pipe(takeUntilDestroyed(this.destroy))
        );
        if (!result?.message || typeof result.message !== 'string') throw new Error('Unexpected reset response');
        this.clearChallenge();
        await this.router.navigateByUrl('/login', {
          replaceUrl: true, info: { email: this.email, passwordChanged: true }
        });
        return;
      }
      const session = await firstValueFrom(
        this.session.verifyLoginOtp(this.pendingEmail(), this.digits().join(''))
          .pipe(takeUntilDestroyed(this.destroy))
      );
      window.clearInterval(this.timer);
      this.digits.set(blankCode());
      await this.router.navigateByUrl(roleHome(session.role), { replaceUrl: true });
    } catch (e) {
      if (this.destroy.destroyed) return;
      this.reportError(e, true);
      if (e instanceof HttpErrorResponse && [400, 401, 403].includes(e.status)) {
        this.digits.set(blankCode());
      }
      this.focusAfterRender(0);
    } finally {
      this.busy.set(false);
    }
  }

  private clearChallenge() {
    window.clearInterval(this.timer);
    this.seconds.set(0);
    this.pendingEmail.set('');
    this.digits.set(blankCode());
    this.error.set('');
    this.password = '';
    this.newPassword = '';
    this.confirmation = '';
    this.showPassword.set(false);
  }

  back() {
    if (this.busy()) return;
    this.clearChallenge();
    this.focusAfterRender();
  }

  onInput(index: number, input: HTMLInputElement) {
    const raw = input.value;
    // Reset non-digits in the DOM even if Angular's bound value did not change.
    input.value = this.digits()[index];
    if (raw === '') {
      this.setDigit(index, '');
      input.value = '';
      return;
    }
    this.fill(index, raw);
    input.value = this.digits()[index];
  }

  onPaste(index: number, event: ClipboardEvent) {
    event.preventDefault();
    this.fill(index, event.clipboardData?.getData('text') ?? '');
  }

  onKey(index: number, event: KeyboardEvent) {
    if (event.ctrlKey || event.metaKey || event.altKey) return;
    if (event.key === 'Backspace') {
      event.preventDefault();
      const target = this.digits()[index] ? index : Math.max(0, index - 1);
      this.setDigit(target, '');
      this.focus(target);
    } else if (event.key === 'ArrowLeft' || event.key === 'ArrowRight') {
      event.preventDefault();
      this.focus(index + (event.key === 'ArrowRight' ? 1 : -1));
    } else if (/^[0-9]$/.test(event.key)) {
      event.preventDefault();
      this.fill(index, event.key);
    }
  }

  private fill(index: number, text: string) {
    const numbers = text.replace(/[^0-9]/g, '');
    if (!numbers) return;
    const start = numbers.length >= 6 ? 0 : index;
    const digits = [...this.digits()];
    const count = Math.min(numbers.length, 6 - start);
    for (let i = 0; i < count; i++) digits[start + i] = numbers[i];
    this.digits.set(digits);
    this.error.set('');
    this.focus(Math.min(5, start + count));
  }

  private setDigit(index: number, digit: string) {
    this.digits.update(digits => digits.map((d, i) => i === index ? digit : d));
    this.error.set('');
  }

  private focus(index: number) {
    const input = this.boxes()[index]?.nativeElement;
    input?.focus();
    input?.select();
  }

  private focusAfterRender(index?: number) {
    afterNextRender(() => {
      if (index !== undefined) this.focus(index);
      else if (this.recovery) this.emailField()?.nativeElement.focus();
      else this.passwordField()?.nativeElement.focus();
    }, { injector: this.injector });
  }

  private reportError(error: unknown, verifying: boolean) {
    const status = error instanceof HttpErrorResponse ? error.status : undefined;
    if (status === 429) {
      this.error.set('Too many attempts. Please wait before trying again.');
    } else if (status === 0 || (status !== undefined && status >= 500)) {
      this.error.set('We couldn’t reach the sign-in service. Please try again.');
    } else if (status !== undefined && [400, 401, 403].includes(status)) {
      this.error.set(verifying
        ? 'That code is incorrect or expired. Try again or request a new code.'
        : this.recovery ? 'Check the email address and try again.' : 'Check your email and password and try again.');
    } else {
      this.error.set(this.recovery ? 'Couldn’t complete the password reset. Please try again.'
        : 'We couldn’t confirm your sign-in. Please start again.');
    }
  }
}
