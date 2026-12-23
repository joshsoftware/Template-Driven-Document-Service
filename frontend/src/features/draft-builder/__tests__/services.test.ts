import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('@/api/axiosInstance', () => ({
  default: { get: vi.fn(), post: vi.fn(), put: vi.fn(), patch: vi.fn(), delete: vi.fn() },
}));

import axiosInstance from '@/api/axiosInstance';
import { BUILDER_ENDPOINTS, DRAFT_ENDPOINTS } from '@/constants/endPoints';
import {
  checkHtmlService,
  discardDraftService,
  getDraftService,
  saveDraftService,
} from '../services';
import { toSaveRequest } from '../utils';
import { DRAFT, draftResponse } from './draftFixture';

const DRAFT_URL = DRAFT_ENDPOINTS.DRAFT('draft-1');

describe('draft services', () => {
  beforeEach(() => vi.clearAllMocks());

  it('GETs a draft', async () => {
    vi.mocked(axiosInstance.get).mockResolvedValueOnce({ data: draftResponse() });
    await expect(getDraftService('draft-1')).resolves.toEqual(draftResponse());
    expect(axiosInstance.get).toHaveBeenCalledWith(DRAFT_URL, { params: undefined });
  });

  it('PUTs the whole draft', async () => {
    vi.mocked(axiosInstance.put).mockResolvedValueOnce({ data: draftResponse() });
    const payload = toSaveRequest(DRAFT, {});
    await saveDraftService('draft-1', payload);
    expect(axiosInstance.put).toHaveBeenCalledWith(DRAFT_URL, payload, undefined);
  });

  it('DELETEs a draft', async () => {
    vi.mocked(axiosInstance.delete).mockResolvedValueOnce({ data: { data: null } });
    await discardDraftService('draft-1');
    expect(axiosInstance.delete).toHaveBeenCalledWith(DRAFT_URL, undefined);
  });

  it('POSTs the HTML to be checked', async () => {
    vi.mocked(axiosInstance.post).mockResolvedValueOnce({ data: { data: { pass: true } } });
    const payload = { templateHtml: '<html></html>' };
    await checkHtmlService(payload);
    expect(axiosInstance.post).toHaveBeenCalledWith(
      BUILDER_ENDPOINTS.CHECK_HTML,
      payload,
      undefined,
    );
  });
});
