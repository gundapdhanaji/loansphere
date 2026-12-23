import type { LoanDay, DailyRun } from '../../../core/models/api.models';

export interface CalendarCell {
  date: string;
  day: number;
  inMonth: boolean;
  today: boolean; // simulated business date
  systemToday: boolean;
  due: boolean;
  grace: boolean;
  graceEnd: boolean;
  expired: boolean;
  firstAfterGrace: boolean;
  lastPayment: boolean;
  runs: number;
}

// Read the browser's local calendar date, not its UTC date.
export function browserLocalDate(value: Date = new Date()): string {
  const year = String(value.getFullYear()).padStart(4, '0');
  const month = String(value.getMonth() + 1).padStart(2, '0');
  const day = String(value.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

// Backend LocalDate values are date-only, not local timestamps. Use UTC throughout.
function parseDate(date: string): Date {
  return new Date(`${date}T00:00:00Z`);
}
function iso(date: Date): string {
  return date.toISOString().slice(0, 10);
}
export function addDays(date: string, count: number): string {
  const value = parseDate(date);
  value.setUTCDate(value.getUTCDate() + count);
  return iso(value);
}
export function shiftMonth(month: string, count: number): string {
  const value = parseDate(`${month}-01`);
  value.setUTCMonth(value.getUTCMonth() + count);
  return iso(value).slice(0, 7);
}
export function monthTitle(month: string): string {
  return new Intl.DateTimeFormat('en-US', {
    month: 'long', year: 'numeric', timeZone: 'UTC',
  }).format(parseDate(`${month}-01`));
}
export function calendarCells(month: string, today: string, loan: LoanDay | null,
  history: DailyRun[], systemDate: string = browserLocalDate()): CalendarCell[] {
  const first = `${month}-01`;
  // Sunday-first calendar; 42 cells keep month navigation stable.
  const start = addDays(first, -parseDate(first).getUTCDay());
  const active = loan !== null && loan.paymentState !== 'PAID_OFF' && !!loan.nextDueDate;
  const due = active ? loan.nextDueDate : null;
  const end = active ? loan.graceEnds : null;
  const firstExpired = end ? addDays(end, 1) : null;
  const runsByDate = new Map<string, number>();
  for (const run of history) runsByDate.set(run.today, (runsByDate.get(run.today) ?? 0) + 1);
  return Array.from({ length: 42 }, (_, index) => {
    const date = addDays(start, index);
    return {
      date, day: Number(date.slice(8, 10)), inMonth: date.startsWith(month),
      today: date === today, systemToday: date === systemDate, due: date === due,
      grace: !!due && !!end && date > due && date <= end,
      graceEnd: date === end,
      // Future expiry is conditional, not a prediction that a fee was posted.
      expired: !!end && date > end && date <= today,
      firstAfterGrace: date === firstExpired,
      lastPayment: date === loan?.lastPaymentDate,
      runs: runsByDate.get(date) ?? 0,
    };
  });
}
