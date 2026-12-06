import { AccessRule, adminOnly, anyUser, teamManagers } from '../../core/auth/access';

export interface NavItem {
  label: string;
  icon: string;
  route: string;
  /** false = shown as "coming soon", not clickable. */
  enabled: boolean;
  exact?: boolean;
  /** Who sees the item; the route has the same rule in its guard (US-06). */
  visibleTo: AccessRule;
}

export const NAV_ITEMS: readonly NavItem[] = [
  {
    label: 'Dashboard',
    icon: 'space_dashboard',
    route: '/',
    enabled: true,
    exact: true,
    visibleTo: anyUser,
  },
  { label: 'Projects', icon: 'folder_open', route: '/projects', enabled: true, visibleTo: anyUser },
  {
    label: 'Backlog',
    icon: 'format_list_bulleted',
    route: '/backlog',
    enabled: false,
    visibleTo: anyUser,
  },
  {
    label: 'Sprints',
    icon: 'directions_run',
    route: '/sprints',
    enabled: false,
    visibleTo: anyUser,
  },
  { label: 'Board', icon: 'view_kanban', route: '/board', enabled: false, visibleTo: anyUser },
  { label: 'Teams', icon: 'groups', route: '/teams', enabled: true, visibleTo: teamManagers },
  { label: 'Users', icon: 'manage_accounts', route: '/users', enabled: true, visibleTo: adminOnly },
];
