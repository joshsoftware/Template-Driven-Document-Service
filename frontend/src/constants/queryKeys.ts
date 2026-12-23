// Cache keys, most general part first: invalidating a prefix covers everything below it
export const draftKeys = {
  all: ['drafts'] as const,
  lists: () => [...draftKeys.all, 'list'] as const,
  details: () => [...draftKeys.all, 'detail'] as const,
  detail: (draftId: string) => [...draftKeys.details(), draftId] as const,
};
