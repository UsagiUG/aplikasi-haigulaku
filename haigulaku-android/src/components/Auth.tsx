import { useEffect, useState } from 'react';
import { sanitize, isWeakPin } from '../lib/security';

const inp = 'w-full border border-base-300 rounded-xl px-3 py-3 text-base bg-base-100';
const btn = 'w-full py-3.5 rounded-xl font-bold text-primary-content bg-primary disabled:bg-base-300 disabled:text-base-content/40';
const err = (m: string) => m && <p role="alert" className="text-sm text-error bg-error/10 rounded-xl p-3">{m}</p>;

export function LoadingScreen() { return <div className="flex-1 grid place-items-center text-base-content/60 p-6">Memuat…</div>; }

export function ConfigMissing() {
  return (
    <div className="flex-1 p-6 space-y-3">
      <h1 className="text-2xl font-black text-primary">HaiGulaku</h1>
      <p className="font-bold text-error">Koneksi ke Supabase belum diatur.</p>
      <p className="text-sm">Buat file <code>.env.local</code> di folder proyek berisi <code>VITE_SUPABASE_URL</code> dan <code>VITE_SUPABASE_KEY</code> (lihat <code>.env.example</code> dan <code>docs/SUPABASE-SETUP.md</code>). Setelah itu jalankan ulang <code>npm run dev</code>.</p>
    </div>
  );
}

export function LoginScreen({ onLogin, onRegister }: { onLogin: (email: string, pw: string) => Promise<string>; onRegister: () => void }) {
  const [email, setEmail] = useState(''); const [pw, setPw] = useState(''); const [busy, setBusy] = useState(false); const [msg, setMsg] = useState('');
  return (
    <form className="flex-1 p-6 flex flex-col gap-4" onSubmit={async (e) => { e.preventDefault(); setBusy(true); setMsg(''); const m = await onLogin(email.trim(), pw); setBusy(false); if (m) setMsg(m); }}>
      <div className="pt-6"><h1 className="text-3xl font-black bg-gradient-to-r from-primary to-secondary bg-clip-text text-transparent w-fit">HaiGulaku</h1>
        <p className="text-base-content/60 mt-1">Catat gula harianmu, pantau batas amanmu.</p></div>
      <label className="block font-semibold">Email<input type="email" autoComplete="email" className={inp} value={email} onChange={(e) => setEmail(e.target.value)} required /></label>
      <label className="block font-semibold">Kata sandi<input type="password" autoComplete="current-password" className={inp} value={pw} onChange={(e) => setPw(e.target.value)} required /></label>
      {err(msg)}
      <button disabled={busy || !email || !pw} className={btn}>{busy ? 'Masuk…' : 'Masuk'}</button>
      <button type="button" onClick={onRegister} className="w-full py-3 rounded-xl border-2 border-primary text-primary font-bold">Daftar akun baru</button>
      <p className="mt-auto text-xs text-base-content/60 text-center">Datamu dienkripsi dengan PIN sebelum disimpan di server (UU No. 27 Tahun 2022).</p>
    </form>
  );
}

export interface SetupData { name: string; email: string; password: string; profile: string; limit: number; pin: string; }

