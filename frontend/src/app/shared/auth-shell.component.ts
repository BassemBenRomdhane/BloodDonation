import { Component } from '@angular/core';

/** Split layout shared by Login and Register: brand panel on the left, form on the right. */
@Component({
  selector: 'app-auth-shell', standalone: true,
  template: `
    <div class="auth">
      <aside class="auth-brand">
        <img src="/logo.png" alt="Don du Sang Tunisie" />
        <h2>Every donation counts.</h2>
        <p>Connecting hospitals and donors across Tunisia to answer urgent blood requests faster.</p>
        <ul>
          <li>Verified hospitals only</li>
          <li>Urgent blood requests, published in minutes</li>
          <li>Secure, role-based access</li>
        </ul>
      </aside>
      <section class="auth-form"><ng-content /></section>
    </div>`,
})
export class AuthShellComponent {}
