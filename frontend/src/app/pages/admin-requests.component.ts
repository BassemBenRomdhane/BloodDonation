import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { BloodRequest, Page, TimelinePoint } from '../core/models';
import { PaginationComponent } from '../shared/pagination.component';
import { TimelineChartComponent } from '../shared/timeline-chart.component';
import { BLOOD_GROUPS, URGENCIES, fmtDate } from '../shared/ui';
import { AlertComponent, RequestStatusBadgeComponent, UrgencyBadgeComponent } from '../shared/ui.components';

const NO_FILTERS = { status: '', bloodGroup: '', urgency: '', q: '' };
type Filters = typeof NO_FILTERS;

@Component({
  selector: 'app-admin-requests', standalone: true,
  imports: [FormsModule, AlertComponent, PaginationComponent, TimelineChartComponent, RequestStatusBadgeComponent, UrgencyBadgeComponent],
  template: `
    <div class="page-head">
      <div>
        <h1>Blood requests</h1>
        <p class="muted">Supervise every request published by verified hospitals and cancel the ones that break the rules.</p>
      </div>
      <button class="btn btn-outline" (click)="exportCsv()" [disabled]="exporting">{{ exporting ? 'Exporting…' : '⬇ Export CSV' }}</button>
    </div>
    <app-alert [text]="error" />
    <app-alert kind="success" [text]="notice" />

    @if (stats) {
      <div class="stats four">
        <div class="stat ok"><b>{{ stats.open }}</b><span>Open requests</span></div>
        <div class="stat err"><b>{{ stats.urgentOpen }}</b><span>Urgent or critical</span></div>
        <div class="stat info"><b>{{ stats.fulfilled }}</b><span>Fulfilled</span></div>
        <div class="stat off"><b>{{ stats.cancelled }}</b><span>Cancelled</span></div>
      </div>
      <div class="stats four">
        <div class="stat"><b>{{ stats.offersSent }}</b><span>Requests sent to donors</span></div>
        <div class="stat ok"><b>{{ stats.acceptanceRate != null ? stats.acceptanceRate + '%' : '–' }}</b><span>Acceptance rate ({{ stats.offersAccepted }} accepted, {{ stats.offersDeclined }} declined)</span></div>
        <div class="stat info"><b>{{ stats.avgResponseMinutes != null ? stats.avgResponseMinutes + ' min' : '–' }}</b><span>Average response time</span></div>
        <div class="stat ok"><b>{{ stats.donationsConfirmed }}</b><span>Donations confirmed</span></div>
      </div>
      <div class="card">
        <h2>Open requests by blood group</h2>
        <div class="bars">
          @for (g of groupBars(); track g[0]) {
            <div class="bar" [title]="g[0] + ': ' + g[1] + ' open'">
              <span class="bar-n">{{ g[1] }}</span>
              <div class="bar-fill" [style.height.%]="(g[1] / maxGroup()) * 100"></div>
              <span class="bar-l">{{ g[0] }}</span>
            </div>
          }
        </div>
      </div>
    }

    <div class="card">
      <div class="chart-head">
        <h2>Activity</h2>
        <div class="tabs compact" role="tablist" aria-label="Period">
          @for (d of periods; track d) {
            <button role="tab" [attr.aria-selected]="days === d" [class.on]="days === d" (click)="setDays(d)">{{ d }} days</button>
          }
        </div>
      </div>
      <app-timeline-chart [points]="timeline" />
    </div>

    <div class="filters card">
      <div class="field"><label for="q">Hospital</label><input id="q" placeholder="Name or city" [ngModel]="filters.q" (ngModelChange)="setFilter('q', $event)" /></div>
      <div class="field"><label for="fs">Status</label>
        <select id="fs" [ngModel]="filters.status" (ngModelChange)="setFilter('status', $event)">
          <option value="">All</option><option value="OPEN">Open</option><option value="FULFILLED">Fulfilled</option><option value="CANCELLED">Cancelled</option>
        </select></div>
      <div class="field"><label for="fg">Blood group</label>
        <select id="fg" [ngModel]="filters.bloodGroup" (ngModelChange)="setFilter('bloodGroup', $event)">
          <option value="">All</option>
          @for (g of bloodGroups; track g[0]) { <option [value]="g[0]">{{ g[1] }}</option> }
        </select></div>
      <div class="field"><label for="fu">Urgency</label>
        <select id="fu" [ngModel]="filters.urgency" (ngModelChange)="setFilter('urgency', $event)">
          <option value="">All</option>
          @for (u of urgencies; track u[0]) { <option [value]="u[0]">{{ u[1] }}</option> }
        </select></div>
      @if (hasFilter()) { <button class="btn btn-outline btn-sm clear" (click)="clearFilters()">Clear</button> }
    </div>

    <div class="card table-card">
      <table>
        <thead><tr><th>Group</th><th>Hospital</th><th>Units</th><th>Urgency</th><th>Needed by</th><th>Status</th><th></th></tr></thead>
        <tbody>
          @for (r of list; track r.id) {
            <tr>
              <td><span class="bg sm">{{ r.bloodGroupLabel }}</span></td>
              <td>
                <b>{{ r.hospitalName }}</b><div class="muted small">{{ r.hospitalAddress }}</div>
                @if (r.notes) { <div class="small note">“{{ r.notes }}”</div> }
              </td>
              <td>{{ r.unitsNeeded }}</td>
              <td><app-urgency-badge [urgency]="r.urgency" /></td>
              <td>{{ fmtDate(r.neededBy) }}</td>
              <td>
                <app-request-status-badge [request]="r" />
                @if (r.cancelledByAdmin) { <div class="small err-text">{{ r.cancelReason }}</div> }
              </td>
              <td class="right">
                @if (r.status === 'OPEN') { <button class="btn btn-outline btn-sm" (click)="openCancel(r)">Cancel</button> }
              </td>
            </tr>
          }
          @if (!loading && list.length === 0) {
            <tr><td colspan="7" class="empty-cell">{{ hasFilter() ? 'No request matches these filters.' : 'No blood request has been published yet.' }}</td></tr>
          }
        </tbody>
      </table>
    </div>

    <app-pagination [data]="data" (changed)="setPage($event)" />

    @if (target) {
      <div class="modal" role="dialog" aria-modal="true" aria-labelledby="mt" (click)="target = null">
        <form class="card modal-card" (ngSubmit)="cancel()" (click)="$event.stopPropagation()">
          <h2 id="mt">Cancel this request?</h2>
          <p class="muted">{{ target.unitsNeeded }} unit(s) of <b>{{ target.bloodGroupLabel }}</b> requested by <b>{{ target.hospitalName }}</b>. The hospital will see your reason.</p>
          <div class="field">
            <label for="reason">Reason</label>
            <textarea id="reason" name="reason" rows="3" maxlength="300" [(ngModel)]="reason" autofocus></textarea>
          </div>
          <div class="actions">
            <button class="btn btn-primary" [disabled]="busy || !reason.trim()">{{ busy ? 'Cancelling…' : 'Cancel request' }}</button>
            <button type="button" class="btn btn-outline" (click)="target = null">Keep it</button>
          </div>
        </form>
      </div>
    }`,
})
export class AdminRequestsComponent implements OnInit, OnDestroy {
  private api = inject(ApiService);
  fmtDate = fmtDate; bloodGroups = BLOOD_GROUPS; urgencies = URGENCIES; periods = [7, 30, 90];

