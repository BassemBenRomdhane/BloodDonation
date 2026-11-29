import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService, homeFor } from '../core/auth.service';
import { AuthShellComponent } from '../shared/auth-shell.component';
import { AlertComponent, FieldComponent } from '../shared/ui.components';

@Component({
  selector: 'app-login', standalone: true,
  imports: [FormsModule, RouterLink, AuthShellComponent, AlertComponent, FieldComponent],
  template: `
    <app-auth-shell>
      <h1>Log in</h1>
      <p class="muted">For hospital staff and administrators. Donors use the mobile app.</p>
      <app-alert [text]="error" />
      <form class="card" (ngSubmit)="submit()">
        <app-field label="Email" for="email">
          <input id="email" name="email" type="email" [(ngModel)]="email" autocomplete="username" />
        </app-field>
        <app-field label="Password" for="password">
          <input id="password" name="password" type="password" [(ngModel)]="password" autocomplete="current-password" />
        </app-field>
        <button class="btn btn-primary btn-block" [disabled]="busy">{{ busy ? 'Logging in…' : 'Log in' }}</button>
        <p class="muted small">New here? <a routerLink="/register">Create an account</a></p>
      </form>
      <p class="muted small demo">
        Demo accounts: <code>admin&#64;don.tn</code> / <code>Admin123</code>, <code>hospital&#64;don.tn</code> / <code>Hospital123</code>.
      </p>
    </app-auth-shell>`,
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  email = ''; password = ''; error = ''; busy = false;

  async submit() {
    this.error = '';
    if (!this.email.trim() || !this.password) { this.error = 'Enter your email and password.'; return; }
    this.busy = true;
    try {
      const s = await this.auth.login(this.email.trim(), this.password);
      await this.router.navigateByUrl(homeFor(s.role), { replaceUrl: true });
    } catch (e: any) { this.error = e.message; } finally { this.busy = false; }
  }
}
