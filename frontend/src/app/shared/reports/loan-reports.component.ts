import { Component, inject, signal, DestroyRef } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ApiClientService } from '../../core/services/api-client.service';
import { SessionStore } from '../../core/store/session.store';
import { PortalStore } from '../../core/store/portal.store';
import { errorText } from '../../core/utils/error-text';
import { ReportViewComponent } from './report-view.component';
@Component({selector:'app-loan-reports',imports:[FormsModule,ReportViewComponent],template:`
<h1>Loan reports</h1><section class="panel"><div class="fields"><label>Loan<select [(ngModel)]="loanId" (ngModelChange)="clear()"><option [ngValue]="0">Select loan</option>@for(l of store.loans();track l.id){<option [ngValue]="l.id">{{l.loanNumber}}</option>}</select></label>
<label>Report<select [(ngModel)]="kind" (ngModelChange)="clear()">@for(k of kinds;track k.id){<option [value]="k.id">{{k.label}}</option>}</select></label></div>
<button (click)="load()" [disabled]="!loanId || busy()">Load report</button> <button (click)="download()" [disabled]="!data()">Export JSON</button>
<p>Balances and monetary values are in USD. Projected schedules are not actual payment records.</p>
@if(error()){<p class="error">{{error()}}</p>} @if(data()){<app-report-view [value]="data()"/>}</section>`})
export class LoanReportsComponent {
  readonly store=inject(PortalStore); private readonly session=inject(SessionStore); private readonly client=inject(ApiClientService); private readonly route=inject(ActivatedRoute); private readonly destroy=inject(DestroyRef);
  readonly kinds=(()=>{const role=this.session.session()?.role;return [...(role==='ADMIN'||role==='CSR'||role==='BORROWER'?[{id:'repayment',label:'Borrower repayment and EMI'}]:[]),...(role==='ADMIN'||role==='CSR'||role==='LENDER'?[{id:'lenders',label:'Lender outstanding and payouts'}]:[]),...(role==='ADMIN'||role==='CSR'?[{id:'servicer',label:'Servicer income'}]:[]),{id:'collateral',label:'Mortgage and collateral'}];})();
  loanId=Number(this.route.snapshot.queryParamMap.get('loanId'))||0;kind=this.kinds[0].id;
  readonly data=signal<unknown>(null);readonly error=signal('');readonly busy=signal(false);private generation=0;
  clear(){this.generation++;this.data.set(null);this.error.set('');this.busy.set(false);}
  load(){this.clear();const n=this.generation;const id=this.loanId;const path=this.kind==='collateral'?`/loans/${id}/collateral-report`:`/reports/loans/${id}/${this.kind}`;this.busy.set(true);
    this.client.http.get<unknown>(this.client.url(path)).pipe(takeUntilDestroyed(this.destroy)).subscribe({next:v=>{if(n===this.generation){this.data.set(v);this.busy.set(false);}},error:e=>{if(n===this.generation){this.error.set(errorText(e));this.busy.set(false);}}});}
  download(){if(!this.data())return;const url=URL.createObjectURL(new Blob([JSON.stringify(this.data(),null,2)],{type:'application/json'}));const a=document.createElement('a');a.href=url;a.download=`loan-${this.loanId}-${this.kind}.json`;a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);}
}