  stats: any = null;
  data: Page<BloodRequest> | null = null;
  timeline: TimelinePoint[] = [];
  page = 0; days = 30;
  filters: Filters = { ...NO_FILTERS };
  loading = true; exporting = false; busy = false;
  error = ''; notice = '';
  target: BloodRequest | null = null; reason = '';
  private timer?: ReturnType<typeof setTimeout>;

  get list() { return this.data?.content ?? []; }
  hasFilter = () => Object.values(this.filters).some(Boolean);
  groupBars = () => (this.stats ? (Object.entries(this.stats.openByBloodGroup) as [string, number][]) : []);
  maxGroup = () => Math.max(1, ...this.groupBars().map((g) => g[1]));

  ngOnInit() { this.load(); }
  ngOnDestroy() { clearTimeout(this.timer); }

  private query(f: Record<string, unknown>) {
    return new URLSearchParams(Object.entries(f).filter(([, v]) => v).map(([k, v]) => [k, String(v)])).toString();
  }

  private schedule() { clearTimeout(this.timer); this.timer = setTimeout(() => this.load(), 250); }
  setFilter<K extends keyof Filters>(k: K, v: string) { this.page = 0; this.filters = { ...this.filters, [k]: v }; this.schedule(); }
  clearFilters() { this.page = 0; this.filters = { ...NO_FILTERS }; this.schedule(); }
  setPage(p: number) { this.page = p; this.load(); }
  setDays(d: number) { this.days = d; this.load(); }

  async load() {
    const qs = this.query({ ...this.filters, page: this.page, size: 10 });
    try {
      const [l, s, t] = await Promise.all([
        this.api.get(`/admin/requests?${qs}`), this.api.get('/admin/requests/stats'), this.api.get(`/admin/requests/timeline?days=${this.days}`),
      ]);
      this.data = l; this.stats = s; this.timeline = t; this.error = '';
    } catch (e: any) { this.error = e.message; } finally { this.loading = false; }
  }

  async exportCsv() {
    this.exporting = true; this.error = '';
    try { const qs = this.query(this.filters); await this.api.download(`/admin/requests/export${qs ? `?${qs}` : ''}`, 'blood-requests.csv'); }
    catch (e: any) { this.error = e.message; } finally { this.exporting = false; }
  }

  openCancel(r: BloodRequest) { this.target = r; this.reason = ''; this.notice = ''; }

  async cancel() {
    const t = this.target; if (!t) return;
    this.busy = true; this.error = '';
    try {
      await this.api.post(`/admin/requests/${t.id}/cancel`, { reason: this.reason });
      this.notice = `Request from ${t.hospitalName} (${t.bloodGroupLabel}) was cancelled.`;
      this.target = null; this.reason = ''; await this.load();
    } catch (e: any) { this.error = e.fields?.reason || e.message; } finally { this.busy = false; }
  }
}
