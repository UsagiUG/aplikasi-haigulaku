import { useState } from 'react';
import { Vault, Intake } from '../types';
import { todayStr } from '../lib/storage';
import { SDM_GRAM, ANJURAN_G } from '../data';

const card = 'bg-base-100 rounded-3xl p-5 shadow-sm border border-base-300';
const mask = (s: string | number, on: boolean) => (on ? '••' : s);
const r1 = (n: number) => Math.round(n * 10) / 10;

const ICON: Record<string, string> = { LOKAL: '🍽️', BARCODE: '🏷️', OCR: '📷' };
function Row({ i, privacy, onDelete }: { i: Intake; privacy: boolean; onDelete: (id: number) => void }) {
  return (
    <li className="flex items-center gap-3 py-3 border-b border-base-200 last:border-0">
      <span className="w-11 h-11 rounded-2xl bg-primary/10 flex items-center justify-center text-xl shrink-0" aria-hidden>{ICON[i.source]}</span>
      <div className="flex-1 min-w-0"><p className="font-bold truncate">{privacy ? '••••••••' : i.name}</p><p className="text-xs text-base-content/60">{i.portion} · {i.date === todayStr() ? 'hari ini' : i.date} {i.time}</p></div>
      <span className="font-extrabold text-primary whitespace-nowrap">+{mask(i.sugar, privacy)} g</span>
      <button onClick={() => onDelete(i.id)} className="text-xs font-bold text-error px-2 py-2 rounded-lg hover:bg-error/10" aria-label={`Hapus ${i.name}`}>Hapus</button>
    </li>
  );
}

function Ring({ total, limit, privacy }: { total: number; limit: number; privacy: boolean }) {
  const R = 54, C = 2 * Math.PI * R, pct = Math.min(1, total / limit);
  const col = privacy ? 'stroke-base-content/40' : total > limit ? 'stroke-error' : pct > 0.8 ? 'stroke-warning' : 'stroke-success';
  return (
    <svg viewBox="0 0 140 140" className="w-52 h-52 mx-auto" role="img" aria-label={privacy ? 'Data disamarkan' : `${total} dari ${limit} gram`}>
      <circle cx="70" cy="70" r={R} fill="none" className="stroke-base-300" strokeWidth="14" />
      <circle cx="70" cy="70" r={R} fill="none" className={col} strokeWidth="14" strokeLinecap="round" strokeDasharray={C} strokeDashoffset={C * (1 - (privacy ? 0.5 : pct))} transform="rotate(-90 70 70)" style={{ transition: 'stroke-dashoffset .6s' }} />
      <text x="70" y="70" textAnchor="middle" fontSize="30" fontWeight="800" className="fill-base-content">{mask(total, privacy)}</text>
      <text x="70" y="90" textAnchor="middle" fontSize="11" className="fill-base-content/60">dari {mask(limit, privacy)} g</text>
    </svg>
  );
}

const dayKey = (back: number) => new Date(Date.now() - back * 864e5).toLocaleDateString('sv-SE');
const DAY = ['Min', 'Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab'];

function Bars({ data, limit }: { data: [string, number][]; limit: number }) {
  const max = Math.max(limit * 1.2, ...data.map((d) => d[1]), 10), H = 140, y = (v: number) => 160 - (v / max) * H;
  const ticks = [0, 0.25, 0.5, 0.75, 1].map((t) => Math.round(max * t));
  return (
    <svg viewBox="0 0 420 190" className="w-full h-52" role="img" aria-label="Grafik gula 7 hari terakhir">
      <defs><linearGradient id="gbar" x1="0" y1="0" x2="0" y2="1"><stop offset="0" style={{ stopColor: 'hsl(var(--s))' }} /><stop offset="1" style={{ stopColor: 'hsl(var(--p))' }} /></linearGradient></defs>
      {ticks.map((t) => <g key={t}><line x1="30" x2="415" y1={y(t)} y2={y(t)} className="stroke-base-300" /><text x="24" y={y(t) + 3} textAnchor="end" fontSize="9" className="fill-base-content/60">{t}</text></g>)}
      {data.map(([d, v], k) => { const x = 45 + k * 53, h = (v / max) * H; return (
        <g key={d + k}><rect x={x} y={160 - h} width="32" height={Math.max(h, 1)} rx="7" fill={v > limit ? undefined : 'url(#gbar)'} className={v > limit ? 'fill-error' : ''} />
          {v > 0 && <text x={x + 16} y={155 - h} textAnchor="middle" fontSize="10" fontWeight="700" className="fill-base-content">{v}</text>}
          <text x={x + 16} y="178" textAnchor="middle" fontSize="10" className="fill-base-content/60">{d}</text></g>); })}
      <line x1="30" x2="415" y1={y(limit)} y2={y(limit)} strokeDasharray="5 4" strokeWidth="1.5" className="stroke-warning" />
    </svg>
  );
}

