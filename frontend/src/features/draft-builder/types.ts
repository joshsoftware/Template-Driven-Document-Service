import type { DraftStage } from '@/constants/draftStages';
import type { ApiResponse } from '@/types/api';

// Backend VerificationStatus
export type VerificationStatus = 'PASS' | 'FAIL';

// A JSON document such as mapping.json; the app passes it through unchanged
export type JsonObject = Record<string, unknown>;

// Backend VerificationDTO
export interface IDraftVerification {
  templateHtml?: VerificationStatus | null;
  mapping?: VerificationStatus | null;
  contract?: VerificationStatus | null;
}

// Backend SourceVersionDTO: the version a draft was copied from
export interface ISourceVersion {
  templateId: string;
  version: number;
}

// Backend DraftResponseDTO, the parts the builder uses; empty parts are left out of the response
export interface IDraft {
  draftId: string;
  templateId: string;
  description?: string;
  templateHtml?: string;
  mapping?: JsonObject;
  contract?: JsonObject;
  stage: DraftStage;
  lockVersion: number;
  verification?: IDraftVerification;
  sourceVersion?: ISourceVersion;
  expectedVersion?: number;
  reviewComment?: string;
  updatedAt: string;
}

export type IDraftResponse = ApiResponse<IDraft>;

// Backend SaveDraftRequestDTO: replaces the whole draft, so a part sent as null is erased
export interface ISaveDraftRequest {
  description: string | null;
  templateHtml: string | null;
  mapping: JsonObject | null;
  contract: JsonObject | null;
  lockVersion: number;
}

// The parts a step can change
export type IDraftChanges = Partial<Omit<ISaveDraftRequest, 'lockVersion'>>;
