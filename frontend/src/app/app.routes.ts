import { Routes } from '@angular/router';
import { adminOnly, teamManagers } from './core/auth/access';
import { accessGuard, authGuard, guestGuard } from './core/auth/guards';
import { Shell } from './layout/shell/shell';

export const routes: Routes = [
  {
    path: 'login',
    title: 'Sign in · AgileFlow',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/login/login').then((m) => m.Login),
  },
  {
    path: '',
    component: Shell,
    canActivate: [authGuard],
    canActivateChild: [authGuard],
    children: [
      {
        path: '',
        title: 'Dashboard · AgileFlow',
        loadComponent: () => import('./features/dashboard/dashboard').then((m) => m.Dashboard),
      },
      {
        path: 'projects',
        title: 'Projects · AgileFlow',
        loadComponent: () =>
          import('./features/projects/project-list/project-list').then((m) => m.ProjectList),
      },
      {
        path: 'projects/new',
        title: 'New project · AgileFlow',
        loadComponent: () =>
          import('./features/projects/project-form/project-form').then((m) => m.ProjectFormPage),
      },
      {
        path: 'projects/:id',
        title: 'Project · AgileFlow',
        loadComponent: () =>
          import('./features/projects/project-detail/project-detail').then((m) => m.ProjectDetail),
      },
      {
        path: 'projects/:id/backlog',
        title: 'Backlog · AgileFlow',
        loadComponent: () => import('./features/backlog/backlog-page').then((m) => m.BacklogPage),
      },
      {
        path: 'projects/:id/planning',
        title: 'Planning · AgileFlow',
        loadComponent: () =>
          import('./features/planning/planning-page').then((m) => m.PlanningPage),
      },
      {
        path: 'projects/:id/sprints/:sprintId',
        title: 'Sprint · AgileFlow',
        loadComponent: () => import('./features/planning/sprint-page').then((m) => m.SprintPage),
      },
      {
        path: 'projects/:id/board',
        title: 'Board · AgileFlow',
        loadComponent: () => import('./features/board/board-page').then((m) => m.BoardPage),
      },
      {
        path: 'projects/:id/dashboard',
        title: 'Project dashboard · AgileFlow',
        loadComponent: () =>
          import('./features/project-dashboard/project-dashboard-page').then(
            (m) => m.ProjectDashboardPage,
          ),
      },
      {
        path: 'projects/:id/edit',
        title: 'Edit project · AgileFlow',
        loadComponent: () =>
          import('./features/projects/project-form/project-form').then((m) => m.ProjectFormPage),
      },
      {
        path: 'users',
        title: 'Users · AgileFlow',
        canActivate: [accessGuard(adminOnly)],
        loadComponent: () => import('./features/users/users-page').then((m) => m.UsersPage),
      },
      {
        path: 'teams',
        title: 'Teams · AgileFlow',
        canActivate: [accessGuard(teamManagers)],
        loadComponent: () => import('./features/teams/teams-page').then((m) => m.TeamsPage),
      },
      {
        path: 'teams/:teamId',
        title: 'Team members · AgileFlow',
        loadComponent: () =>
          import('./features/teams/team-members-page').then((m) => m.TeamMembersPage),
      },
      {
        path: 'forbidden',
        title: 'Access denied · AgileFlow',
        loadComponent: () => import('./features/forbidden/forbidden').then((m) => m.Forbidden),
      },
      {
        path: '**',
        title: 'Not found · AgileFlow',
        loadComponent: () => import('./features/not-found/not-found').then((m) => m.NotFound),
      },
    ],
  },
];