function Donut({ parts }: { parts: [string, number, string][] }) {
  const tot = parts.reduce((s, x) => s + x[1], 0); let off = 25;
  return (
    <div className="flex items-center justify-center gap-4 flex-wrap">
      <svg viewBox="0 0 36 36" className="w-36 h-36" role="img" aria-label="Sumber pencatatan">
        <circle cx="18" cy="18" r="15.9" fill="none" strokeWidth="5" className="stroke-base-300" />
        {tot > 0 && parts.map(([n, c, cls]) => { const pc = (c / tot) * 100, el = pc > 0 ? <circle key={n} cx="18" cy="18" r="15.9" fill="none" strokeWidth="5" className={cls} strokeDasharray={`${Math.max(pc - 1, 0.5)} ${101 - pc}`} strokeDashoffset={off} /> : null; off -= pc; return el; })}
        <text x="18" y="19.5" textAnchor="middle" fontSize="6" fontWeight="800" className="fill-base-content">{tot}</text>
        <text x="18" y="25" textAnchor="middle" fontSize="3" className="fill-base-content/60">catatan</text>
      </svg>
      <ul className="text-sm space-y-1.5">{parts.map(([n, c, cls]) => <li key={n}><span className={`inline-block w-2.5 h-2.5 rounded-full mr-2 ${cls.replace('stroke-', 'bg-')}`} />{n} · {tot ? Math.round((c / tot) * 100) : 0}%</li>)}</ul>
    </div>
  );
}

const STAT = ['from-[#3b82f6] to-[#1d5fe0]', 'from-[#1fa9bd] to-[#0e7f93]', 'from-[#5b86ee] to-[#3a5fc9]', 'from-[#1fb08e] to-[#0f7f69]'];

