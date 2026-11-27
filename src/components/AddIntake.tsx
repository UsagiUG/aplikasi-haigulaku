import { useEffect, useRef, useState } from 'react';
import { NewItem } from '../types';
import { FOODS, Food } from '../data';
import { fetchProduct, Product } from '../lib/api';
import { sanitize } from '../lib/security';

type Props = { onAdd: (i: NewItem) => void };
const card = 'bg-white rounded-2xl p-4 border border-slate-200 space-y-3';
const inp = 'w-full border border-slate-300 rounded-xl px-3 py-3 text-base';
const go = 'w-full py-3.5 rounded-xl bg-[#1f6f54] text-white font-bold disabled:bg-slate-300';

export default function AddIntake({ onAdd }: Props) {
  const [m, setM] = useState<'search' | 'barcode' | 'ocr'>('search');
  const tabs: ['search' | 'barcode' | 'ocr', string][] = [['search', 'Cari'], ['barcode', 'Barcode'], ['ocr', 'Label gizi']];
  return (
    <div className="space-y-4 max-w-2xl mx-auto">
      <div className="grid grid-cols-3 gap-1 bg-slate-200 p-1 rounded-2xl">
        {tabs.map(([k, l]) => <button key={k} onClick={() => setM(k)} className={`py-3 rounded-xl font-bold text-sm ${m === k ? 'bg-white text-[#1f6f54]' : 'text-slate-600'}`}>{l}</button>)}
      </div>
      {m === 'search' && <Search onAdd={onAdd} />}
      {m === 'barcode' && <Barcode onAdd={onAdd} onFallback={() => setM('ocr')} />}
      {m === 'ocr' && <Ocr onAdd={onAdd} />}
    </div>
  );
}

function Search({ onAdd }: Props) {
  const [q, setQ] = useState(''); const [f, setF] = useState<Food | null>(null); const [n, setN] = useState(1);
  const hits = FOODS.filter((x) => x.name.toLowerCase().includes(q.toLowerCase()));
  if (f) return (
    <div className={card}>
      <b className="text-lg">{f.name}</b><p className="text-sm text-slate-500">±{f.sugar} g gula per {f.unit}</p>
      <div className="flex items-center justify-center gap-5">
        <button onClick={() => setN(Math.max(0.5, n - 0.5))} className="w-14 h-14 rounded-xl border text-2xl font-bold" aria-label="Kurangi">−</button>
        <span className="text-xl font-extrabold min-w-24 text-center">{n} {f.unit}</span>
        <button onClick={() => setN(n + 0.5)} className="w-14 h-14 rounded-xl border text-2xl font-bold" aria-label="Tambah">+</button></div>
      <p className="text-center">Total <b>{f.sugar * n} g</b> gula</p>
      <button className={go} onClick={() => onAdd({ name: f.name, sugar: f.sugar * n, portion: `${n} ${f.unit}`, source: 'LOKAL' })}>Simpan</button>
      <button onClick={() => setF(null)} className="w-full text-sm font-bold text-slate-500">Pilih makanan lain</button>
    </div>
  );
  return (
    <div className={card}>
      <input className={inp} placeholder="Ketik nama, mis. gudeg" value={q} onChange={(e) => setQ(sanitize(e.target.value))} aria-label="Cari makanan" />
      {hits.length === 0 && <p className="text-slate-500">Tidak ada hasil. Coba kata lain.</p>}
      {hits.map((x) => <button key={x.id} onClick={() => { setF(x); setN(1); }} className="w-full text-left p-3 rounded-xl border flex justify-between hover:border-[#1f6f54]">
        <span><b className="block">{x.name}</b><span className="text-sm text-slate-500">{x.desc}</span></span><span className="text-right font-bold text-[#1f6f54]">±{x.sugar} g<span className="block text-xs text-slate-400 font-normal">per {x.unit}</span></span></button>)}
    </div>
  );
}

