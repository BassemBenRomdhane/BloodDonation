import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { ROLE_LABEL, initials } from '../shared/ui';

@Component({
  selector: 'app-layout', standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <div class="app">
      <header class="topbar">
        <div class="container topbar-inner">
          <a routerLink="/" class="brand" aria-label="Don du Sang Tunisie">
            <img src="/logo-mark.png" alt="" />
            <span class="brand-text"><b>Don du Sang</b><small>Tunisie · Coordination</small></span>
          </a>
          <nav class="nav">
            @for (l of links(); track l[0]) {
              <a [routerLink]="l[0]" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">{{ l[1] }}</a>
            }
          </nav>
          @if (user(); as u) {
            <div class="usermenu">
              <a routerLink="/account" class="who-link" title="My account">
                <div class="avatar" aria-hidden="true">{{ initials(u.fullName) }}</div>
                <div class="who"><b>{{ u.fullName }}</b><small>{{ roleLabel[u.role] }}</small></div>
              </a>
              <button class="btn btn-outline btn-sm" (click)="auth.logout()">Log out</button>
            </div>
          }
        </div>
      </header>
      <main class="container page"><router-outlet /></main>
      <footer class="footer">Don du Sang Tunisie · Blood Donation Coordination Platform</footer>
    </div>`,
})
export class LayoutComponent {
  auth = inject(AuthService);
  user = this.auth.user;
  roleLabel = ROLE_LABEL;
  initials = initials;
  links = computed<[string, string][]>(() => {
    const role = this.user()?.role;
    return role === 'ADMIN'
      ? [['/admin/hospitals', 'Hospitals'], ['/admin/requests', 'Blood requests'], ['/admin/users', 'Users'], ['/admin/audit', 'Audit log']]
      : role === 'HOSPITAL_STAFF' ? [['/hospital', 'My hospital'], ['/hospital/requests', 'Blood requests']]
      : [];
  });
}
