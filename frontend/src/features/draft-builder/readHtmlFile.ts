import { readUtf8File } from '@/lib/utils/readUtf8File';

export const HTML_FILE_ACCEPT = '.html,.htm';
// Backend AdminProperties.maxHtmlBytes
export const HTML_MAX_BYTES = 512 * 1024;

type HtmlFileResult = { html: string } | { errorKey: string };

// Only what can be told before upload; the rules on the content are the backend's
export async function readHtmlFile(file: File): Promise<HtmlFileResult> {
  if (!/\.html?$/i.test(file.name)) return { errorKey: 'draftBuilder.design.fileErrors.type' };
  if (file.size > HTML_MAX_BYTES) return { errorKey: 'draftBuilder.design.fileErrors.tooLarge' };
  try {
    const html = await readUtf8File(file);
    return html.trim() ? { html } : { errorKey: 'draftBuilder.design.fileErrors.empty' };
  } catch {
    return { errorKey: 'draftBuilder.design.fileErrors.unreadable' };
  }
}
