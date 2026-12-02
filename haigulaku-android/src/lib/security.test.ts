import { describe, it, expect } from 'vitest';
import { sanitize, isWeakPin, newSalt, deriveKey, encrypt, decrypt } from './security';
import { parseSugar } from './ocr';

describe('sanitize', () => {
  it('membuang karakter berbahaya', () => expect(sanitize('<script>alert("x")</script>')).toBe('scriptalertx/script'));
});
describe('isWeakPin', () => {
  it('menolak PIN lemah', () => { expect(isWeakPin('111111')).toBe(true); expect(isWeakPin('123456')).toBe(true); expect(isWeakPin('654321')).toBe(true); expect(isWeakPin('482915')).toBe(false); });
});
describe('enkripsi vault', () => {
  it('bisa dibuka dengan PIN benar', async () => {
    const salt = newSalt(); const c = await encrypt(await deriveKey('482915', salt), { a: 1 });
    expect(await decrypt(await deriveKey('482915', salt), c)).toEqual({ a: 1 });
  });
  it('gagal dengan PIN salah', async () => {
    const salt = newSalt(); const c = await encrypt(await deriveKey('482915', salt), { a: 1 });
    await expect(decrypt(await deriveKey('000001', salt), c)).rejects.toThrow();
  });
  it('gagal jika data diubah', async () => {
    const salt = newSalt(), k = await deriveKey('482915', salt); const c = await encrypt(k, { a: 1 });
    const i = Math.floor(c.length / 2) + 3; const bad = c.slice(0, i) + (c[i] === 'A' ? 'B' : 'A') + c.slice(i + 1);
    await expect(decrypt(k, bad)).rejects.toThrow();
  });
});
describe('parseSugar', () => {
  it('membaca "Gula 19g"', () => expect(parseSugar('Lemak Total 7g\nGula 19g')).toBe(19));
  it('koma desimal', () => expect(parseSugar('Gula Total 12,5 g')).toBe(12.5));
  it('salah baca huruf', () => expect(parseSugar('Guia 14 g')).toBe(14));
  it('tidak ada gula', () => expect(parseSugar('Natrium 40mg')).toBeNull());
});
