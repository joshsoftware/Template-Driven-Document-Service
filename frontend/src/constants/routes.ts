export const ROUTES = {
  home: '/',
  login: '/login',
  draftBuilder: '/drafts/:draftId/*',
  forbidden: '/forbidden',
  notFound: '*',
} as const;

export const BUILDER_STEPS = ['details', 'design', 'dataFiles', 'mapFields', 'preview'] as const;
export type BuilderStep = (typeof BUILDER_STEPS)[number];

// Path segment of each step; a step without one has no page yet
export const BUILDER_STEP_PATHS: Partial<Record<BuilderStep, string>> = {
  details: 'details',
  design: 'design',
};

export function builderStepPath(draftId: string, step: BuilderStep): string | undefined {
  const segment = BUILDER_STEP_PATHS[step];
  return segment && `/drafts/${encodeURIComponent(draftId)}/${segment}`;
}
