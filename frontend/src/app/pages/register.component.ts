import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthShellComponent } from '../shared/auth-shell.component';
import { AlertComponent, FieldComponent } from '../shared/ui.components';

@Component({
  selector: 'app-register', standalone: true,
  imports: [FormsModule, RouterLink, AuthShellComponent, AlertComponent, FieldComponent],
  template: `
    <app-auth-shell>
      <h1>Hospital staff sign-up</h1>
      <p class="muted">Create your account, then register your hospital. An administrator verifies it before you can publish blood requests.</p>
      <app-alert [text]="error" />
      <form class="card" (ngSubmit)="submit()">
        <app-field label="Full name" for="fullName" [error]="fields['fullName']">
          <input id="fullName" name="fullName" [(ngModel)]="form.fullName" />
        </app-field>
        <app-field label="Email" for="email" [error]="fields['email']">
          <input id="email" name="email" type="email" [(ngModel)]="form.email" />
        </app-field>
        <app-field label="Phone" for="phone" [error]="fields['phone']">
          <input id="phone" name="phone" [(ngModel)]="form.phone" placeholder="+216 20 000 000" />
        </app-field>
        <app-field label="Password (min. 8 characters)" for="password" [error]="fields['password']">
          <input id="password" name="password" type="password" [(ngModel)]="form.password" autocomplete="new-password" />
        </app-field>
        <label class="check">
          <input type="checkbox" name="consent" [(ngModel)]="form.consentGiven" />
          I consent to the collection of my personal data.
        </label>
        @if (fields['consentGiven']) { <div class="field-error">{{ fields['consentGiven'] }}</div> }
        <button class="btn btn-primary btn-block" [disabled]="busy">{{ busy ? 'Creating…' : 'Create account' }}</button>
        <p class="muted small">Already registered? <a routerLink="/login">Log in</a></p>
      </form>
    </app-auth-shell>`,
})
export class RegisterComponent {
  private api = inject(ApiService);
  private router = inject(Router);
  form = { role: 'HOSPITAL_STAFF', fullName: '', email: '', phone: '', password: '', consentGiven: false };
  error = ''; fields: Record<string, string> = {}; busy = false;

  async submit() {
    this.error = ''; this.fields = {}; this.busy = true;
    try {
      await this.api.post('/auth/register', { ...this.form, phone: this.form.phone.trim() || null });
      await this.router.navigateByUrl('/login', { replaceUrl: true });
    } catch (e: any) { this.error = e.message; this.fields = e.fields || {}; } finally { this.busy = false; }
  }
}
