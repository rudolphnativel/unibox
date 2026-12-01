import { Routes } from '@angular/router';

export const composeRoutes: Routes = [
  {
    path: '',
    title: 'Compose · Unibox',
    loadComponent: () => import('../../shared/ui/page-placeholder').then((m) => m.PagePlaceholder),
    data: { title: 'Compose', description: 'Write and send a message.' },
  },
];