function Barcode({ onAdd, onFallback }: Props & { onFallback: () => void }) {
  const [code, setCode] = useState(''); const [st, setSt] = useState<'idle' | 'load' | 'nf' | 'err' | 'nocam' | 'noread'>('idle');
  const [p, setP] = useState<Product | null>(null); const [sugar, setSugar] = useState(0); const [qty, setQty] = useState(1);
  const [cam, setCam] = useState(false); const [pic, setPic] = useState(''); const vid = useRef<HTMLVideoElement>(null);

  async function lookup(c: string) {
    if (!c) return; setSt('load'); setP(null);
    try { const r = await fetchProduct(c); if (r) { setP(r); setSugar(r.sugar); setQty(1); setSt('idle'); } else setSt('nf'); }
    catch { setSt('err'); }
  }
  async function fromPhoto(file: File) {
    setCam(false); setP(null); setSt('load');
    const url = URL.createObjectURL(file); setPic(url);
    try {
      const { BrowserMultiFormatReader } = await import('@zxing/library');
      const res = await new BrowserMultiFormatReader().decodeFromImageUrl(url);
      const c = res.getText().replace(/\D/g, ''); setCode(c); lookup(c);
    } catch { setSt('noread'); }
  }
  useEffect(() => {
    if (!cam) return;
    let stop = () => {};
    (async () => {
      try {
        const { BrowserMultiFormatReader } = await import('@zxing/library');
        const reader = new BrowserMultiFormatReader(); stop = () => reader.reset();
        await reader.decodeFromVideoDevice(null, vid.current!, (res) => {
          if (res) { reader.reset(); setCam(false); const c = res.getText().replace(/\D/g, ''); setCode(c); lookup(c); }
        });
      } catch { setCam(false); setSt('nocam'); }
    })();
    return () => stop();
  }, [cam]);

  return (
    <div className={card}>
      <div className="grid grid-cols-2 gap-2">
        <button onClick={() => { setPic(''); setSt('idle'); setCam(!cam); }} className={go}>{cam ? 'Tutup kamera' : 'Scan kamera'}</button>
        <label className={go + ' text-center cursor-pointer'}>Foto barcode
          <input type="file" accept="image/*" className="sr-only" onChange={(e) => { const f = e.target.files?.[0]; if (f) fromPhoto(f); e.target.value = ''; }} /></label>
      </div>
      {cam && <video ref={vid} className="w-full rounded-xl bg-black" muted playsInline />}
      {pic && !cam && <img src={pic} alt="Foto barcode" className="w-full max-h-48 object-contain rounded-xl bg-slate-100" />}
      <form className="flex gap-2" onSubmit={(e) => { e.preventDefault(); lookup(code); }}>
        <input className={inp} inputMode="numeric" placeholder="Atau ketik nomor barcode" value={code} onChange={(e) => setCode(e.target.value.replace(/\D/g, ''))} />
        <button disabled={!code || st === 'load'} className="px-4 rounded-xl bg-[#1f6f54] text-white font-bold disabled:bg-slate-300">Cari</button></form>
      {st === 'load' && <p>Memproses barcode dan mencari di Open Food Facts…</p>}
      {st === 'err' && <p role="alert" className="text-rose-700">Tidak bisa terhubung. Periksa internet, lalu coba lagi.</p>}
      {st === 'nocam' && <p role="alert" className="text-rose-700">Kamera tidak bisa dibuka. Izinkan akses kamera di browser, atau pakai Foto barcode.</p>}
      {st === 'noread' && <p role="alert" className="text-amber-800 bg-amber-50 rounded-xl p-3 text-sm">Barcode tidak terbaca di foto. Foto lebih dekat, terang, dan lurus, atau ketik nomornya.</p>}
      {st === 'nf' && <div role="alert" className="bg-amber-50 border border-amber-200 rounded-xl p-3 text-sm space-y-2"><p>Produk tidak ditemukan atau belum punya data gula.</p><button onClick={onFallback} className="font-bold text-[#1f6f54]">Baca label gizi dengan foto</button></div>}
      {p && <div className="bg-sky-50 border border-sky-200 rounded-xl p-3 space-y-3">
        <div><b>{p.name}</b><p className="text-sm text-slate-500">{p.brand} · gula {p.basis}</p></div>
        <Edit sugar={sugar} setSugar={setSugar} qty={qty} setQty={setQty} />
        <button className={go} onClick={() => onAdd({ name: p.name, sugar: sugar * qty, portion: `${qty} ${p.basis === 'per sajian' ? 'sajian' : '× 100 g/ml'}`, source: 'BARCODE' })}>Simpan {Math.round(sugar * qty * 10) / 10} g</button></div>}
    </div>
  );
}

