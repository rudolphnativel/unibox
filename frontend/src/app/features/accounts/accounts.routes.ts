import { Routes } from '@angular/router';

export const accountsRoutes: Routes = [
  {
    path: '',
    title: 'Accounts · Unibox',
    loadComponent: () => import('./account-list/account-list').then((m) => m.AccountList),
  },
  {
    path: 'new',
    title: 'Add an account · Unibox',
    loadComponent: () => import('./account-form/account-form').then((m) => m.AccountForm),
  },
  {
    path: ':id',
    title: 'Edit the account · Unibox',
    loadComponent: () => import('./account-form/account-form').then((m) => m.AccountForm),
  },
];
