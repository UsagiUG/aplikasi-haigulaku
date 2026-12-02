/* Salinan lokal (offline-first) dan aturan penggabungan dengan server: data yang lebih baru menang. */
export interface Cache { salt: string; vault: string; updatedAt: string; dirty: boolean; consentAt: string; fails: number; lockUntil: number; failLog: string[]; }
export interface ServerRow { salt: string; vault: string; updated_at: string; consent_at: string; }

export function mergeServer(local: Cache | null, row: ServerRow | null): Cache | null {
  if (!row) return local;
  const fromRow = (): Cache => ({ salt: row.salt, vault: row.vault, updatedAt: row.updated_at, dirty: false, consentAt: row.consent_at, fails: local?.fails ?? 0, lockUntil: local?.lockUntil ?? 0, failLog: local?.failLog ?? [] });
  if (!local) return fromRow();
  return Date.parse(row.updated_at) > Date.parse(local.updatedAt) ? fromRow() : local;
}
