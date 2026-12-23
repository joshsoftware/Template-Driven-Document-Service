// Cache keys, most general part first: invalidating a prefix covers everything below it
export const draftKeys = {
  all: ['drafts'] as const,
  lists: () => [...draftKeys.all, 'list'] as const,
  details: () => [...draftKeys.all, 'detail'] as const,
  detail: (draftId: string) => [...draftKeys.details(), draftId] as const,
};

export const builderKeys = {
  all: ['builder'] as const,
  // sourceId names the HTML version: the HTML itself is too large for a key
  htmlCheck: (sourceId: string) => [...builderKeys.all, 'html-check', sourceId] as const,
};
