import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { AuthService, homeFor } from './core/auth.service';
import { guestGuard, roleGuard } from './core/guards';
import { LayoutComponent } from './layout/layout.component';

const landing = () => {
  const u = inject(AuthService).user();
  return u ? homeFor(u.role) : '/login';
};

export const routes: Routes = [
  {
    path: '',
    component: LayoutComponent,
    children: [
      { path: '', pathMatch: 'full', redirectTo: landing },
      { path: 'login', canActivate: [guestGuard], loadComponent: () => import('./pages/login.component').then((m) => m.LoginComponent) },
      { path: 'register', canActivate: [guestGuard], loadComponent: () => import('./pages/register.component').then((m) => m.RegisterComponent) },
      { path: 'admin/hospitals', canActivate: [roleGuard('ADMIN')], loadComponent: () => import('./pages/admin-hospitals.component').then((m) => m.AdminHospitalsComponent) },
      { path: 'admin/users', canActivate: [roleGuard('ADMIN')], loadComponent: () => import('./pages/admin-users.component').then((m) => m.AdminUsersComponent) },
      { path: 'admin/requests', canActivate: [roleGuard('ADMIN')], loadComponent: () => import('./pages/admin-requests.component').then((m) => m.AdminRequestsComponent) },
      { path: 'admin/audit', canActivate: [roleGuard('ADMIN')], loadComponent: () => import('./pages/admin-audit.component').then((m) => m.AdminAuditComponent) },
      { path: 'hospital', canActivate: [roleGuard('HOSPITAL_STAFF')], loadComponent: () => import('./pages/hospital-home.component').then((m) => m.HospitalHomeComponent) },
      { path: 'hospital/requests', canActivate: [roleGuard('HOSPITAL_STAFF')], loadComponent: () => import('./pages/hospital-requests.component').then((m) => m.HospitalRequestsComponent) },
      { path: 'account', canActivate: [roleGuard('ADMIN', 'HOSPITAL_STAFF')], loadComponent: () => import('./pages/account.component').then((m) => m.AccountComponent) },
      { path: 'mobile', canActivate: [roleGuard('DONOR')], loadComponent: () => import('./pages/mobile-only.component').then((m) => m.MobileOnlyComponent) },
      { path: '**', redirectTo: landing },
    ],
  },
];