function Edit(props: { sugar: number; setSugar: (n: number) => void; qty: number; setQty: (n: number) => void }) {
  return (
    <div className="grid grid-cols-2 gap-2">
      <label className="text-sm font-semibold">Gula (g)<input type="number" min={0} step={0.5} className={inp} value={props.sugar} onChange={(e) => props.setSugar(Math.max(0, Number(e.target.value)))} /></label>
      <label className="text-sm font-semibold">Jumlah<input type="number" min={0.5} step={0.5} className={inp} value={props.qty} onChange={(e) => props.setQty(Math.max(0.5, Number(e.target.value)))} /></label>
      <p className="col-span-2 text-xs text-slate-500">Periksa angka ini dan koreksi bila tidak sesuai kemasan.</p>
    </div>
  );
}

function Ocr({ onAdd }: Props) {
  const [busy, setBusy] = useState(false); const [prog, setProg] = useState(0); const [pic, setPic] = useState('');
  const [raw, setRaw] = useState<string | null>(null); const [err, setErr] = useState('');
  const [name, setName] = useState(''); const [sugar, setSugar] = useState(0); const [qty, setQty] = useState(1);
  async function read(file: File) {
    setBusy(true); setErr(''); setRaw(null); setProg(0); setPic(URL.createObjectURL(file));
    try {
      const { recognize } = await import('tesseract.js');
      const { data } = await recognize(file, 'ind+eng', { logger: (m: any) => { if (m.status === 'recognizing text') setProg(Math.round(m.progress * 100)); } });
      const m = data.text.match(/(?:gula|sugars?)[^\d\n]{0,20}(\d+(?:[.,]\d+)?)\s*g/i);
      setRaw(data.text); setSugar(m ? Number(m[1].replace(',', '.')) : 0); setName('Produk kemasan'); setQty(1);
      if (!m) setErr('Angka gula tidak terbaca. Isi manual di bawah atau foto ulang lebih dekat dan terang.');
    } catch { setErr('Gagal membaca foto. Periksa internet (data bahasa OCR diunduh saat pertama kali), lalu coba lagi.'); }
    setBusy(false);
  }
  const pick = (e: React.ChangeEvent<HTMLInputElement>) => { const f = e.target.files?.[0]; if (f) read(f); e.target.value = ''; };
  return (
    <div className={card}>
      <p className="text-sm text-slate-600">Foto bagian <b>Informasi Nilai Gizi</b> di kemasan makanan atau minuman, lalu sistem membaca angka gulanya (OCR).</p>
      <div className="grid grid-cols-2 gap-2">
        <label className={go + ' text-center cursor-pointer'}>Ambil foto<input type="file" accept="image/*" capture="environment" className="sr-only" disabled={busy} onChange={pick} /></label>
        <label className="w-full py-3.5 rounded-xl border-2 border-[#1f6f54] text-[#1f6f54] font-bold text-center cursor-pointer">Pilih dari galeri<input type="file" accept="image/*" className="sr-only" disabled={busy} onChange={pick} /></label>
      </div>
      {pic && <img src={pic} alt="Foto label gizi" className="w-full max-h-56 object-contain rounded-xl bg-slate-100" />}
      {busy && <div><p className="text-sm font-semibold">Membaca label… {prog}%</p><div className="h-2 rounded-full bg-slate-100 overflow-hidden"><div className="h-full bg-purple-500" style={{ width: prog + '%' }} /></div></div>}
      {err && <p role="alert" className="text-sm text-amber-800 bg-amber-50 rounded-xl p-3">{err}</p>}
      {raw !== null && <div className="bg-purple-50 border border-purple-200 rounded-xl p-3 space-y-3">
        <p className="text-sm font-semibold">Teks yang terbaca</p>
        <pre className="text-xs whitespace-pre-wrap max-h-24 overflow-y-auto bg-white rounded-lg p-2">{raw}</pre>
        <label className="text-sm font-semibold block">Nama produk<input className={inp} value={name} onChange={(e) => setName(sanitize(e.target.value))} /></label>
        <Edit sugar={sugar} setSugar={setSugar} qty={qty} setQty={setQty} />
        <button className={go} disabled={!name} onClick={() => onAdd({ name, sugar: sugar * qty, portion: `${qty} takaran saji`, source: 'OCR' })}>Simpan {Math.round(sugar * qty * 10) / 10} g</button></div>}
    </div>
  );
}
