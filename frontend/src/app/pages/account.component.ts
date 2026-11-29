import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ROLE_LABEL } from '../shared/ui';
import { AlertComponent, FieldComponent } from '../shared/ui.components';

type Msg = { kind: 'error' | 'success' | 'info'; text: string };

@Component({
  selector: 'app-account', standalone: true,
  imports: [FormsModule, AlertComponent, FieldComponent],
  template: `
    @if (!form) {
      <app-alert [text]="profileMsg.text" />
    } @else {
      <h1>My account</h1>
      <p class="muted">{{ roleLabel[auth.user()?.role ?? ''] }} · {{ form.email }}</p>
      <div class="two-col">
        <form class="card" (ngSubmit)="saveProfile()">
          <h2>Personal details</h2>
          <app-alert [kind]="profileMsg.kind" [text]="profileMsg.text" />
          <app-field label="Full name" for="fn" [error]="fields['fullName']"><input id="fn" name="fn" [(ngModel)]="form.fullName" /></app-field>
          <app-field label="Email" for="em"><input id="em" name="em" [ngModel]="form.email" disabled /></app-field>
          <app-field label="Phone" for="ph" [error]="fields['phone']"><input id="ph" name="ph" [(ngModel)]="form.phone" placeholder="+216 20 000 000" /></app-field>
          <button class="btn btn-primary" [disabled]="busy === 'profile'">{{ busy === 'profile' ? 'Saving…' : 'Save changes' }}</button>
        </form>

        <form class="card" (ngSubmit)="changePassword()">
          <h2>Change password</h2>
          <app-alert [kind]="pwdMsg.kind" [text]="pwdMsg.text" />
          <app-field label="Current password" for="cp"><input id="cp" name="cp" type="password" autocomplete="current-password" [(ngModel)]="pwd.currentPassword" /></app-field>
          <app-field label="New password (min. 8 characters)" for="np"><input id="np" name="np" type="password" autocomplete="new-password" [(ngModel)]="pwd.newPassword" /></app-field>
          <app-field label="Confirm new password" for="cf"><input id="cf" name="cf" type="password" autocomplete="new-password" [(ngModel)]="pwd.confirm" /></app-field>
          <button class="btn btn-primary" [disabled]="busy === 'password' || !pwd.currentPassword">{{ busy === 'password' ? 'Changing…' : 'Change password' }}</button>
        </form>
      </div>
    }`,
})
export class AccountComponent implements OnInit {
  private api = inject(ApiService);
  auth = inject(AuthService);
  roleLabel = ROLE_LABEL;

  form: { fullName: string; phone: string; email: string } | null = null;
  pwd = { currentPassword: '', newPassword: '', confirm: '' };
  profileMsg: Msg = { kind: 'error', text: '' };
  pwdMsg: Msg = { kind: 'error', text: '' };
  fields: Record<string, string> = {};
  busy = '';

  async ngOnInit() {
    try {
      const a = await this.api.get('/account');
      this.form = { fullName: a.fullName, phone: a.phone || '', email: a.email };
    } catch (e: any) { this.profileMsg = { kind: 'error', text: e.message }; }
  }

  async saveProfile() {
    if (!this.form) return;
    this.busy = 'profile'; this.profileMsg = { kind: 'error', text: '' }; this.fields = {};
    try {
      const a = await this.api.put('/account', { fullName: this.form.fullName, phone: this.form.phone.trim() || null });
      this.auth.updateSession({ fullName: a.fullName });
      this.profileMsg = { kind: 'success', text: 'Your details have been updated.' };
    } catch (e: any) { this.fields = e.fields || {}; this.profileMsg = { kind: 'error', text: e.message }; } finally { this.busy = ''; }
  }

  async changePassword() {
    this.pwdMsg = { kind: 'error', text: '' }; this.fields = {};
    if (this.pwd.newPassword.length < 8) { this.pwdMsg = { kind: 'error', text: 'The new password must be at least 8 characters.' }; return; }
    if (this.pwd.newPassword !== this.pwd.confirm) { this.pwdMsg = { kind: 'error', text: 'The two new passwords do not match.' }; return; }
    this.busy = 'password';
    try {
      await this.api.put('/account/password', { currentPassword: this.pwd.currentPassword, newPassword: this.pwd.newPassword });
      this.pwd = { currentPassword: '', newPassword: '', confirm: '' };
      this.pwdMsg = { kind: 'success', text: 'Password changed.' };
    } catch (e: any) { this.pwdMsg = { kind: 'error', text: e.message }; } finally { this.busy = ''; }
  }
}
