import { Component, OnInit, inject } from '@angular/core';
import { ApiService } from '../core/api.service';
import { Hospital } from '../core/models';
import { AlertComponent, BadgeComponent } from '../shared/ui.components';

@Component({
  selector: 'app-admin-hospitals', standalone: true,
  imports: [AlertComponent, BadgeComponent],
  template: `
    <h1>Hospital verification</h1>
    <p class="muted">Approve hospitals before they can publish blood requests.</p>
    <app-alert [text]="error" />
    <app-alert kind="success" [text]="notice" />

    @if (stats) {
      <div class="stats">
        <div class="stat warn"><b>{{ stats.pendingHospitals }}</b><span>Pending</span></div>
        <div class="stat ok"><b>{{ stats.verifiedHospitals }}</b><span>Verified</span></div>
        <div class="stat err"><b>{{ stats.rejectedHospitals }}</b><span>Rejected</span></div>
        <div class="stat"><b>{{ stats.totalUsers }}</b><span>Users</span></div>
        <div class="stat off"><b>{{ stats.blockedUsers }}</b><span>Blocked</span></div>
      </div>
    }

    <div class="split">
      <section>
        <h2>Pending ({{ pending.length }})</h2>
        @if (loading) { <p class="muted">Loading…</p> }
        @else if (pending.length === 0) { <div class="empty">No hospital is waiting for verification.</div> }
        @else {
          @for (h of pending; track h.id) {
            <button class="item" [class.selected]="h.id === selectedId" (click)="selectedId = h.id">
              <strong>{{ h.name }}</strong><span class="muted small">📍 {{ h.address }}</span>
            </button>
          }
        }

        <h2 class="mt">Reviewed</h2>
        @if (reviewed.length === 0 && !loading) { <div class="empty">Nothing reviewed yet.</div> }
        @for (h of reviewed; track h.id) {
          <div class="item static">
            <strong>{{ h.name }} <app-badge [status]="h.status" /></strong>
            <span class="muted small">{{ h.address }}</span>
          </div>
        }
      </section>

      <section>
        @if (selected; as s) {
          <div class="card detail">
            <h2>{{ s.name }}</h2>
            <dl>
              <dt>Address</dt><dd>{{ s.address }}</dd>
              <dt>GPS</dt><dd>{{ s.latitude }}, {{ s.longitude }}</dd>
              <dt>Phone</dt><dd>{{ s.phone }}</dd>
              <dt>Registered by</dt><dd>{{ s.ownerName }} <span class="muted small">({{ s.ownerEmail }})</span></dd>
              <dt>Status</dt><dd><app-badge [status]="s.status" /></dd>
            </dl>
            <div class="actions">
              <button class="btn btn-primary" [disabled]="busy" (click)="decide('APPROVE')">Approve hospital</button>
              <button class="btn btn-outline" [disabled]="busy" (click)="decide('REJECT')">Reject hospital</button>
            </div>
          </div>
        }
      </section>
    </div>`,
})
export class AdminHospitalsComponent implements OnInit {
  private api = inject(ApiService);
  pending: Hospital[] = []; reviewed: Hospital[] = [];
  stats: any = null;
  selectedId: number | null = null;
  error = ''; notice = ''; busy = false; loading = true;
  get selected() { return this.pending.find((h) => h.id === this.selectedId); }

  ngOnInit() { this.load(); }

  async load() {
    try {
      const [p, r, s] = await Promise.all([
        this.api.get<Hospital[]>('/admin/hospitals/pending'),
        this.api.get<Hospital[]>('/admin/hospitals/reviewed'),
        this.api.get('/admin/stats'),
      ]);
      this.pending = p; this.reviewed = r; this.stats = s;
      if (!p.some((h) => h.id === this.selectedId)) this.selectedId = p[0]?.id ?? null;
    } catch (e: any) { this.error = e.message; } finally { this.loading = false; }
  }

  async decide(decision: 'APPROVE' | 'REJECT') {
    const sel = this.selected; if (!sel) return;
    this.busy = true; this.error = ''; this.notice = '';
    try {
      const h = await this.api.post<Hospital>(`/admin/hospitals/${sel.id}/decision`, { decision });
      this.notice = `${h.name} is now ${h.status === 'VERIFIED' ? 'verified and can publish blood requests' : 'rejected'}.`;
      await this.load();
    } catch (e: any) { this.error = e.message; } finally { this.busy = false; }
  }
}
