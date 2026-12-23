// Throws when the file is not UTF-8, instead of silently replacing letters like ₹ or é
export async function readUtf8File(file: File): Promise<string> {
  const bytes = new Uint8Array(await file.arrayBuffer());
  return new TextDecoder('utf-8', { fatal: true }).decode(bytes);
}
