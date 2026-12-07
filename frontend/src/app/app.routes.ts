import { Route } from '@angular/router';

export const appRoutes: Route[] = [
  {
    path: '',
    loadComponent: () =>
      import('./status/status-page').then((module) => module.StatusPage),
  },
  {
    path: 'admin',
    loadComponent: () =>
      import('./admin/admin-page').then((module) => module.AdminPage),
  },
];
