import { useEffect, useState } from 'react';
import { Account } from '../types';
import { sanitize } from '../lib/security';

const inp = 'w-full border border-slate-300 rounded-xl px-3 py-3 text-base bg-white';
const btn = 'w-full py-3.5 rounded-xl font-bold text-white bg-[#1f6f54] disabled:bg-slate-300 disabled:text-slate-500';

export function SelectScreen({ accounts, onPick, onRegister }: { accounts: Account[]; onPick: (id: string) => void; onRegister: () => void }) {
  return (
    <div className="flex-1 p-6 flex flex-col gap-5">
      <div className="pt-6"><h1 className="text-3xl font-extrabold text-[#1f6f54]">HaiGulaku</h1>
        <p className="text-slate-600 mt-1">Catat gula harianmu, pantau batas amanmu.</p></div>
      <div className="flex-1 space-y-3">
        {accounts.length === 0 && <p className="text-slate-500">Belum ada akun di perangkat ini. Daftar untuk mulai mencatat.</p>}
        {accounts.map((a) => (
          <button key={a.id} onClick={() => onPick(a.id)} className="w-full text-left p-4 rounded-2xl border border-slate-200 bg-white hover:border-[#1f6f54]">
            <span className="block font-bold text-lg">{a.name}</span>
            <span className="text-sm text-slate-500">{a.profile} · masuk dengan PIN</span>
          </button>
        ))}
      </div>
      <button onClick={onRegister} className={btn}>Daftar akun baru</button>
      <p className="text-xs text-slate-500 text-center">Data tersimpan terenkripsi di perangkat ini (UU No. 27 Tahun 2022).</p>
    </div>
  );
}

export function RegisterScreen({ onBack, onRegister }: { onBack: () => void; onRegister: (d: { name: string; contact: string; profile: string; limit: number; pin: string }) => Promise<void> }) {
  const [name, setName] = useState(''); const [contact, setContact] = useState('');
  const [profile, setProfile] = useState('Dewasa'); const [limit, setLimit] = useState(50);
  const [pin, setPin] = useState(''); const [pin2, setPin2] = useState(''); const [ok, setOk] = useState(false); const [busy, setBusy] = useState(false);
  const contactOk = /^\S+@\S+\.\S+$/.test(contact) || /^[0-9+\-\s]{8,16}$/.test(contact);
  const weak = /^(\d)\1+$/.test(pin) || '0123456789876543210'.includes(pin);
  const valid = sanitize(name).length >= 2 && contactOk && /^\d{6}$/.test(pin) && !weak && pin === pin2 && limit >= 5 && limit <= 150 && ok;
  return (
    <form className="flex-1 p-6 space-y-4 overflow-y-auto" onSubmit={async (e) => { e.preventDefault(); if (!valid) return; setBusy(true); await onRegister({ name, contact, profile, limit, pin }); }}>
      <button type="button" onClick={onBack} className="text-sm font-bold text-[#1f6f54]">Kembali</button>
      <h2 className="text-2xl font-extrabold">Buat akun</h2>
      <label className="block font-semibold">Nama<input className={inp} value={name} onChange={(e) => setName(sanitize(e.target.value))} autoComplete="name" /></label>
      <label className="block font-semibold">Email atau nomor HP<input className={inp} value={contact} onChange={(e) => setContact(sanitize(e.target.value))} />
        {contact && !contactOk && <span className="text-sm text-rose-600">Format email atau nomor HP belum benar.</span>}</label>
      <div className="grid grid-cols-2 gap-3">
        <label className="block font-semibold">Profil<select className={inp} value={profile} onChange={(e) => setProfile(e.target.value)}><option>Dewasa</option><option>Lansia</option><option>Pekerja</option><option>Mahasiswa</option></select></label>
        <label className="block font-semibold">Batas gula (g/hari)<input type="number" min={5} max={150} className={inp} value={limit} onChange={(e) => setLimit(Number(e.target.value))} /></label>
      </div>
      <label className="block font-semibold">PIN 6 angka<input type="password" inputMode="numeric" maxLength={6} className={inp + ' tracking-[0.4em]'} value={pin} onChange={(e) => setPin(e.target.value.replace(/\D/g, ''))} />
        {pin.length === 6 && weak && <span className="text-sm text-rose-600">PIN terlalu mudah ditebak (mis. 123456 atau 111111).</span>}</label>
      <label className="block font-semibold">Ulangi PIN<input type="password" inputMode="numeric" maxLength={6} className={inp + ' tracking-[0.4em]'} value={pin2} onChange={(e) => setPin2(e.target.value.replace(/\D/g, ''))} />
        {pin2 && pin !== pin2 && <span className="text-sm text-rose-600">PIN tidak sama.</span>}</label>
      <p className="text-sm bg-amber-50 border border-amber-200 rounded-xl p-3">PIN menjadi kunci enkripsi datamu dan tidak bisa dipulihkan. Jika lupa, data akun tidak dapat dibuka.</p>
      <label className="flex gap-3 items-start text-sm"><input type="checkbox" className="mt-1 w-5 h-5" checked={ok} onChange={(e) => setOk(e.target.checked)} />
        <span>Saya setuju data konsumsi gula saya diproses dan disimpan terenkripsi di perangkat ini sesuai UU PDP. Saya dapat menghapus riwayat atau akun kapan saja.</span></label>
      <button disabled={!valid || busy} className={btn}>{busy ? 'Menyiapkan enkripsi…' : 'Daftar dan masuk'}</button>
    </form>
  );
}

