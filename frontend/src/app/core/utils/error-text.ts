export function errorText(e: unknown): string {
  const x = e as { error?: { message?: string }; message?: string };
  return x?.error?.message || x?.message || 'Request failed';
}
