import { Component, inject } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { PortalStore } from '../../../core/store/portal.store';
@Component({ selector: 'app-payout-list', imports: [CurrencyPipe], templateUrl: './payout-list.component.html' })
export class PayoutListComponent {
  readonly store = inject(PortalStore);
  readonly broker = inject(ActivatedRoute).snapshot.data['kind'] === 'broker';
  get records() { return this.broker ? this.store.brokerPayouts() : this.store.lenderPayouts(); }
}
