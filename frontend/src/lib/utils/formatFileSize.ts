const BYTES_PER_KB = 1024;

// "18 KB", "1.5 MB"; anything under 1 KB shows as "1 KB"
export function formatFileSize(bytes: number): string {
  const kilobytes = Math.max(1, Math.round(bytes / BYTES_PER_KB));
  if (kilobytes < BYTES_PER_KB) return `${kilobytes} KB`;
  return `${(kilobytes / BYTES_PER_KB).toFixed(1)} MB`;
}