export function RegisterScreen({ mode, onBack, onSubmit }: { mode: 'register' | 'setup'; onBack: () => void; onSubmit: (d: SetupData) => Promise<string> }) {
  const reg = mode === 'register';
  const [name, setName] = useState(''); const [email, setEmail] = useState(''); const [pw, setPw] = useState('');
  const [profile, setProfile] = useState('Dewasa'); const [limit, setLimit] = useState(50);
  const [pin, setPin] = useState(''); const [pin2, setPin2] = useState(''); const [ok, setOk] = useState(false);
  const [busy, setBusy] = useState(false); const [msg, setMsg] = useState(''); const [done, setDone] = useState(false);
  const emailOk = /^\S+@\S+\.\S+$/.test(email), weak = isWeakPin(pin);
  const valid = sanitize(name).length >= 2 && (!reg || (emailOk && pw.length >= 8)) && /^\d{6}$/.test(pin) && !weak && pin === pin2 && limit >= 5 && limit <= 150 && ok;
  if (done) return (
    <div className="flex-1 p-6 space-y-4"><h2 className="text-2xl font-extrabold">Cek emailmu</h2>
      <p>Pendaftaran berhasil. Buka email konfirmasi yang dikirim ke <b>{email}</b>, lalu masuk. Setelah masuk, kamu akan diminta membuat PIN dan menyetujui persetujuan data.</p>
      <button onClick={onBack} className={btn}>Ke halaman masuk</button></div>);
  return (
    <form className="flex-1 p-6 space-y-4 overflow-y-auto" onSubmit={async (e) => { e.preventDefault(); if (!valid) return; setBusy(true); setMsg(''); const m = await onSubmit({ name, email: email.trim(), password: pw, profile, limit, pin }); setBusy(false); if (m === 'CONFIRM') setDone(true); else if (m) setMsg(m); }}>
      <button type="button" onClick={onBack} className="text-sm font-bold text-primary">{reg ? 'Kembali' : 'Keluar'}</button>
      <h2 className="text-2xl font-extrabold">{reg ? 'Buat akun' : 'Lengkapi akunmu'}</h2>
      {!reg && <p className="text-sm text-base-content/70">Akunmu sudah terdaftar. Buat PIN dan setujui persetujuan data untuk mulai memakai aplikasi.</p>}
      <label className="block font-semibold">Nama<input className={inp} value={name} onChange={(e) => setName(sanitize(e.target.value))} autoComplete="name" /></label>
      {reg && <>
        <label className="block font-semibold">Email<input type="email" className={inp} value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="email" />
          {email && !emailOk && <span className="text-sm text-error">Format email belum benar.</span>}</label>
        <label className="block font-semibold">Kata sandi (minimal 8 karakter)<input type="password" className={inp} value={pw} onChange={(e) => setPw(e.target.value)} autoComplete="new-password" />
          {pw && pw.length < 8 && <span className="text-sm text-error">Kata sandi terlalu pendek.</span>}</label></>}
      <div className="grid grid-cols-2 gap-3">
        <label className="block font-semibold">Profil<select className={inp} value={profile} onChange={(e) => setProfile(e.target.value)}><option>Dewasa</option><option>Lansia</option><option>Pekerja</option><option>Mahasiswa</option></select></label>
        <label className="block font-semibold">Batas gula (g/hari)<input type="number" min={5} max={150} className={inp} value={limit} onChange={(e) => setLimit(Number(e.target.value))} /></label>
      </div>
      <p className="text-xs text-base-content/60 -mt-2">Anjuran Kemenkes RI: maksimal 50 g gula per hari (±4 sendok makan). Atur lebih rendah bila disarankan dokter atau ahli gizi.</p>
      <label className="block font-semibold">PIN 6 angka<input type="password" inputMode="numeric" maxLength={6} className={inp + ' tracking-[0.4em]'} value={pin} onChange={(e) => setPin(e.target.value.replace(/\D/g, ''))} />
        {pin.length === 6 && weak && <span className="text-sm text-error">PIN terlalu mudah ditebak (mis. 123456 atau 111111).</span>}</label>
      <label className="block font-semibold">Ulangi PIN<input type="password" inputMode="numeric" maxLength={6} className={inp + ' tracking-[0.4em]'} value={pin2} onChange={(e) => setPin2(e.target.value.replace(/\D/g, ''))} />
        {pin2 && pin !== pin2 && <span className="text-sm text-error">PIN tidak sama.</span>}</label>
      <p className="text-sm bg-warning/15 border border-warning/40 rounded-xl p-3">PIN mengunci aplikasi dan menjadi kunci enkripsi datamu. Server tidak menyimpan PIN dan tidak bisa membaca riwayatmu, sehingga PIN yang lupa <b>tidak dapat dipulihkan</b>.</p>
      <label className="flex gap-3 items-start text-sm"><input type="checkbox" className="mt-1 w-5 h-5" checked={ok} onChange={(e) => setOk(e.target.checked)} />
        <span>Saya setuju data konsumsi gula saya diproses dan disimpan terenkripsi di server sesuai UU PDP. Saya dapat menghapus riwayat atau akun kapan saja.</span></label>
      {err(msg)}
      <button disabled={!valid || busy} className={btn}>{busy ? 'Menyiapkan enkripsi…' : reg ? 'Daftar dan masuk' : 'Simpan dan masuk'}</button>
    </form>
  );
}

