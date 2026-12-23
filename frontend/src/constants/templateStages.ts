// What the screens show for a draft or a published version. The backend has no "sent back" stage:
// that is an IN_PROGRESS draft with a review comment.
export const TEMPLATE_STAGES = [
  'DRAFT',
  'IN_REVIEW',
  'SENT_BACK',
  'APPROVED',
  'ACTIVE',
  'INACTIVE',
] as const;

export type TemplateStage = (typeof TEMPLATE_STAGES)[number];
