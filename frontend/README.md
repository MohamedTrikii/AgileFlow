# AgileFlow — frontend

Angular 21 (standalone components, signals, zoneless) · TypeScript strict · Angular Material 3 · Tailwind CSS 4 (utilities only) · ESLint (angular-eslint) · Prettier · Vitest.

## Structure
```
src/app
├── core/api/        # ApiService (HttpClient + environment.apiUrl), ApiError helpers
├── layout/shell/    # app shell: collapsible sidebar (drawer on mobile), header
└── features/        # one folder per feature (dashboard, projects, …)
```

## Commands
```bash
npm ci
npm start            # http://localhost:4200, calls the API at http://localhost:8080/api
npm run lint
npm run test:ci      # unit tests, headless (Vitest + jsdom)
npm run build        # production build in dist/agileflow (calls /api on the same origin)
npm run format       # Prettier
```

`environment.development.ts` is used by `ng serve`; `environment.ts` (production) calls `/api`, which nginx proxies to the backend in Docker.

> **Windows:** run the tests from a path with an uppercase drive letter (`C:\AgileFlow\frontend`, not `c:\…`); Vitest loads its runner twice otherwise and reports "failed to find the runner".

## Styling
- Angular Material theme and design tokens (`--af-*` CSS variables) in `src/styles.scss`.
- Tailwind is loaded from `src/tailwind.css` **without preflight**, so it does not reset Material's styles. Use it for layout and spacing utilities.
