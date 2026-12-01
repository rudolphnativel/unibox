import { Routes } from '@angular/router';

export const inboxRoutes: Routes = [
  {
    path: '',
    title: 'Inbox · Unibox',
    loadComponent: () => import('../../shared/ui/page-placeholder').then((m) => m.PagePlaceholder),
    data: { title: 'Inbox', description: 'Messages from every connected mailbox.' },
  },
];
