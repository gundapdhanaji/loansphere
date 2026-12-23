import { CurrencyPipe } from '@angular/common';
import { Component, computed, input, signal } from '@angular/core';
import type { ServicingDay } from '../../../core/models/api.models';
import { addDays, calendarCells, monthTitle, shiftMonth } from './servicing-calendar.utils';

@Component({
  selector: 'app-servicing-calendar',
  imports: [CurrencyPipe],
  templateUrl: './servicing-calendar.component.html',
  styleUrl: './servicing-calendar.component.css',
})
export class ServicingCalendarComponent {
  readonly data = input.required<ServicingDay>();
  readonly systemDate = input.required<string>();
  readonly weekdays = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  readonly loanId = signal<number | null>(null);
  readonly loan = computed(() => {
    const loans = this.data().loans;
    return loans.find(l => l.loanId === this.loanId()) ?? loans[0] ?? null;
  });
  // Null means follow the simulated business month on each successful nightly run.
  readonly browsedMonth = signal<string | null>(null);
  readonly month = computed(() => this.browsedMonth() ?? this.data().clock.today.slice(0, 7));
  readonly title = computed(() => monthTitle(this.month()));
  readonly firstAfterGrace = computed(() => {
    const loan = this.loan();
    return loan?.graceEnds && loan.paymentState !== 'PAID_OFF' && loan.nextDueDate
      ? addDays(loan.graceEnds, 1) : null;
  });
  readonly cells = computed(() => calendarCells(
    this.month(), this.data().clock.today, this.loan(), this.data().clock.history,
    this.systemDate(),
  ));
  readonly selectedDate = signal<string | null>(null);
  readonly selectedCell = computed(() => this.cells().find(c =>
    c.date === (this.selectedDate() ?? this.data().clock.today)) ?? null);
  readonly selectedRuns = computed(() => {
    const cell = this.selectedCell();
    return cell ? this.data().clock.history.filter(run => run.today === cell.date) : [];
  });

  selectLoan(event: Event): void {
    const value = (event.target as HTMLSelectElement).value;
    this.loanId.set(value ? Number(value) : null);
    this.selectedDate.set(null);
  }
  navigate(delta: number): void {
    this.browsedMonth.set(shiftMonth(this.month(), delta));
    this.selectedDate.set(null);
  }
  goToday(): void {
    this.browsedMonth.set(null);
    this.selectedDate.set(null);
  }
  goSystemDate(): void {
    const date = this.systemDate();
    this.browsedMonth.set(date.slice(0, 7));
    this.selectedDate.set(date);
  }
  goDue(): void {
    const due = this.loan()?.nextDueDate;
    if (due) {
      this.browsedMonth.set(due.slice(0, 7));
      this.selectedDate.set(due);
    }
  }
}
