import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { AdminUser, Page } from '../core/models';
import { PaginationComponent } from '../shared/pagination.component';
import { ROLE_LABEL, initials } from '../shared/ui';
import { AlertComponent, BadgeComponent } from '../shared/ui.components';

@Component({
  selector: 'app-admin-users', standalone: true,
  imports: [FormsModule, AlertComponent, BadgeComponent, PaginationComponent],
  template: `
    <div class="page-head">
      <div>
        <h1>Users</h1>
        <p class="muted">Search accounts and block or unblock them.</p>
      </div>
      <button class="btn btn-outline" (click)="exportCsv()" [disabled]="exporting">{{ exporting ? 'Exporting…' : '⬇ Export CSV' }}</button>
    </div>
    <div class="field">
      <label for="search">Search</label>
      <input id="search" placeholder="Name or email" [ngModel]="q" (ngModelChange)="onSearch($event)" autofocus />
    </div>
    <app-alert [text]="error" />
    <div class="card table-card">
      <table>
        <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th></th></tr></thead>
        <tbody>
          @for (u of users; track u.id) {
            <tr>
              <td><span class="cell-user"><span class="avatar sm" aria-hidden="true">{{ initials(u.fullName) }}</span>{{ u.fullName }}</span></td>
              <td>{{ u.email }}</td>
              <td>{{ roleLabel[u.role] }}</td>
              <td><app-badge [status]="u.status" /></td>
              <td class="right">
                @if (u.id === me()?.userId) { <span class="muted small">You</span> } @else {
                  <button [class]="'btn ' + (u.status === 'BLOCKED' ? 'btn-primary' : 'btn-outline') + ' btn-sm'" [disabled]="busyId === u.id" (click)="toggle(u)">
                    {{ u.status === 'BLOCKED' ? 'Unblock' : 'Block' }}
                  </button>
                }
              </td>
            </tr>
          }
          @if (!loading && users.length === 0) { <tr><td colspan="5" class="empty-cell">No user matches “{{ q }}”.</td></tr> }
        </tbody>
      </table>
    </div>
    <app-pagination [data]="data" (changed)="setPage($event)" />`,
})
export class AdminUsersComponent implements OnInit, OnDestroy {
  private api = inject(ApiService);
  me = inject(AuthService).user;
  roleLabel = ROLE_LABEL;
  initials = initials;

  q = ''; page = 0;
  data: Page<AdminUser> | null = null;
  error = ''; loading = true; busyId: number | null = null; exporting = false;
  private timer?: ReturnType<typeof setTimeout>;
  get users() { return this.data?.content ?? []; }

  ngOnInit() { this.load(); }
  ngOnDestroy() { clearTimeout(this.timer); }

  // debounce the search box; changing the text goes back to the first page
  onSearch(v: string) { this.q = v; this.page = 0; clearTimeout(this.timer); this.timer = setTimeout(() => this.load(), 250); }
  setPage(p: number) { this.page = p; this.load(); }

  async load() {
    try { this.data = await this.api.get(`/admin/users?q=${encodeURIComponent(this.q)}&page=${this.page}&size=10`); this.error = ''; }
    catch (e: any) { this.error = e.message; } finally { this.loading = false; }
  }

  async toggle(u: AdminUser) {
    this.busyId = u.id; this.error = '';
    try {
      const updated = await this.api.patch<AdminUser>(`/admin/users/${u.id}/status`, { status: u.status === 'ACTIVE' ? 'BLOCKED' : 'ACTIVE' });
      if (this.data) this.data = { ...this.data, content: this.data.content.map((x) => (x.id === updated.id ? updated : x)) };
    } catch (e: any) { this.error = e.message; } finally { this.busyId = null; }
  }

  async exportCsv() {
    this.exporting = true; this.error = '';
    try { await this.api.download(`/admin/users/export?q=${encodeURIComponent(this.q)}`, 'users.csv'); }
    catch (e: any) { this.error = e.message; } finally { this.exporting = false; }
  }
}
