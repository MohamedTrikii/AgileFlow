import { Routes } from '@angular/router';
import { Shell } from './layout/shell/shell';

export const routes: Routes = [
  {
    path: 'login',
    title: 'Sign in · AgileFlow',
    loadComponent: () => import('./features/auth/login/login').then((m) => m.Login),
  },
  {
    path: '',
    component: Shell,
    children: [
      {
        path: '',
        title: 'Dashboard · AgileFlow',
        loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.Dashboard),
      },
      {
        path: 'users',
        title: 'Users · AgileFlow',
        loadComponent: () => import('./features/users/users-page').then((m) => m.UsersPage),
      },
      {
        path: 'teams',
        title: 'Teams · AgileFlow',
        loadComponent: () => import('./features/teams/teams-page').then((m) => m.TeamsPage),
      },
      {
        path: 'teams/:teamId',
        title: 'Team members · AgileFlow',
        loadComponent: () =>
          import('./features/teams/team-members-page').then((m) => m.TeamMembersPage),
      },
      {
        path: '**',
        title: 'Not found · AgileFlow',
        loadComponent: () => import('./features/not-found/not-found').then((m) => m.NotFound),
      },
    ],
  },
];
