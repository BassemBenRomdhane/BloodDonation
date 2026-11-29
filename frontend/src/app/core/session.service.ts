import { Injectable, signal } from '@angular/core';
import { Session } from './models';

const KEY = 'bdc.session';

/** Holds the logged-in session (token + role + name) and mirrors it to localStorage. No dependencies, so the HTTP interceptor can use it. */
@Injectable({ providedIn: 'root' })
export class SessionService {
  readonly session = signal<Session | null>(this.load());

  private load(): Session | null {
    try { return JSON.parse(localStorage.getItem(KEY) ?? 'null'); } catch { return null; }
  }
  private save(s: Session | null) {
    try { s ? localStorage.setItem(KEY, JSON.stringify(s)) : localStorage.removeItem(KEY); } catch { /* ignore */ }
  }
  set(s: Session | null) { this.save(s); this.session.set(s); }
  patch(p: Partial<Session>) {
    const cur = this.session();
    if (cur) this.set({ ...cur, ...p });
  }
}