export function PinScreen({ title, fails, lockUntil, onUnlock, onBack, onForgot }: { title: string; fails: number; lockUntil: number; onUnlock: (pin: string) => Promise<boolean>; onBack: () => void; onForgot: (pw: string) => Promise<string> }) {
  const [pin, setPin] = useState(''); const [busy, setBusy] = useState(false); const [now, setNow] = useState(Date.now());
  const [forgot, setForgot] = useState(false); const [pw, setPw] = useState(''); const [fmsg, setFmsg] = useState('');
  useEffect(() => { const t = setInterval(() => setNow(Date.now()), 500); return () => clearInterval(t); }, []);
  const wait = Math.max(0, Math.ceil((lockUntil - now) / 1000));
  const msg = wait > 0 ? `Terlalu banyak salah. Coba lagi dalam ${wait} detik.` : fails > 0 ? `PIN salah (${fails}x gagal). Sisa percobaan sebelum dikunci: ${fails >= 3 ? 1 : 3 - fails}.` : '';
  async function press(d: string) {
    if (wait > 0 || busy || pin.length >= 6) return;
    const next = pin + d; setPin(next);
    if (next.length < 6) return;
    setBusy(true); await onUnlock(next); setPin(''); setBusy(false);
  }
  return (
    <div className="flex-1 bg-neutral text-neutral-content p-6 flex flex-col items-center justify-between overflow-y-auto">
      <button onClick={onBack} className="self-start text-sm bg-white/10 px-3 py-2 rounded-lg">Keluar</button>
      <div className="text-center space-y-3">
        <h2 className="text-xl font-extrabold break-all">{title}</h2><p className="text-slate-300">Masukkan PIN 6 angka</p>
        <div className="flex gap-3 justify-center">{[0, 1, 2, 3, 4, 5].map((i) => <span key={i} className={`w-4 h-4 rounded-full border-2 ${pin.length > i ? 'bg-emerald-400 border-emerald-400' : 'border-slate-500'}`} />)}</div>
        <p role="alert" className="min-h-10 text-sm text-amber-300 font-semibold">{wait > 0 ? `Terkunci ${wait} detik` : msg}</p>
      </div>
      <div className="grid grid-cols-3 gap-3 w-64 mb-3">
        {['1', '2', '3', '4', '5', '6', '7', '8', '9'].map((n) => <button key={n} disabled={wait > 0} onClick={() => press(n)} className="h-16 rounded-2xl bg-white/10 text-xl font-bold disabled:opacity-40">{n}</button>)}
        <span /><button disabled={wait > 0} onClick={() => press('0')} className="h-16 rounded-2xl bg-white/10 text-xl font-bold disabled:opacity-40">0</button>
        <button onClick={() => setPin(pin.slice(0, -1))} className="h-16 rounded-2xl bg-white/5 text-sm font-bold">Hapus</button>
      </div>
      {!forgot ? <button onClick={() => setForgot(true)} className="text-sm underline text-slate-300">Lupa PIN?</button> : (
        <div className="w-full max-w-xs space-y-2 text-sm">
          <p>PIN tidak bisa dipulihkan. Kamu bisa <b>menghapus akun ini dan mendaftar ulang</b>. Seluruh riwayat akan hilang. Masukkan kata sandi untuk memastikan.</p>
          <input type="password" placeholder="Kata sandi" value={pw} onChange={(e) => setPw(e.target.value)} className="w-full rounded-xl px-3 py-2 text-slate-900" />
          {fmsg && <p role="alert" className="text-amber-300">{fmsg}</p>}
          <div className="flex gap-2"><button disabled={!pw} onClick={async () => setFmsg(await onForgot(pw))} className="flex-1 py-2 rounded-xl bg-rose-600 text-white font-bold disabled:opacity-50">Hapus dan mulai ulang</button>
            <button onClick={() => { setForgot(false); setPw(''); setFmsg(''); }} className="flex-1 py-2 rounded-xl bg-white/10 font-bold">Batal</button></div>
        </div>)}
    </div>
  );
}
