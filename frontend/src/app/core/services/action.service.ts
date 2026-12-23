import { Injectable, signal } from '@angular/core';
import { errorText } from '../utils/error-text';
// Shared mutation status so layout can prevent sign-out during a payment or review.
@Injectable({ providedIn: 'root' })
export class ActionService {
  readonly busy = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  clear() { this.error.set(''); this.notice.set(''); }
  async run(work: () => Promise<void>) {
    if (this.busy()) return;
    this.clear(); this.busy.set(true);
    try { await work(); } catch (e) { this.error.set(errorText(e)); }
    finally { this.busy.set(false); }
  }
}
