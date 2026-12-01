import { Routes } from '@angular/router';

export const authRoutes: Routes = [
  {
    path: '',
    title: 'Login · Unibox',
    loadComponent: () => import('../../shared/ui/page-placeholder').then((m) => m.PagePlaceholder),
    data: { title: 'Login', description: 'Sign in, registration and password reset.' },
  },
];
