/**
 * Production build (Docker): the browser calls `/api` on the same origin and nginx proxies it to
 * the backend, so the API address is never baked into the bundle.
 */
export const environment = {
  production: true,
  apiUrl: '/api',
};
