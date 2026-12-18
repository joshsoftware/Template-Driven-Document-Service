import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import '@/env';
import '@/i18n/i18n';
import '@fontsource-variable/plus-jakarta-sans';
import '@fontsource-variable/jetbrains-mono';
import '@/app/globals.css';
import { App } from '@/app/App';

const root = document.getElementById('root');
if (!root) throw new Error('Root element #root is missing from index.html');

createRoot(root).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