export function PinScreen({ name, onUnlock, onBack }: { name: string; onUnlock: (pin: string) => Promise<boolean>; onBack: () => void }) {
  const [pin, setPin] = useState(''); const [fails, setFails] = useState(0); const [wait, setWait] = useState(0); const [msg, setMsg] = useState(''); const [busy, setBusy] = useState(false);
  useEffect(() => { if (wait <= 0) return; const t = setTimeout(() => setWait(wait - 1), 1000); return () => clearTimeout(t); }, [wait]);
  async function press(d: string) {
    if (wait > 0 || busy || pin.length >= 6) return;
    const next = pin + d; setPin(next);
    if (next.length < 6) return;
    setBusy(true);
    const ok = await onUnlock(next);
    if (!ok) {
      const f = fails + 1; setFails(f); setPin(''); setBusy(false);
      const lock = Math.min(30 * 2 ** Math.max(0, f - 3), 600); // 3x salah → kunci, makin lama bila berulang
      if (f >= 3) { setWait(lock); setMsg(`Terlalu banyak salah. Coba lagi dalam ${lock} detik.`); } else setMsg(`PIN salah. Sisa percobaan: ${3 - f}.`);
    }
  }
  return (
    <div className="flex-1 bg-[#14261f] text-white p-6 flex flex-col items-center justify-between">
      <button onClick={onBack} className="self-start text-sm bg-white/10 px-3 py-2 rounded-lg">Ganti akun</button>
      <div className="text-center space-y-4">
        <h2 className="text-2xl font-extrabold">{name}</h2><p className="text-slate-300">Masukkan PIN 6 angka</p>
        <div className="flex gap-3 justify-center">{[0, 1, 2, 3, 4, 5].map((i) => <span key={i} className={`w-4 h-4 rounded-full border-2 ${pin.length > i ? 'bg-emerald-400 border-emerald-400' : 'border-slate-500'}`} />)}</div>
        <p role="alert" className="h-5 text-sm text-amber-300 font-semibold">{wait > 0 ? `Terkunci ${wait} detik` : msg}</p>
      </div>
      <div className="grid grid-cols-3 gap-3 w-64 mb-4">
        {['1', '2', '3', '4', '5', '6', '7', '8', '9'].map((n) => <button key={n} disabled={wait > 0} onClick={() => press(n)} className="h-16 rounded-2xl bg-white/10 text-xl font-bold disabled:opacity-40">{n}</button>)}
        <span /><button disabled={wait > 0} onClick={() => press('0')} className="h-16 rounded-2xl bg-white/10 text-xl font-bold disabled:opacity-40">0</button>
        <button onClick={() => setPin(pin.slice(0, -1))} className="h-16 rounded-2xl bg-white/5 text-sm font-bold">Hapus</button>
      </div>
    </div>
  );
}
