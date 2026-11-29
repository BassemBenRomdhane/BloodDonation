import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuditRow, Page } from '../core/models';
import { PaginationComponent } from '../shared/pagination.component';
import { fmtDateTime } from '../shared/ui';
import { AlertComponent } from '../shared/ui.components';

const ACTIONS: Record<string, [string, string]> = {
  HOSPITAL_APPROVED: ['Hospital approved', 'ok'], HOSPITAL_REJECTED: ['Hospital rejected', 'err'],
  USER_BLOCKED: ['User blocked', 'off'], USER_UNBLOCKED: ['User unblocked', 'ok'],
  REQUEST_CANCELLED_BY_ADMIN: ['Request cancelled', 'warn'],
};

@Component({
  selector: 'app-admin-audit', standalone: true,
  imports: [FormsModule, AlertComponent, PaginationComponent],
  template: `
    <h1>Audit log</h1>
    <p class="muted">Every administrator decision: who did what, and when.</p>
    <div class="field narrow-field">
      <label for="fa">Action</label>
      <select id="fa" [ngModel]="action" (ngModelChange)="setAction($event)">
        <option value="">All actions</option>
        @for (a of actionList; track a[0]) { <option [value]="a[0]">{{ a[1][0] }}</option> }
      </select>
    </div>
    <app-alert [text]="error" />
    <div class="card table-card">
      <table>
        <thead><tr><th>When</th><th>Administrator</th><th>Action</th><th>Details</th></tr></thead>
        <tbody>
          @for (r of rows; track r.id) {
            <tr>
              <td class="nowrap">{{ fmt(r.createdAt) }}</td>
              <td>{{ r.actorName }}</td>
              <td><span [class]="'badge badge-a-' + (actions[r.action]?.[1] ?? 'off')">{{ actions[r.action]?.[0] ?? r.action }}</span></td>
              <td class="details">{{ r.details }}</td>
            </tr>
          }
          @if (!loading && rows.length === 0) {
            <tr><td colspan="4" class="empty-cell">No recorded action yet. Approve a hospital or block a user and it will appear here.</td></tr>
          }
        </tbody>
      </table>
    </div>
    <app-pagination [data]="data" (changed)="setPage($event)" />`,
})
export class AdminAuditComponent implements OnInit {
  private api = inject(ApiService);
  actions: Record<string, [string, string] | undefined> = ACTIONS;
  actionList = Object.entries(ACTIONS);
  fmt = fmtDateTime;
  action = ''; page = 0;
  data: Page<AuditRow> | null = null;
  error = ''; loading = true;
  get rows() { return this.data?.content ?? []; }

  ngOnInit() { this.load(); }
  setAction(a: string) { this.action = a; this.page = 0; this.load(); }
  setPage(p: number) { this.page = p; this.load(); }

  async load() {
    try {
      this.data = await this.api.get(`/admin/audit?page=${this.page}&size=15${this.action ? `&action=${this.action}` : ''}`);
      this.error = '';
    } catch (e: any) { this.error = e.message; } finally { this.loading = false; }
  }
}
