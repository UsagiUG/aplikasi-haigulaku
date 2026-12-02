import { describe, it, expect } from 'vitest';
import { mergeServer, Cache } from './sync';
const local = (o: Partial<Cache> = {}): Cache => ({ salt: 'L', vault: 'lv', updatedAt: '2026-12-02T10:00:00.000Z', dirty: true, consentAt: '2026-12-01T00:00:00Z', fails: 2, lockUntil: 0, failLog: ['x'], ...o });
const row = (t: string) => ({ salt: 'S', vault: 'sv', updated_at: t, consent_at: '2026-12-01T00:00:00+00:00' });
describe('mergeServer', () => {
  it('tanpa data sama sekali', () => expect(mergeServer(null, null)).toBeNull());
  it('hanya server: pakai data server', () => { const c = mergeServer(null, row('2026-12-02T09:00:00+00:00'))!; expect(c.vault).toBe('sv'); expect(c.dirty).toBe(false); });
  it('lokal lebih baru: pertahankan lokal', () => expect(mergeServer(local(), row('2026-12-02T09:00:00+00:00'))!.vault).toBe('lv'));
  it('server lebih baru: pakai server, hitungan salah PIN tetap', () => { const c = mergeServer(local(), row('2026-12-02T11:00:00+00:00'))!; expect(c.vault).toBe('sv'); expect(c.fails).toBe(2); expect(c.dirty).toBe(false); });
  it('server kosong: pakai lokal', () => expect(mergeServer(local(), null)!.vault).toBe('lv'));
});
