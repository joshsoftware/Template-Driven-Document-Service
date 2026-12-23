import { z } from 'zod';
import { DRAFT_STAGE, type DraftStage } from '@/constants/draftStages';
import type { BuilderStep } from '@/constants/routes';
import type { TemplateStage } from '@/constants/templateStages';
import type { IDraft, IDraftChanges, ISaveDraftRequest, VerificationStatus } from './types';

// Matches the backend's SaveDraftRequestDTO
export const DESCRIPTION_MAX_LENGTH = 500;

// Empty is allowed while drafting; the backend asks for it only on submit
export const detailsSchema = z.object({
  description: z.string().max(DESCRIPTION_MAX_LENGTH, 'draftBuilder.validation.descriptionTooLong'),
});

export type IDetailsFormValues = z.infer<typeof detailsSchema>;

// Saving replaces the whole draft, so every part goes along with the changed ones
export function toSaveRequest(draft: IDraft, changes: IDraftChanges): ISaveDraftRequest {
  return {
    description: draft.description ?? null,
    templateHtml: draft.templateHtml ?? null,
    mapping: draft.mapping ?? null,
    contract: draft.contract ?? null,
    ...changes,
    lockVersion: draft.lockVersion,
  };
}

const TEMPLATE_STAGE_OF: Record<DraftStage, TemplateStage> = {
  IN_PROGRESS: 'DRAFT',
  IN_REVIEW: 'IN_REVIEW',
  APPROVED: 'APPROVED',
  PUBLISHED: 'ACTIVE',
};

export function templateStageOf(draft: Pick<IDraft, 'stage' | 'reviewComment'>): TemplateStage {
  if (draft.stage === DRAFT_STAGE.IN_PROGRESS && draft.reviewComment) return 'SENT_BACK';
  return TEMPLATE_STAGE_OF[draft.stage];
}

export interface StepStatus {
  labelKey: string;
  needsAttention: boolean;
}

function checkedPartStatus(
  hasContent: boolean,
  verification: VerificationStatus | null | undefined,
): StepStatus {
  if (!hasContent) return { labelKey: 'draftBuilder.stepStatus.notAdded', needsAttention: false };
  return verification === 'PASS'
    ? { labelKey: 'draftBuilder.stepStatus.checksPassed', needsAttention: false }
    : { labelKey: 'draftBuilder.stepStatus.checksFailed', needsAttention: true };
}

// Only steps whose state the backend stores have a status
export function stepStatusesOf(draft: IDraft): Partial<Record<BuilderStep, StepStatus>> {
  return {
    details: draft.description
      ? { labelKey: 'draftBuilder.stepStatus.done', needsAttention: false }
      : { labelKey: 'draftBuilder.stepStatus.descriptionNeeded', needsAttention: true },
    design: checkedPartStatus(Boolean(draft.templateHtml), draft.verification?.templateHtml),
    mapFields: checkedPartStatus(Boolean(draft.mapping), draft.verification?.mapping),
  };
}
