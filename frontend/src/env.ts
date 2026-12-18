import { z } from 'zod';

// Every VITE_* variable the app reads, checked once at boot: a missing or malformed value fails fast
const envSchema = z.object({
  VITE_API_BASE_URL: z.url(),
  VITE_API_TIMEOUT_MS: z.coerce.number().int().positive().default(30_000),
  VITE_AUTH_HEADER_NAME: z.string().min(1).default('Authorization'),
  VITE_SENTRY_DSN: z.string().optional(),
  VITE_IDLE_TIMEOUT_MS: z.coerce.number().int().positive().default(900_000),
  VITE_SENSITIVE_IDLE_TIMEOUT_MS: z.coerce.number().int().positive().default(300_000),
  VITE_FEATURE_FLAGS_PROVIDER: z.enum(['local', 'growthbook', 'unleash']).default('local'),
});

export type Env = z.infer<typeof envSchema>;

function parseEnv(): Env {
  const result = envSchema.safeParse(import.meta.env);
  if (!result.success) {
    // Names only: values may be secrets
    const names = result.error.issues.map((issue) => issue.path.join('.')).join(', ');
    throw new Error(`Invalid environment configuration: ${names}. See .env.local.sample.`);
  }
  return result.data;
}

export const env: Env = parseEnv();
