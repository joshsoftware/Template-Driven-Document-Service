import type { IDraft, IDraftResponse } from '../types';

export const DRAFT: IDraft = {
  draftId: 'draft-1',
  templateId: 'savingsStatement',
  description: 'Monthly statement',
  templateHtml: '<html></html>',
  mapping: { fields: [] },
  contract: { type: 'object' },
  stage: 'IN_PROGRESS',
  lockVersion: 3,
  verification: { templateHtml: 'PASS', mapping: 'FAIL', contract: 'PASS' },
  sourceVersion: { templateId: 'savingsStatement', version: 3 },
  expectedVersion: 4,
  updatedAt: '2026-12-18T10:42:00',
};

export const draftResponse = (changes: Partial<IDraft> = {}): IDraftResponse => ({
  message: 'Draft',
  statusCode: 200,
  data: { ...DRAFT, ...changes },
});
