import { Access, adminOnly, anyUser, teamManagers } from './access';

const admin: Access = { admin: true, projectRoles: [] };
const projectManager: Access = { admin: false, projectRoles: ['DEVELOPER', 'PROJECT_MANAGER'] };
const developer: Access = { admin: false, projectRoles: ['DEVELOPER'] };

describe('access rules', () => {
  it('lets every signed-in user see what anyone may see', () => {
    expect([admin, projectManager, developer].every(anyUser)).toBe(true);
  });

  it('keeps the users page for administrators', () => {
    expect(adminOnly(admin)).toBe(true);
    expect(adminOnly(projectManager)).toBe(false);
  });

  it('shows the teams list to an administrator or a project manager only', () => {
    expect(teamManagers(admin)).toBe(true);
    expect(teamManagers(projectManager)).toBe(true);
    expect(teamManagers(developer)).toBe(false);
  });
});
