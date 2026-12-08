import { Route } from '@angular/router';

export const appRoutes: Route[] = [
  {
    path: '',
    loadComponent: () =>
      import('./home/home-page').then((module) => module.HomePage),
  },
  {
    path: 'join',
    loadComponent: () =>
      import('./join/join-page').then((module) => module.JoinPage),
  },
  {
    path: 'admin',
    loadComponent: () =>
      import('./admin/admin-page').then((module) => module.AdminPage),
  },
];
