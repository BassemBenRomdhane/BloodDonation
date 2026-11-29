import { Component, inject } from '@angular/core';
import { AuthService } from '../core/auth.service';

/** Donors only use the mobile app; this page is what a donor sees if they log in on the web. */
@Component({
  selector: 'app-mobile-only', standalone: true,
  template: `
    <div class="narrow center">
      <img src="/logo.png" alt="Don du Sang Tunisie" class="mobile-logo" />
      <h1>Please use the mobile app</h1>
      <p class="muted">The web platform is for hospitals and administrators. Donors manage their profile and answer blood requests from the Don du Sang Tunisie mobile application.</p>
      <button class="btn btn-outline" (click)="auth.logout()">Log out</button>
    </div>`,
})
export class MobileOnlyComponent { auth = inject(AuthService); }
