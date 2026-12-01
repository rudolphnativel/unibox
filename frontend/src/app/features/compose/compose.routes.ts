import { Routes } from '@angular/router';

export const composeRoutes: Routes = [
  {
    path: '',
    title: 'Compose · Unibox',
    loadComponent: () => import('./compose-form/compose-form').then((m) => m.ComposeForm),
  },
  {
    path: 'sent',
    title: 'Sent messages · Unibox',
    loadComponent: () => import('./sent-list/sent-list').then((m) => m.SentList),
  },
];
