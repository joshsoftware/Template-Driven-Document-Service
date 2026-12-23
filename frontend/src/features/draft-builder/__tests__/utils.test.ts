import { describe, expect, it } from 'vitest';
import {
  DESCRIPTION_MAX_LENGTH,
  detailsSchema,
  stepStatusesOf,
  templateStageOf,
  toSaveRequest,
} from '../utils';
import { DRAFT } from './draftFixture';

describe('detailsSchema', () => {
  it('allows an empty description and one at the limit', () => {
    expect(detailsSchema.safeParse({ description: '' }).success).toBe(true);
    const atLimit = 'a'.repeat(DESCRIPTION_MAX_LENGTH);
    expect(detailsSchema.safeParse({ description: atLimit }).success).toBe(true);
  });

  it('rejects a description over the limit', () => {
    const result = detailsSchema.safeParse({ description: 'a'.repeat(DESCRIPTION_MAX_LENGTH + 1) });
    expect(result.error?.issues[0]?.message).toBe('draftBuilder.validation.descriptionTooLong');
  });
});

describe('toSaveRequest', () => {
  it('sends the unchanged parts too, so saving does not erase them', () => {
    expect(toSaveRequest(DRAFT, { description: 'New' })).toEqual({
      description: 'New',
      templateHtml: DRAFT.templateHtml,
      mapping: DRAFT.mapping,
      contract: DRAFT.contract,
      lockVersion: 3,
    });
  });

  it('can clear a part', () => {
    expect(toSaveRequest(DRAFT, { description: null }).description).toBeNull();
  });
});

describe('templateStageOf', () => {
  it('shows a draft with a review comment as sent back, only while in progress', () => {
    expect(templateStageOf({ stage: 'IN_PROGRESS' })).toBe('DRAFT');
    expect(templateStageOf({ stage: 'IN_PROGRESS', reviewComment: 'Fix it' })).toBe('SENT_BACK');
    expect(templateStageOf({ stage: 'IN_REVIEW', reviewComment: 'Fix it' })).toBe('IN_REVIEW');
  });
});

describe('stepStatusesOf', () => {
  it('follows the stored checks', () => {
    const statuses = stepStatusesOf(DRAFT);
    expect(statuses.design?.needsAttention).toBe(false);
    expect(statuses.mapFields?.needsAttention).toBe(true);
  });

  it('flags a missing description, and says when a part is not added yet', () => {
    const statuses = stepStatusesOf({ ...DRAFT, description: undefined, templateHtml: undefined });
    expect(statuses.details?.needsAttention).toBe(true);
    expect(statuses.design?.labelKey).toBe('draftBuilder.stepStatus.notAdded');
  });
});
