/* Enkripsi sisi-klien: kunci AES-GCM diturunkan dari PIN lewat PBKDF2 (salt unik per akun).
   PIN tidak pernah disimpan; PIN benar = vault berhasil didekripsi. */
const te = new TextEncoder(), td = new TextDecoder();
const b64 = (b: ArrayBuffer | Uint8Array) => btoa(String.fromCharCode(...new Uint8Array(b)));
const unb64 = (s: string) => Uint8Array.from(atob(s), (c) => c.charCodeAt(0));

export const sanitize = (s: string) => s.replace(/[<>"'`;(){}[\]\\]/g, '').trim();
export const newSalt = () => b64(crypto.getRandomValues(new Uint8Array(16)));

export async function deriveKey(pin: string, salt: string): Promise<CryptoKey> {
  const base = await crypto.subtle.importKey('raw', te.encode(pin), 'PBKDF2', false, ['deriveKey']);
  return crypto.subtle.deriveKey(
    { name: 'PBKDF2', salt: unb64(salt), iterations: 250000, hash: 'SHA-256' },
    base, { name: 'AES-GCM', length: 256 }, false, ['encrypt', 'decrypt']);
}
export async function encrypt(key: CryptoKey, data: unknown): Promise<string> {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const ct = await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, key, te.encode(JSON.stringify(data)));
  return b64(iv) + '.' + b64(ct);
}
export async function decrypt<T>(key: CryptoKey, s: string): Promise<T> {
  const [iv, ct] = s.split('.');
  const pt = await crypto.subtle.decrypt({ name: 'AES-GCM', iv: unb64(iv) }, key, unb64(ct));
  return JSON.parse(td.decode(pt));
}

export const isWeakPin = (p: string) => /^(\d)\1+$/.test(p) || '0123456789876543210'.includes(p);
export const MAX_SUGAR = 1000; // batas wajar gula per entri (gram)
