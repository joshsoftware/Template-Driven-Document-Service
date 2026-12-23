# Frontend

Admin UI for the Template-Driven Document Service, built from the repo's `bfsi-bootstrap` skill (`.claude/skills/frontend`): React 19, TypeScript, Vite, Tailwind, TanStack Query, React Router, React Hook Form + Zod, i18next and Zustand. The Java service is in `../backend`.

## Run it

```bash
cd frontend
npm install
cp .env.local.sample .env.local   # then check the values
npm run dev                       # http://localhost:5173
```

The backend must be running on `BACKEND_URL` (default `http://localhost:8080`). In dev the app calls `/api` on its own origin and Vite forwards it to the backend, so no CORS setup is needed.

## Commands

| Command                             | What it does                                                     |
| ----------------------------------- | ---------------------------------------------------------------- |
| `npm run dev`                       | Dev server with hot reload                                       |
| `npm run build`                     | Typecheck and production build into `dist/`                      |
| `npm run preview`                   | Serve the production build                                       |
| `npm test` / `npm run test:watch`   | Unit tests (Vitest + Testing Library)                            |
| `npm run test:e2e`                  | End-to-end tests (Playwright; run `npx playwright install` once) |
| `npm run lint` / `npm run lint:fix` | ESLint, no warnings allowed                                      |
| `npm run typecheck`                 | TypeScript only                                                  |
| `npm run format`                    | Prettier                                                         |
| `npm run analyze`                   | Build and write a bundle report to `stats.html`                  |

## Layout

```
src/
├── app/          App.tsx (providers), globals.css (design tokens), HomePage
├── api/          axiosInstance, typed GET/POST/... helpers, queryClient
├── assets/       images, icons and fonts imported from code (see its README)
├── components/   bfsi/ (PIIMaskedDisplay), common/ (Button, Banner, Card, form fields, DataTable, Tabs, ConfirmModal...), templates/ (StageBadge, CheckList, FileCard, DocumentPreview), ui/ (shadcn, added on demand)
├── constants/    endPoints, queryKeys, routes, permissions, draftStages, templateStages, htmlCheckRules, errorCodes, statusCodes, regex
├── features/     one folder per feature; login/ is the reference
├── hooks/        hooks shared by features (useUnsavedChangesGuard)
├── i18n/         i18next setup, translations/en.json
├── layouts/      PublicLayout, AppLayout (chrome only)
├── lib/          encryption/ (Web Crypto), http/ (axios factory, ApiError, safe errors), pii/ (masking, validators), utils/
├── routes/       route table and ProtectedRoute
├── shared/       ErrorBoundary, StatusPage
├── stores/       app-wide Zustand stores (session)
├── test-utils/   renderWithProviders, createWrapper
├── types/        shapes shared by features (ApiResponse)
├── env.ts        VITE_* variables, checked at startup
└── main.tsx
```

A new feature copies `features/login/`: `types.ts` (API shapes), `utils.ts` (Zod schema), `services.ts` (calls through `@/api/http`), `hooks/` (React Query wrappers), `components/`, `index.tsx` (the page) and `__tests__/`.
