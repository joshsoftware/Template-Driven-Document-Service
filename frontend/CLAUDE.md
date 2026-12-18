# Frontend: notes for Claude

React 19 + TypeScript (strict) + Vite 8 app in `frontend/`; npm only. See README.md for commands and layout.

## Before finishing any change

`npm run typecheck && npm run lint && npm test && npm run build` must all pass.

## Conventions

- **HTTP:** services call the typed helpers in `@/api/http` (`GET<TRes>`, `POST<TReq, TRes>`), never axios directly. URLs come from `@/constants/endPoints`.
- **Auth:** the token is set once at login with `setAuthToken(axiosInstance, token)` and kept in memory only (never localStorage). Logout: `clearAuthToken`, `queryClient.clear()`, `resetAllStores()`.
- **Errors:** every failed request is an `ApiError` (`kind`, `status`, `ref` = backend request id, `errorCode`, `fieldErrors`). Show users `toSafeView(error, t)` or a feature's own i18n message per `errorCode`; never `error.message` or raw backend text.
- **401:** only a request that carried a token ends the session; a failed login (401 `INVALID_CREDENTIALS`) does not.
- **Server state** in TanStack Query; **client state** shared across routes in a Zustand store under `src/stores/` (add it to `resetAllStores`); everything else is component state.
- **Forms:** React Hook Form + Zod schema in the feature's `utils.ts`; form types come from `z.infer`. Schema messages are i18n keys.
- **Routes:** every signed-in page is wrapped in `<ProtectedRoute permission="...">`; permissions per backend role are in `@/constants/permissions`. The backend checks every call again.
- **Text:** all user-facing strings go through `t()` (`src/i18n/translations/en.json`, a namespace per feature).
- **Types:** API request/response shapes are interfaces in the feature's `types.ts`, matching the backend DTOs; no `any`.
- **Assets:** imported files under `src/assets/`, rendered with `components/common/Image`; fixed-URL files in `public/`.

## Tests

One per layer, in the feature's `__tests__/`: schema (`utils.test.ts`), service (mock `@/api/axiosInstance`), hook (mock the service, `createWrapper`), component (mock the service, `renderWithProviders`, query by label or role).
