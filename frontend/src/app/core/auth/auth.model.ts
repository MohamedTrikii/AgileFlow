export interface UserSummary {
  id: number;
  email: string;
  fullName: string;
  roles: string[];
}

export interface LoginResponse {
  accessToken: string;
  tokenType: 'Bearer';
  /** Lifetime in seconds. */
  expiresIn: number;
  user: UserSummary;
}

/** What is kept in sessionStorage between page reloads. */
export interface Session {
  accessToken: string;
  /** Epoch milliseconds. */
  expiresAt: number;
  user: UserSummary;
}

/** Account limits; the backend defines the same ones on AppUser and stays the authority. */
export const EMAIL_MAX = 254;
export const FULL_NAME_MAX = 120;
export const PASSWORD_MIN = 8;
export const PASSWORD_MAX = 128;
