import { DELETE, GET, POST, PUT } from '@/api/http';
import { BUILDER_ENDPOINTS, DRAFT_ENDPOINTS } from '@/constants/endPoints';
import type { ApiResponse } from '@/types/api';
import type {
  ICheckHtmlRequest,
  ICheckHtmlResponse,
  IDraftResponse,
  ISaveDraftRequest,
} from './types';

export const getDraftService = (draftId: string): Promise<IDraftResponse> =>
  GET<IDraftResponse>(DRAFT_ENDPOINTS.DRAFT(draftId));

export const saveDraftService = (
  draftId: string,
  payload: ISaveDraftRequest,
): Promise<IDraftResponse> =>
  PUT<ISaveDraftRequest, IDraftResponse>(DRAFT_ENDPOINTS.DRAFT(draftId), payload);

export const discardDraftService = (draftId: string): Promise<ApiResponse<null>> =>
  DELETE<ApiResponse<null>>(DRAFT_ENDPOINTS.DRAFT(draftId));

export const checkHtmlService = (payload: ICheckHtmlRequest): Promise<ICheckHtmlResponse> =>
  POST<ICheckHtmlRequest, ICheckHtmlResponse>(BUILDER_ENDPOINTS.CHECK_HTML, payload);
