export type SystemRole = 'ADMIN' | 'OPERATOR' | 'FINANCE';

export const SYSTEM_ROLES: readonly SystemRole[] = ['ADMIN', 'OPERATOR', 'FINANCE'];

export interface UserItem {
  readonly id: number;
  readonly email: string;
  readonly fullName: string;
  readonly role: SystemRole;
  readonly active: boolean;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface CreateUserPayload {
  readonly email: string;
  readonly password: string;
  readonly fullName: string;
  readonly role: SystemRole;
}

export interface UpdateUserPayload {
  readonly email: string;
  readonly fullName: string;
  readonly role: SystemRole;
  readonly password?: string | null;
}
