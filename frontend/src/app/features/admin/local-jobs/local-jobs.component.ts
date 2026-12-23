import { CurrencyPipe } from '@angular/common';
import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { AdminApiService } from '../admin-api.service';
import { ActionService } from '../../../core/services/action.service';
import { PortalStore } from '../../../core/store/portal.store';
import { ServicingDay } from '../../../core/models/api.models';
import { ServicingCalendarComponent } from '../servicing-calendar/servicing-calendar.component';
import { browserLocalDate } from '../servicing-calendar/servicing-calendar.utils';

@Component({
  selector: 'app-local-jobs',
  imports: [CurrencyPipe, ServicingCalendarComponent],
  templateUrl: './local-jobs.component.html',
  styleUrl: './local-jobs.component.css',
})
export class LocalJobsComponent implements OnInit {
  readonly action = inject(ActionService);
  private readonly api = inject(AdminApiService);
  private readonly store = inject(PortalStore);
  readonly day = signal<ServicingDay | null>(null);
  readonly systemDate = signal(browserLocalDate());
  private readonly destroyRef = inject(DestroyRef);

  ngOnInit(): void {
    // Refresh the computer date even when the page stays open across midnight.
    const timer = setInterval(() => this.systemDate.set(browserLocalDate()), 1000);
    this.destroyRef.onDestroy(() => clearInterval(timer));
    void this.refresh();
  }

  private async loadDay() {
    this.systemDate.set(browserLocalDate());
    this.day.set(await firstValueFrom(this.api.getServicingDay()));
  }

  async refresh() { await this.action.run(() => this.loadDay()); }

  async run(next: boolean) {
    const current = this.day()?.clock;
    if (!current || (next && current.retryRequired)) return;
    await this.action.run(async () => {
      try {
        const result = await firstValueFrom(next
          ? this.api.advanceOneDay(current.today)
          : this.api.runNightlyJobs());
        this.action.notice.set(`Nightly jobs completed for ${result.today}.`);
      } catch (error) {
        // The date may have advanced even if a later job failed. Reload before any retry.
        try { await this.loadDay(); } catch { this.day.set(null); }
        throw error;
      }
      try { await this.loadDay(); } catch (error) { this.day.set(null); throw error; }
      await this.store.load('ADMIN');
    });
  }
}
