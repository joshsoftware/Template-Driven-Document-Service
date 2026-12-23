// Every backend URL, relative to VITE_API_BASE_URL. Admin API: backend AdminConstants.ADMIN_BASE_PATH.
const API_BASE_ADMIN = '/api/v1/admin';

export const AUTH_ENDPOINTS = Object.freeze({
  LOGIN: `${API_BASE_ADMIN}/auth/login`,
  CHANGE_PASSWORD: `${API_BASE_ADMIN}/auth/change-password`,
});

const draftPath = (draftId: string, action = ''): string =>
  `${API_BASE_ADMIN}/drafts/${encodeURIComponent(draftId)}${action}`;

export const DRAFT_ENDPOINTS = Object.freeze({
  DRAFTS: `${API_BASE_ADMIN}/drafts`,
  DRAFT: (draftId: string) => draftPath(draftId),
  PREVIEW: (draftId: string) => draftPath(draftId, '/preview'),
  DRY_RUN: (draftId: string) => draftPath(draftId, '/dry-run'),
  SUBMIT: (draftId: string) => draftPath(draftId, '/submit'),
});

export const BUILDER_ENDPOINTS = Object.freeze({
  CHECK_HTML: `${API_BASE_ADMIN}/builder/check-html`,
  MAPPING_PREVIEW: `${API_BASE_ADMIN}/builder/mapping-preview`,
  // These two are not under the admin path
  PARSE: '/api/v1/builder/parse',
  GENERATE: '/api/v1/builder/generate',
});
