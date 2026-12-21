import { fileURLToPath, URL } from 'node:url';
import react from '@vitejs/plugin-react-swc';
import { visualizer } from 'rollup-plugin-visualizer';
import { loadEnv } from 'vite';
import { defineConfig } from 'vitest/config';

const SECURITY_HEADERS = {
  'X-Content-Type-Options': 'nosniff',
  'X-Frame-Options': 'DENY',
  'Referrer-Policy': 'strict-origin-when-cross-origin',
  'Permissions-Policy': 'geolocation=(), camera=(), microphone=()',
};

export default defineConfig(({ mode }) => {
  // BACKEND_URL is dev-only (no VITE_ prefix, so it never reaches the browser bundle)
  const env = loadEnv(mode, process.cwd(), '');
  const backendUrl = env.BACKEND_URL ?? 'http://localhost:8080';
  const analyze = process.env.npm_lifecycle_event === 'analyze';

  return {
    plugins: [
      react(),
      ...(analyze ? [visualizer({ filename: 'stats.html', gzipSize: true, open: false })] : []),
    ],
    resolve: {
      alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
    },
    server: {
      port: 5173,
      strictPort: true,
      host: 'localhost',
      headers: SECURITY_HEADERS,
      // The backend has no CORS: in dev the browser calls /api on this origin and Vite forwards it
      proxy: { '/api': { target: backendUrl, changeOrigin: true } },
    },
    preview: { headers: SECURITY_HEADERS },
    build: {
      target: 'es2022',
      sourcemap: true,
      // Vite 8 bundles with Rolldown: vendor code is split into named chunks
      rolldownOptions: {
        output: {
          codeSplitting: {
            groups: [
              {
                name: 'react',
                test: /node_modules[\\/](react|react-dom|react-router|react-router-dom|scheduler)[\\/]/,
              },
              { name: 'forms', test: /node_modules[\\/](react-hook-form|@hookform|zod)[\\/]/ },
              { name: 'i18n', test: /node_modules[\\/](i18next|react-i18next)[\\/]/ },
            ],
          },
        },
      },
    },
    test: {
      environment: 'jsdom',
      setupFiles: ['./tests/setup.ts'],
      globals: true,
      include: ['src/**/*.test.{ts,tsx}', 'tests/unit/**/*.test.{ts,tsx}'],
      env: { VITE_API_BASE_URL: 'http://localhost:5173' },
    },
  };
});
