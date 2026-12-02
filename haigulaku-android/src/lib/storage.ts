import { Cache } from './sync';
const key = (uid: string) => `hg_cache_${uid}`;
export const loadCache = (uid: string): Cache | null => {
  try { const c = JSON.parse(localStorage.getItem(key(uid)) || 'null'); return c && typeof c.salt === 'string' && typeof c.vault === 'string' ? { dirty: false, fails: 0, lockUntil: 0, failLog: [], consentAt: c.updatedAt, ...c } : null; } catch { return null; }
};
export const saveCache = (uid: string, c: Cache) => localStorage.setItem(key(uid), JSON.stringify(c));
export const clearCache = (uid: string) => localStorage.removeItem(key(uid));
export const todayStr = () => new Date().toLocaleDateString('sv-SE'); // YYYY-MM-DD (waktu lokal)
export const nowTime = () => new Date().toLocaleTimeString('id-ID', { hour: '2-digit', minute: '2-digit' });