export function Dashboard({ name, vault, privacy, onAdd, onDelete }: { name: string; vault: Vault; privacy: boolean; onAdd: () => void; onDelete: (id: number) => void }) {
  const today = vault.intake.filter((i) => i.date === todayStr());
  const total = r1(today.reduce((s, i) => s + i.sugar, 0));
  const over = total > vault.limit, near = !over && total > vault.limit * 0.8;
  const h = new Date().getHours(), hi = h < 11 ? 'Selamat pagi' : h < 15 ? 'Selamat siang' : h < 18 ? 'Selamat sore' : 'Selamat malam';
  const spoons = Math.min(12, Math.round(total / SDM_GRAM));
  const chip = privacy ? ['Tersamar', 'bg-base-200 text-base-content/70'] : over ? ['Melebihi batas', 'bg-error/15 text-error'] : near ? ['Hampir batas', 'bg-warning/20 text-base-content'] : ['Aman', 'bg-success/15 text-success'];
  const sisa = Math.max(0, r1(vault.limit - total));

  // data 7 hari terakhir
  const keys = [6, 5, 4, 3, 2, 1, 0].map(dayKey);
  const week = vault.intake.filter((i) => keys.includes(i.date));
  const perDay: [string, number][] = keys.map((k) => [DAY[new Date(k + 'T00:00:00').getDay()], r1(vault.intake.filter((i) => i.date === k).reduce((s, i) => s + i.sugar, 0))]);
  const avg = r1(week.reduce((s, i) => s + i.sugar, 0) / 7);
  const src = (s: string) => week.filter((i) => i.source === s).length;
  const parts: [string, number, string][] = [['Cari menu', src('LOKAL'), 'stroke-primary'], ['Barcode', src('BARCODE'), 'stroke-secondary'], ['Label gizi (OCR)', src('OCR'), 'stroke-info']];
  const groups = new Map<string, { n: number; g: number; s: string }>();
  week.forEach((i) => { const c = groups.get(i.name) || { n: 0, g: 0, s: i.source }; c.n++; c.g += i.sugar; groups.set(i.name, c); });
  const top = [...groups.entries()].sort((a, b) => b[1].g - a[1].g).slice(0, 5);
  const m = (v: string | number) => (privacy ? '••' : v);
  const stats: [string, string, string][] = [['Gula hari ini', `${m(total)} g`, `dari batas ${m(vault.limit)} g`], ['Sisa kuota aman', `${m(sisa)} g`, `± ${m(r1(sisa / SDM_GRAM))} sendok makan`], ['Dicatat hari ini', `${m(today.length)}`, 'makanan dan minuman'], ['Rata-rata 7 hari', `${m(avg)} g`, 'per hari']];

  const insights = (
    <>
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-3 lg:col-span-3">
        {stats.map(([t, v, d], k) => <div key={t} className={`rounded-3xl p-4 text-white shadow-md bg-gradient-to-br ${STAT[k]}`}><p className="text-sm font-bold opacity-95">{t}</p><p className="text-3xl font-extrabold leading-tight">{v}</p><p className="text-xs opacity-90">{d}</p></div>)}
      </div>
      <section className={card + ' lg:col-span-2'}><h3 className="font-bold mb-1">Gula per hari (7 hari terakhir)</h3>{privacy ? <p className="text-base-content/60 py-10 text-center">Data disamarkan.</p> : <Bars data={perDay} limit={vault.limit} />}
        <p className="text-xs text-base-content/60"><span className="text-error font-bold">Merah</span>: melebihi batas · garis kuning: batas {vault.limit} g</p></section>
      <section className={card}><h3 className="font-bold mb-2">Sumber pencatatan (7 hari)</h3>{privacy ? <p className="text-base-content/60 py-10 text-center">Data disamarkan.</p> : <Donut parts={parts} />}</section>
      <section className={card + ' lg:col-span-3'}><h3 className="font-bold mb-2">5 penyumbang gula terbanyak (7 hari)</h3>
        {privacy ? <p className="text-base-content/60">Data disamarkan.</p> : top.length === 0 ? <p className="text-base-content/60 py-4">Belum ada data. Mulai mencatat untuk melihat ringkasan.</p> : (
          <div className="overflow-x-auto"><table className="w-full text-sm"><thead><tr className="text-left text-base-content/60 text-xs"><th className="py-2 pr-2">#</th><th>Nama</th><th>Dicatat</th><th>Total gula</th><th className="w-1/3" /></tr></thead>
            <tbody>{top.map(([n, d], k) => <tr key={n} className="border-t border-base-300"><td className="py-2.5 pr-2">{k + 1}</td><td className="font-bold">{n}</td><td>{d.n}×</td><td className="font-bold">{r1(d.g)} g</td><td><div className="h-2 rounded-full bg-base-300"><div className="h-full rounded-full bg-gradient-to-r from-primary to-secondary" style={{ width: Math.round((d.g / top[0][1].g) * 100) + '%' }} /></div></td></tr>)}</tbody></table></div>)}
      </section>
    </>
  );

  return (
    <div className="grid gap-4 lg:grid-cols-3 items-start">
      <div className="lg:col-span-2 relative overflow-hidden rounded-3xl p-6 text-primary-content shadow-lg bg-gradient-to-r from-primary to-secondary">
        <div className="absolute -right-10 -top-10 w-52 h-52 rounded-full bg-white/15" aria-hidden />
        <h2 className="relative text-2xl font-extrabold">{hi}, {privacy ? '•••' : name.split(' ')[0]} 👋</h2>
        <p className="relative mt-1 max-w-md">{privacy ? 'Data disamarkan.' : over ? `Gulamu hari ini sudah melebihi batas. Sebaiknya berhenti dulu dari yang manis.` : `Gulamu hari ini masih dalam batas aman. Sisa kuota ${sisa} g (± ${r1(sisa / SDM_GRAM)} sendok makan).`}</p>
        <span className="relative inline-block mt-3 px-3 py-1 rounded-full bg-white/25 text-sm font-bold">Anjuran Kemenkes: maks. {ANJURAN_G} g per hari</span>
      </div>
      <section className={card + ' hidden lg:block text-center'}><h3 className="font-bold text-left mb-2">Profil</h3>
        <div className="w-16 h-16 rounded-full mx-auto mb-2 grid place-items-center text-2xl font-extrabold text-primary-content bg-gradient-to-br from-primary to-secondary">{privacy ? '•' : name.charAt(0).toUpperCase()}</div>
        <p className="font-bold">{privacy ? '••••' : name}</p><p className="text-sm text-base-content/60">Batas {m(vault.limit)} g per hari</p></section>
      {over && !privacy && <div role="alert" className="lg:col-span-3 rounded-3xl border-2 border-error bg-error/10 p-4 text-error"><b>Batas terlampaui.</b> Total {total} g, batas {vault.limit} g. Sebaiknya berhenti dulu dari makanan atau minuman manis dan perbanyak air putih.</div>}
      <div className="space-y-4">
        <section className={card + ' text-center'}>
          <Ring total={total} limit={vault.limit} privacy={privacy} />
          <span className={`inline-block mt-1 px-4 py-1.5 rounded-full text-sm font-bold ${chip[1]}`}>{chip[0]}</span>
          <p className="mt-3 text-sm">Sisa kuota aman: <b>{privacy ? '••' : sisa} g</b></p>
          <div className="mt-4 bg-warning/15 rounded-2xl p-3 text-sm">
            <p className="text-lg tracking-wide min-h-7" aria-hidden>{privacy ? '' : spoons > 0 ? '🥄'.repeat(spoons) : '—'}</p>
            <p>Setara sekitar <b>{privacy ? '•,•' : r1(total / SDM_GRAM)} sendok makan</b> gula pasir.</p>
          </div>
        </section>
        <button onClick={onAdd} className="w-full py-4 rounded-2xl bg-gradient-to-r from-primary to-secondary text-primary-content font-bold text-lg shadow-md active:scale-[.98] transition">＋ Catat makanan atau minuman</button>
      </div>
      <section className={card + ' lg:col-span-2'}><h3 className="font-bold mb-1">Dicatat hari ini <span className="text-base-content/50 font-semibold">({today.length})</span></h3>
        {today.length === 0 ? <div className="text-center py-10 text-base-content/60"><p className="text-4xl mb-2" aria-hidden>🥗</p><p>Belum ada catatan hari ini.</p><p className="text-sm">Mulai dengan mencari makanan atau scan kemasan.</p></div> : <ul>{today.map((i) => <Row key={i.id} i={i} privacy={privacy} onDelete={onDelete} />)}</ul>}</section>
      <div className="hidden lg:contents">{insights}</div>
      <details className="lg:hidden rounded-3xl bg-base-100 shadow-sm border border-base-300">
        <summary className="cursor-pointer p-4 font-bold">📊 Lihat grafik dan ringkasan</summary>
        <div className="space-y-4 p-3 pt-0">{insights}</div>
      </details>
    </div>
  );
}

