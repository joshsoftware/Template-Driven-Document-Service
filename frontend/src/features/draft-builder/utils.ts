import { z } from 'zod';
import { DRAFT_STAGE, type DraftStage } from '@/constants/draftStages';
import { HTML_CHECK_RULE } from '@/constants/htmlCheckRules';
import type { BuilderStep } from '@/constants/routes';
import type { TemplateStage } from '@/constants/templateStages';
import type {
  ICheckIssue,
  IDraft,
  IDraftChanges,
  ISaveDraftRequest,
  VerificationStatus,
} from './types';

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

export interface HtmlCheck {
  rule: string;
  issues: ICheckIssue[];
  // False for a rule newer than this app: it has no translated name
  isKnown: boolean;
}

// The backend stops at the first problem when it can't read the HTML, so the other rules never ran
export function isHtmlUnreadable(issues: readonly ICheckIssue[]): boolean {
  return issues.some((issue) => issue.rule === HTML_CHECK_RULE.NOT_WELL_FORMED);
}

// One entry per rule, passed ones included, unless the HTML could not be read
export function htmlChecksOf(issues: readonly ICheckIssue[]): HtmlCheck[] {
  const knownRules: string[] = Object.values(HTML_CHECK_RULE);
  const newRules = issues.map((issue) => issue.rule).filter((rule) => !knownRules.includes(rule));
  const checks = [...knownRules, ...new Set(newRules)].map((rule) => ({
    rule,
    issues: issues.filter((issue) => issue.rule === rule),
    isKnown: knownRules.includes(rule),
  }));
  return isHtmlUnreadable(issues) ? checks.filter((check) => check.issues.length > 0) : checks;
}
