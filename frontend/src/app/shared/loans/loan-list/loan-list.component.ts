import { Component, inject } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { PortalStore } from '../../../core/store/portal.store';
@Component({ selector: 'app-loan-list', imports: [CurrencyPipe, FormsModule, RouterLink], templateUrl: './loan-list.component.html' })
export class LoanListComponent {
  readonly store = inject(PortalStore);
  filter = '';
  get filteredLoans() { return this.store.loans().filter(l => `${l.loanNumber} ${l.status} ${l.borrowerId}`.toLowerCase().includes(this.filter.toLowerCase())); }
}