export function History({ vault, privacy, onDelete }: { vault: Vault; privacy: boolean; onDelete: (id: number) => void }) {
  return (
    <section className={card + ' max-w-3xl'}><h2 className="text-xl font-extrabold mb-2">Riwayat</h2>
      {vault.intake.length === 0 ? <p className="text-base-content/60 py-4">Riwayat kosong.</p> : <ul>{vault.intake.map((i) => <Row key={i.id} i={i} privacy={privacy} onDelete={onDelete} />)}</ul>}</section>
  );
}

export function Settings({ email, vault, onLimit, onChangePin, onDeleteAll, onDeleteAccount, onLogout }: { email: string; vault: Vault; onLimit: (n: number) => void; onChangePin: (o: string, n: string) => Promise<string>; onDeleteAll: () => void; onDeleteAccount: (pin: string) => Promise<boolean>; onLogout: () => void }) {
  const [limit, setLimit] = useState(vault.limit);
  const [o, setO] = useState(''); const [n, setN] = useState(''); const [n2, setN2] = useState(''); const [pinMsg, setPinMsg] = useState('');
  const [confirm, setConfirm] = useState<'' | 'history' | 'account'>(''); const [dp, setDp] = useState(''); const [dmsg, setDmsg] = useState('');
  const inp = 'border border-base-300 rounded-xl px-3 py-3 text-base w-full';
  const pinIn = (v: string, set: (s: string) => void, ph: string) => <input type="password" inputMode="numeric" maxLength={6} placeholder={ph} className={inp} value={v} onChange={(e) => set(e.target.value.replace(/\D/g, ''))} />;
  return (
    <div className="grid gap-4 lg:grid-cols-2 items-start">
      <section className={card}><p className="font-bold text-lg">{vault.name}</p><p className="text-sm text-base-content/60">{email} · {vault.profile}</p>
        <button onClick={onLogout} className="mt-3 text-sm font-bold text-primary">Keluar</button></section>
      <section className={card + ' space-y-3'}><h3 className="font-bold">Batas gula harian</h3>
        <div className="flex gap-2"><input type="number" min={5} max={150} className={inp} value={limit} onChange={(e) => setLimit(Number(e.target.value))} aria-label="Batas gula harian (gram)" />
          <button disabled={limit < 5 || limit > 150} onClick={() => onLimit(limit)} className="px-4 rounded-xl bg-primary text-primary-content font-bold disabled:bg-base-300 disabled:text-base-content/40">Simpan</button></div>
        <div className="flex gap-2 text-xs font-bold">
          <button onClick={() => setLimit(50)} className="px-3 py-2 rounded-full bg-primary/10 text-primary">Anjuran Kemenkes: 50 g</button>
          <button onClick={() => setLimit(25)} className="px-3 py-2 rounded-full bg-primary/10 text-primary">Lebih ketat: 25 g</button></div>
        {limit > ANJURAN_G && <p role="alert" className="text-sm text-base-content bg-warning/15 rounded-xl p-3">Batas ini di atas anjuran Kemenkes ({ANJURAN_G} g per hari).</p>}
        <div className="text-sm bg-primary/10 rounded-2xl p-3 space-y-1.5 text-base-content">
          <p><b>Batas yang dianjurkan (maksimal, bukan target minimal):</b></p>
          <p>• <b>Kemenkes RI:</b> tidak lebih dari 50 g gula per hari (±4 sendok makan, sekitar 10% dari kebutuhan energi).</p>
          <p>• <b>WHO:</b> kurang dari 10% energi harian (±50 g pada 2.000 kkal), dan lebih baik di bawah 5% (±25 g).</p>
          <p>• Tidak ada kebutuhan gula tambahan minimum. Tubuh mendapat gula alami dari nasi, buah, dan susu.</p>
          <p className="text-xs text-base-content/60">Anjuran umum ini berlaku untuk gula tambahan, sedangkan aplikasi menghitung gula dari label atau perkiraan menu. Jika kamu punya diabetes atau pra-diabetes, ikuti batas dari dokter atau ahli gizi.</p>
        </div></section>
      <section className={card + ' space-y-2'}><h3 className="font-bold">Ganti PIN</h3>
        {pinIn(o, setO, 'PIN lama')}{pinIn(n, setN, 'PIN baru 6 angka')}{pinIn(n2, setN2, 'Ulangi PIN baru')}
        {n2 && n !== n2 && <p className="text-sm text-error">PIN baru tidak sama.</p>}
        {pinMsg && <p role="alert" className="text-sm text-error">{pinMsg}</p>}
        <button disabled={o.length !== 6 || n.length !== 6 || n !== n2} onClick={async () => { const m = await onChangePin(o, n); setPinMsg(m); if (!m) { setO(''); setN(''); setN2(''); } }} className="w-full py-3 rounded-xl bg-primary text-primary-content font-bold disabled:bg-base-300 disabled:text-base-content/40">Ganti PIN</button></section>
      <section className={card}><h3 className="font-bold mb-2">Log aktivitas akun</h3>
        <ul className="text-xs font-mono bg-neutral text-emerald-300 rounded-xl p-3 space-y-1 max-h-40 overflow-y-auto">{vault.logs.map((l, i) => <li key={i}>{l}</li>)}</ul></section>
      <section className={card + ' space-y-3'}><h3 className="font-bold">Hapus data</h3>
        {confirm === '' ? (<>
          <button onClick={() => setConfirm('history')} className="w-full py-3 rounded-xl border border-error/50 text-error font-bold">Hapus semua riwayat</button>
          <button onClick={() => setConfirm('account')} className="w-full py-3 rounded-xl bg-error/10 border border-error/50 text-error font-bold">Hapus akun dan semua data</button></>
        ) : (
          <div role="alertdialog" className="bg-error/10 border border-error/50 rounded-xl p-3 space-y-3">
            <p className="font-bold text-error">{confirm === 'history' ? `Hapus ${vault.intake.length} catatan riwayat? Tindakan ini tidak bisa dibatalkan.` : 'Hapus akun beserta seluruh riwayat secara permanen? Masukkan PIN untuk memastikan.'}</p>
            {confirm === 'account' && pinIn(dp, setDp, 'PIN')}
            {dmsg && <p role="alert" className="text-sm text-error">{dmsg}</p>}
            <div className="flex gap-2"><button disabled={confirm === 'account' && dp.length !== 6} onClick={async () => { if (confirm === 'history') { onDeleteAll(); setConfirm(''); } else if (!(await onDeleteAccount(dp))) setDmsg('PIN salah.'); }} className="flex-1 py-3 rounded-xl bg-error text-error-content font-bold disabled:opacity-50">Ya, hapus</button>
              <button onClick={() => { setConfirm(''); setDp(''); setDmsg(''); }} className="flex-1 py-3 rounded-xl bg-base-100 border font-bold">Batal</button></div></div>)}
      </section>
    </div>
  );
}
