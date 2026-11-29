import { Injectable, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { ApiService } from './api.service';
import { Role, Session } from './models';
import { SessionService } from './session.service';

export const homeFor = (role: Role) =>
  role === 'ADMIN' ? '/admin/hospitals' : role === 'HOSPITAL_STAFF' ? '/hospital' : '/mobile';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private api = inject(ApiService);
  private store = inject(SessionService);
  private router = inject(Router);

  readonly user = computed(() => this.store.session());

  async login(email: string, password: string): Promise<Session> {
    const s = await this.api.post<Session>('/auth/login', { email, password });
    if (s.role === 'DONOR') {
      throw { message: 'Donor accounts use the mobile app. This website is for hospital staff and administrators.', fields: {}, status: 403 };
    }
    this.store.set(s);
    return s;
  }

  logout() { this.store.set(null); this.router.navigateByUrl('/login'); }

  /** Merge changed fields (e.g. the name after editing the account) into the stored session. */
  updateSession(patch: Partial<Session>) { this.store.patch(patch); }
}
