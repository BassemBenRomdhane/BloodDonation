import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Hospital } from '../core/models';
import { AlertComponent, BadgeComponent, FieldComponent } from '../shared/ui.components';

@Component({
  selector: 'app-hospital-home', standalone: true,
  imports: [FormsModule, RouterLink, AlertComponent, BadgeComponent, FieldComponent],
  template: `
    @if (loading) { <p class="muted">Loading…</p> }
    @else if (hospital && !editing) {
      <h1>My hospital</h1>
      <p class="muted">Your hospital must be verified by an administrator before you can publish blood requests.</p>
      <app-alert [text]="error" />
      @if (hospital.status === 'PENDING') { <app-alert kind="info" text="Your hospital is waiting for the administrator’s decision." /> }
      @if (hospital.status === 'VERIFIED') { <app-alert kind="success" text="Your hospital is verified. You can publish blood requests." /> }
      @if (hospital.status === 'REJECTED') { <app-alert text="Your hospital was rejected. Correct the details and resubmit it for review." /> }
      <div class="card detail">
        <h2>{{ hospital.name }}</h2>
        <dl>
          <dt>Address</dt><dd>{{ hospital.address }}</dd>
          <dt>GPS</dt><dd>{{ hospital.latitude }}, {{ hospital.longitude }}</dd>
          <dt>Phone</dt><dd>{{ hospital.phone }}</dd>
          <dt>Status</dt><dd><app-badge [status]="hospital.status" /></dd>
        </dl>
        @if (hospital.status === 'VERIFIED') { <div class="actions"><a class="btn btn-primary" routerLink="/hospital/requests">Publish a blood request</a></div> }
        @if (hospital.status === 'REJECTED') { <div class="actions"><button class="btn btn-primary" (click)="startEdit()">Edit and resubmit</button></div> }
      </div>
    } @else {
      <h1>{{ hospital ? 'Resubmit your hospital' : 'Register your hospital' }}</h1>
      <p class="muted">An administrator will review it before you can publish blood requests.</p>
      <app-alert [text]="error" />
      <form class="card" (ngSubmit)="submit()">
        <app-field label="Hospital name" for="name" [error]="fields['name']"><input id="name" name="name" [(ngModel)]="form.name" /></app-field>
        <app-field label="Address" for="address" [error]="fields['address']"><input id="address" name="address" [(ngModel)]="form.address" /></app-field>
        <div class="row2">
          <app-field label="Latitude" for="lat" [error]="fields['latitude']"><input id="lat" name="lat" inputmode="decimal" [(ngModel)]="form.latitude" placeholder="36.8028" /></app-field>
          <app-field label="Longitude" for="lon" [error]="fields['longitude']"><input id="lon" name="lon" inputmode="decimal" [(ngModel)]="form.longitude" placeholder="10.1658" /></app-field>
        </div>
        <app-field label="Phone" for="phone" [error]="fields['phone']"><input id="phone" name="phone" [(ngModel)]="form.phone" /></app-field>
        <div class="actions">
          <button class="btn btn-primary" [disabled]="busy">{{ busy ? 'Sending…' : hospital ? 'Resubmit' : 'Register hospital' }}</button>
          @if (hospital) { <button type="button" class="btn btn-outline" (click)="editing = false">Cancel</button> }
        </div>
      </form>
    }`,
})
export class HospitalHomeComponent implements OnInit {
  private api = inject(ApiService);
  hospital: Hospital | null = null;
  loading = true; editing = false; busy = false;
  form = { name: '', address: '', latitude: '' as string | number, longitude: '' as string | number, phone: '' };
  error = ''; fields: Record<string, string> = {};

  async ngOnInit() {
    try { this.hospital = await this.api.get<Hospital>('/hospitals/mine'); }
    catch (e: any) { if (e.status !== 404) this.error = e.message; } finally { this.loading = false; }
  }

  async submit() {
    this.error = ''; this.fields = {}; this.busy = true;
    const lat = parseFloat(String(this.form.latitude)), lon = parseFloat(String(this.form.longitude));
    const body = { ...this.form, latitude: Number.isNaN(lat) ? null : lat, longitude: Number.isNaN(lon) ? null : lon };
    try {
      this.hospital = await this.api.request<Hospital>(this.hospital ? '/hospitals/mine' : '/hospitals', { method: this.hospital ? 'PUT' : 'POST', body });
      this.editing = false;
    } catch (e: any) { this.error = e.message; this.fields = e.fields || {}; } finally { this.busy = false; }
  }

  startEdit() {
    const h = this.hospital!;
    this.form = { name: h.name, address: h.address, latitude: h.latitude, longitude: h.longitude, phone: h.phone };
    this.editing = true;
  }
}
