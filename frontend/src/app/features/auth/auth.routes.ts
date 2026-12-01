import { Routes } from '@angular/router';
import { guestGuard } from '../../core/auth/guards';
import { AuthLayout } from './auth-layout';

export const authRoutes: Routes = [
  {
    path: '',
    component: AuthLayout,
    children: [
      {
        path: 'login',
        title: 'Sign in · Unibox',
        canMatch: [guestGuard],
        loadComponent: () => import('./login/login').then((m) => m.Login),
      },
      {
        path: 'register',
        title: 'Create an account · Unibox',
        canMatch: [guestGuard],
        loadComponent: () => import('./register/register').then((m) => m.Register),
      },
      {
        path: 'verify-email',
        title: 'Email confirmation · Unibox',
        loadComponent: () => import('./verify-email/verify-email').then((m) => m.VerifyEmail),
      },
      {
        path: 'forgot-password',
        title: 'Forgot password · Unibox',
        loadComponent: () =>
          import('./forgot-password/forgot-password').then((m) => m.ForgotPassword),
      },
      {
        path: 'reset-password',
        title: 'New password · Unibox',
        loadComponent: () => import('./reset-password/reset-password').then((m) => m.ResetPassword),
      },
    ],
  },
];
