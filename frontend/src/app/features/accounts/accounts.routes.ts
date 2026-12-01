import { Routes } from '@angular/router';

export const accountsRoutes: Routes = [
  {
    path: '',
    title: 'Accounts · Unibox',
    loadComponent: () => import('../../shared/ui/page-placeholder').then((m) => m.PagePlaceholder),
    data: { title: 'Accounts', description: 'Connect and manage mail accounts.' },
  },
];
