import { Component, EventEmitter, Input, OnDestroy, OnInit, Output, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { BloodRequest, Hospital, HospitalOffer } from '../core/models';
import { BLOOD_GROUPS, URGENCIES, fmtDate, todayISO } from '../shared/ui';
import { AlertComponent, FieldComponent, RequestStatusBadgeComponent, UrgencyBadgeComponent } from '../shared/ui.components';

/** Donors who answered one request: accepted ones show phone, map and the "Confirm donation" action. */
@Component({
  selector: 'app-donor-offers', standalone: true,
  imports: [FormsModule],
  template: `
    <div class="offers small">
      @if (offers.length > 0) {
        <div class="muted">{{ offers.length }} donor{{ offers.length > 1 ? 's' : '' }} alerted · {{ accepted.length }} accepted · {{ declined }} declined</div>
      }
      @for (o of accepted; track o.id) {
        <div>
          ✅ <b>{{ o.donorName }}</b> accepted{{ o.donorPhone ? ' · ' + o.donorPhone : '' }}{{ answeredIn(o) }}
          @if (o.donationConfirmed) {
            <span class="badge badge-fulfilled" style="margin-left: 8px">Donation confirmed</span>
          } @else {
            <span class="confirm-donation">
              <input type="date" [max]="today" [attr.aria-label]="'Donation date for ' + o.donorName"
                     [ngModel]="dates[o.id] ?? today" (ngModelChange)="dates[o.id] = $event" />
              <button type="button" class="btn btn-primary btn-sm" (click)="confirm.emit({ offer: o, date: dates[o.id] ?? today })">Confirm donation</button>
            </span>
          }
          @if (o.donorLatitude != null) {
            <details>
              <summary>Show donor location</summary>
              <iframe class="offer-map" [title]="'Location of ' + o.donorName" loading="lazy" [src]="mapEmbed(o)"></iframe>
              <a [href]="'https://www.google.com/maps?q=' + o.donorLatitude + ',' + o.donorLongitude" target="_blank" rel="noreferrer">Open in Google Maps</a>
            </details>
          }
        </div>
      }
      @if (open && accepted.length === 0) {
        <div class="muted">
          {{ waiting ? 'Waiting for a donor to answer…' : offers.length ? 'No donor available right now.' : 'No matching donor with a saved location yet.' }}
          @if (declined > 0) { ({{ declined }} declined) }
        </div>
      }
    </div>`,
})
export class DonorOffersComponent {
  private sanitizer = inject(DomSanitizer);
  @Input() offers: HospitalOffer[] = [];
  @Input() open = false;
  @Output() confirm = new EventEmitter<{ offer: HospitalOffer; date: string }>();

  today = todayISO();
  dates: Partial<Record<number, string>> = {};
  private maps = new Map<string, SafeResourceUrl>(); // cached so the iframe is not reloaded on every change detection

  get accepted() { return this.offers.filter((o) => o.status === 'ACCEPTED'); }
  get declined() { return this.offers.filter((o) => o.status === 'DECLINED').length; }
  get waiting() { return this.offers.some((o) => o.status === 'PENDING'); }

  /** US18: how long the donor took to answer, e.g. " · answered in 12 min". */
  answeredIn(o: HospitalOffer): string {
    if (!o.respondedAt || !o.createdAt) return '';
    const min = Math.max(0, Math.round((new Date(o.respondedAt).getTime() - new Date(o.createdAt).getTime()) / 60000));
    return min < 1 ? ' · answered in under 1 min' : min < 60 ? ` · answered in ${min} min` : ` · answered in ${Math.floor(min / 60)} h ${min % 60} min`;
  }

  mapEmbed(o: HospitalOffer): SafeResourceUrl {
    const url = `https://maps.google.com/maps?q=${o.donorLatitude},${o.donorLongitude}&z=15&output=embed`;
    let safe = this.maps.get(url);
    if (!safe) { safe = this.sanitizer.bypassSecurityTrustResourceUrl(url); this.maps.set(url, safe); }
    return safe;
  }
}

const EMPTY = { bloodGroup: '', unitsNeeded: 1 as number | string, urgency: 'NORMAL', neededBy: '', notes: '' };
const FILTERS: [string, string][] = [['ALL', 'All'], ['OPEN', 'Open'], ['FULFILLED', 'Fulfilled'], ['CANCELLED', 'Cancelled']];

@Component({
  selector: 'app-hospital-requests', standalone: true,
  imports: [FormsModule, RouterLink, AlertComponent, FieldComponent, RequestStatusBadgeComponent, UrgencyBadgeComponent, DonorOffersComponent],
  template: `
    @if (hospital === undefined) { <p class="muted">Loading…</p> } @else {
      <div class="page-head">
        <div>
          <h1>Blood requests</h1>
          <p class="muted">Publish the blood your patients need. Donors are notified in the mobile app.</p>
        </div>
        @if (verified && !form) { <button class="btn btn-primary" (click)="openForm(null)">+ New request</button> }
      </div>

      <app-alert [text]="error" />
      <app-alert kind="success" [text]="notice" />
      @if (!hospital) {
        <div class="alert alert-info" role="status">You have not registered a hospital yet. <a routerLink="/hospital">Register your hospital</a> first.</div>
      } @else if (!verified) {
        <div class="alert alert-info" role="status">
          Your hospital is <b>{{ hospital.status === 'PENDING' ? 'waiting for verification' : 'rejected' }}</b>. You can publish blood requests once an administrator has verified it.
          <a routerLink="/hospital">View status</a>
        </div>
      }

      @if (form) {
        <form class="card" (ngSubmit)="submit()">
          <h2>{{ editingId ? 'Edit request' : 'New blood request' }}</h2>
          <app-field label="Blood group" [error]="fields['bloodGroup']">
            <div class="groups">
              @for (g of bloodGroups; track g[0]) {
                <button type="button" [class.on]="form.bloodGroup === g[0]" (click)="form.bloodGroup = g[0]">{{ g[1] }}</button>
              }
            </div>
          </app-field>
          <div class="row2">
            <app-field label="Units needed" for="units" [error]="fields['unitsNeeded']">
              <input id="units" name="units" type="number" min="1" max="50" [(ngModel)]="form.unitsNeeded" />
            </app-field>
            <app-field label="Needed by" for="needed" [error]="fields['neededBy']">
              <input id="needed" name="needed" type="date" [min]="today" [(ngModel)]="form.neededBy" />
            </app-field>
          </div>
          <app-field label="Urgency">
            <div class="segmented three">
              @for (u of urgencies; track u[0]) {
                <button type="button" [class]="(form.urgency === u[0] ? 'on ' : '') + 'u-' + u[0].toLowerCase()" (click)="form.urgency = u[0]">{{ u[1] }}</button>
              }
            </div>
          </app-field>
          <app-field label="Notes (optional)" for="notes" [error]="fields['notes']">
            <textarea id="notes" name="notes" rows="3" maxlength="500" [(ngModel)]="form.notes" placeholder="Context for donors: ward, surgery, contact person…"></textarea>
          </app-field>
          <div class="actions">
            <button class="btn btn-primary" [disabled]="busy">{{ busy ? 'Saving…' : editingId ? 'Save changes' : 'Publish request' }}</button>
            <button type="button" class="btn btn-outline" (click)="form = null; editingId = null">Cancel</button>
          </div>
        </form>
      }

      @if (hospital) {
        <div class="tabs" role="tablist">
          @for (f of filters; track f[0]) {
            <button role="tab" [attr.aria-selected]="filter === f[0]" [class.on]="filter === f[0]" (click)="filter = f[0]">
              {{ f[1] }} <span>{{ count(f[0]) }}</span>
            </button>
          }
        </div>
        @if (shown.length === 0) { <div class="empty">{{ list.length === 0 ? 'No blood request yet.' : 'No request in this category.' }}</div> }
        @for (r of shown; track r.id) {
          <article class="req" [class.closed]="!(r.status === 'OPEN' && !r.expired)">
            <div class="bg" [attr.aria-label]="'Blood group ' + r.bloodGroupLabel">{{ r.bloodGroupLabel }}</div>
            <div class="req-body">
              <div class="req-title">
                <b>{{ r.unitsNeeded }} unit{{ r.unitsNeeded > 1 ? 's' : '' }}</b>
                <app-urgency-badge [urgency]="r.urgency" />
                <app-request-status-badge [request]="r" />
              </div>
              <div class="muted small">Needed by {{ fmtDate(r.neededBy) }} · published {{ fmtDate(r.createdAt) }}</div>
              @if (r.notes) { <p class="req-notes">{{ r.notes }}</p> }
              @if (r.cancelledByAdmin) { <p class="small err-text">Cancelled by an administrator: {{ r.cancelReason }}</p> }
              @if (!r.cancelledByAdmin && r.cancelReason) { <p class="small muted">{{ r.cancelReason }}</p> }
              <app-donor-offers [offers]="offersOf(r.id)" [open]="r.status === 'OPEN'" (confirm)="confirmDonation($event.offer, $event.date)" />
            </div>
            @if (r.status === 'OPEN') {
              <div class="req-actions">
                <button class="btn btn-outline btn-sm" (click)="openForm(r)">Edit</button>
                <button class="btn btn-primary btn-sm" (click)="close(r, 'FULFILLED')">Mark fulfilled</button>
                <button class="btn btn-outline btn-sm" (click)="close(r, 'CANCELLED')">Cancel</button>
              </div>
            }
          </article>
        }
      }
    }`,
})
export class HospitalRequestsComponent implements OnInit, OnDestroy {
  private api = inject(ApiService);
  fmtDate = fmtDate; bloodGroups = BLOOD_GROUPS; urgencies = URGENCIES; filters = FILTERS; today = todayISO();

  hospital: Hospital | null | undefined = undefined; // undefined = loading, null = none
  list: BloodRequest[] = [];
  offers: HospitalOffer[] = [];
  filter = 'ALL';
  form: typeof EMPTY | null = null;                   // null = form closed
  editingId: number | null = null;
  error = ''; notice = ''; fields: Record<string, string> = {}; busy = false;
  private timer?: ReturnType<typeof setInterval>;

  get verified() { return this.hospital?.status === 'VERIFIED'; }
  get shown() { return this.list.filter((r) => this.filter === 'ALL' || r.status === this.filter); }
  count = (v: string) => (v === 'ALL' ? this.list.length : this.list.filter((r) => r.status === v).length);
  offersOf = (id: number) => this.offers.filter((o) => o.requestId === id);

  ngOnInit() { this.load(); this.timer = setInterval(() => this.load(), 10000); }
  ngOnDestroy() { clearInterval(this.timer); }

  async load() {
    try {
      this.hospital = await this.api.get<Hospital>('/hospitals/mine').catch((e) => { if (e.status === 404) return null; throw e; });
      this.list = await this.api.get('/hospitals/requests');
      this.offers = await this.api.get('/hospitals/requests/offers');
    } catch (e: any) { this.error = e.message; if (this.hospital === undefined) this.hospital = null; }
  }

  openForm(r: BloodRequest | null) {
    this.error = ''; this.fields = {}; this.notice = '';
    this.editingId = r?.id ?? null;
    this.form = r ? { bloodGroup: r.bloodGroup, unitsNeeded: r.unitsNeeded, urgency: r.urgency, neededBy: r.neededBy, notes: r.notes ?? '' } : { ...EMPTY };
  }

  async submit() {
    if (!this.form) return;
    this.error = ''; this.fields = {}; this.busy = true;
    const f = this.form;
    const body = { ...f, bloodGroup: f.bloodGroup || null, unitsNeeded: f.unitsNeeded === '' || f.unitsNeeded == null ? null : Number(f.unitsNeeded), neededBy: f.neededBy || null };
    try {
      await this.api.request(this.editingId ? `/hospitals/requests/${this.editingId}` : '/hospitals/requests', { method: this.editingId ? 'PUT' : 'POST', body });
      this.notice = this.editingId ? 'Request updated.' : 'Your blood request is now published.';
      this.form = null; this.editingId = null; await this.load();
    } catch (e: any) { this.error = e.message; this.fields = e.fields || {}; } finally { this.busy = false; }
  }

  async close(r: BloodRequest, status: 'FULFILLED' | 'CANCELLED') {
    if (!window.confirm(status === 'FULFILLED' ? 'Mark this request as fulfilled?' : 'Cancel this request?')) return;
    this.error = ''; this.notice = '';
    try { await this.api.patch(`/hospitals/requests/${r.id}/status`, { status }); await this.load(); }
    catch (e: any) { this.error = e.message; }
  }

  /** The hospital confirms that a donor who accepted really gave blood (backend closes the request once the units are reached). */
  async confirmDonation(offer: HospitalOffer, date: string) {
    this.error = ''; this.notice = '';
    try {
      await this.api.post(`/hospitals/offers/${offer.id}/confirm-donation`, { donationDate: date || null });
      this.notice = `Donation by ${offer.donorName} confirmed.`;
      await this.load();
    } catch (e: any) { this.error = e.message; }
  }
}
