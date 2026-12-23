// Backend DraftTemplateStage: where a draft is in the review workflow
export const DRAFT_STAGE = Object.freeze({
  IN_PROGRESS: 'IN_PROGRESS',
  IN_REVIEW: 'IN_REVIEW',
  APPROVED: 'APPROVED',
  PUBLISHED: 'PUBLISHED',
});

export type DraftStage = (typeof DRAFT_STAGE)[keyof typeof DRAFT_STAGE];
