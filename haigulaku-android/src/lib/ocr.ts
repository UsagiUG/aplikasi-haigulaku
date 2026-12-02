/* Pra-pemrosesan foto + pembacaan angka gula dari teks OCR */
export function parseSugar(text: string): number | null {
  const t = text.replace(/\r/g, '').replace(/,/g, '.');
  for (const line of t.split('\n')) {
    // toleran salah baca umum: gula / gu1a / guia / qula / sugars
    const m = line.match(/(?:g[uv][l1i|]a|qula|sugars?)\D{0,30}?(\d+(?:\.\d+)?)/i);
    if (m) { const v = Number(m[1]); if (v >= 0 && v < 1000) return v; }
  }
  return null;
}

/* Perbesar/perkecil ke ±2000 px, jadikan abu-abu, lalu (opsional) hitam-putih dengan ambang Otsu */
export async function prepare(file: File, binarize: boolean): Promise<HTMLCanvasElement> {
  const bmp = await createImageBitmap(file);
  const s = Math.min(2.5, 2000 / Math.max(bmp.width, bmp.height));
  const c = document.createElement('canvas');
  c.width = Math.round(bmp.width * s); c.height = Math.round(bmp.height * s);
  const x = c.getContext('2d')!; x.drawImage(bmp, 0, 0, c.width, c.height);
  const img = x.getImageData(0, 0, c.width, c.height), d = img.data;
  const g = new Uint8Array(d.length / 4), h = new Array(256).fill(0);
  for (let i = 0; i < g.length; i++) { const v = Math.round(0.299 * d[4 * i] + 0.587 * d[4 * i + 1] + 0.114 * d[4 * i + 2]); g[i] = v; h[v]++; }
  let sum = 0; for (let i = 0; i < 256; i++) sum += i * h[i];
  let sb = 0, wb = 0, best = 0, th = 128;
  for (let t = 0; t < 256; t++) {
    wb += h[t]; if (!wb) continue; const wf = g.length - wb; if (!wf) break;
    sb += t * h[t]; const mb = sb / wb, mf = (sum - sb) / wf, v = wb * wf * (mb - mf) ** 2;
    if (v > best) { best = v; th = t; }
  }
  for (let i = 0; i < g.length; i++) { const v = binarize ? (g[i] > th ? 255 : 0) : g[i]; d[4 * i] = d[4 * i + 1] = d[4 * i + 2] = v; d[4 * i + 3] = 255; }
  x.putImageData(img, 0, 0);
  return c;
}
