import { Injectable } from '@angular/core';
import { MakePaymentRequest } from '../models/api.models';
// Reuse an idempotency key for an ambiguous failure, even when navigating away.
// Local in-memory state only; logout/page reload clears it.
@Injectable({ providedIn: 'root' })
export class PaymentAttemptService {
  private keys = new Map<string, string>();
  private fingerprint(userId: number, body: MakePaymentRequest) {
    return `${userId}:${body.loanId}:${body.bankAccountId}:${body.amount}`;
  }
  key(userId: number, body: MakePaymentRequest) {
    const fp = this.fingerprint(userId, body);
    let key = this.keys.get(fp);
    if (!key) { key = crypto.randomUUID(); this.keys.set(fp, key); }
    return key;
  }
  complete(userId: number, body: MakePaymentRequest) { this.keys.delete(this.fingerprint(userId, body)); }
  clear() { this.keys.clear(); }
}
