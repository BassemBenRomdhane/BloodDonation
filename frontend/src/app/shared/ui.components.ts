import { Component, input } from '@angular/core';
import { BloodRequest } from '../core/models';
import { STATUS_LABEL, URGENCIES } from './ui';

@Component({
  selector: 'app-alert', standalone: true,
  template: `@if (text()) { <div [class]="'alert alert-' + kind()" [attr.role]="kind() === 'error' ? 'alert' : 'status'">{{ text() }}</div> }`,
})
export class AlertComponent {
  kind = input<'error' | 'success' | 'info'>('error');
  text = input<string | null | undefined>('');
}

@Component({
  selector: 'app-field', standalone: true,
  template: `
    <div class="field">
      <label [attr.for]="htmlFor()">{{ label() }}</label>
      <ng-content />
      @if (error()) { <div class="field-error">{{ error() }}</div> }
    </div>`,
})
export class FieldComponent {
  label = input.required<string>();
  htmlFor = input<string | undefined>(undefined, { alias: 'for' });
  error = input<string | undefined>('');
}

@Component({
  selector: 'app-badge', standalone: true,
  template: `<span [class]="'badge badge-' + status().toLowerCase()">{{ label() }}</span>`,
})
export class BadgeComponent {
  status = input.required<string>();
  label = () => STATUS_LABEL[this.status()] ?? this.status();
}

@Component({
  selector: 'app-urgency-badge', standalone: true,
  template: `<span [class]="'badge badge-u-' + urgency().toLowerCase()">{{ label() }}</span>`,
})
export class UrgencyBadgeComponent {
  urgency = input.required<string>();
  label = () => URGENCIES.find(([v]) => v === this.urgency())?.[1] ?? this.urgency();
}

/** Open-but-past-deadline requests are shown as Expired. */
@Component({
  selector: 'app-request-status-badge', standalone: true, imports: [BadgeComponent],
  template: `<app-badge [status]="request().expired ? 'EXPIRED' : request().status" />`,
})
export class RequestStatusBadgeComponent {
  request = input.required<BloodRequest>();
}
