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
