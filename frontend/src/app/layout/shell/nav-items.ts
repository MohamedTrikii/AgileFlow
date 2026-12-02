export interface NavItem {
  label: string;
  icon: string;
  route: string;
  /** false = shown as "coming soon", not clickable. */
  enabled: boolean;
  exact?: boolean;
}

export const NAV_ITEMS: NavItem[] = [
  { label: 'Dashboard', icon: 'space_dashboard', route: '/', enabled: true, exact: true },
  { label: 'Projects', icon: 'folder_open', route: '/projects', enabled: false },
  { label: 'Backlog', icon: 'format_list_bulleted', route: '/backlog', enabled: false },
  { label: 'Sprints', icon: 'directions_run', route: '/sprints', enabled: false },
  { label: 'Board', icon: 'view_kanban', route: '/board', enabled: false },
  { label: 'Teams', icon: 'groups', route: '/teams', enabled: true },
  { label: 'Users', icon: 'manage_accounts', route: '/users', enabled: true },
];
