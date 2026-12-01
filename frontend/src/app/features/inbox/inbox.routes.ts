import { Routes } from '@angular/router';

export const inboxRoutes: Routes = [
  {
    path: '',
    title: 'Inbox · Unibox',
    loadComponent: () => import('./message-list/message-list').then((m) => m.MessageList),
  },
  {
    path: ':id',
    title: 'Message · Unibox',
    loadComponent: () => import('./message-view/message-view').then((m) => m.MessageView),
  },
];
