import { useState } from 'react';
import { Account, Vault, Intake } from '../types';
import { todayStr } from '../lib/storage';
import { SDM_GRAM } from '../data';

const card = 'bg-white rounded-2xl p-4 border border-slate-200';
const mask = (s: string | number, on: boolean) => (on ? '••' : s);
const r1 = (n: number) => Math.round(n * 10) / 10;

function Row({ i, privacy, onDelete }: { i: Intake; privacy: boolean; onDelete: (id: number) => void }) {
  return (
    <li className="flex items-center justify-between gap-3 py-3 border-b last:border-0">
      <div><p className="font-bold">{privacy ? '••••••••' : i.name}</p><p className="text-sm text-slate-500">{i.portion} · {i.source} · {i.date === todayStr() ? 'hari ini' : i.date} {i.time}</p></div>
      <div className="flex items-center gap-3"><span className="font-extrabold text-[#1f6f54]">+{mask(i.sugar, privacy)} g</span>
        <button onClick={() => onDelete(i.id)} className="text-sm font-bold text-rose-600 px-2 py-2" aria-label={`Hapus ${i.name}`}>Hapus</button></div>
    </li>
  );
}

export function Dashboard({ vault, privacy, onAdd, onDelete }: { vault: Vault; privacy: boolean; onAdd: () => void; onDelete: (id: number) => void }) {
  const today = vault.intake.filter((i) => i.date === todayStr());
  const total = r1(today.reduce((s, i) => s + i.sugar, 0));
  const over = total > vault.limit, pct = Math.min(100, (total / vault.limit) * 100);
  return (
    <div className="grid gap-4 lg:grid-cols-2 items-start">
      {over && !privacy && <div role="alert" className="lg:col-span-2 rounded-2xl border-2 border-rose-500 bg-rose-50 p-4 text-rose-900"><b>Batas terlampaui.</b> Total {total} g, batas {vault.limit} g. Sebaiknya berhenti dulu dari makanan atau minuman manis.</div>}
      <div className="space-y-4">
      <section className={card}>
        <p className="text-sm text-slate-500">Gula hari ini</p>
        <p className="text-5xl font-extrabold">{mask(total, privacy)}<span className="text-lg font-semibold text-slate-500"> / {mask(vault.limit, privacy)} g</span></p>
        <div className="h-4 rounded-full bg-slate-100 mt-3 overflow-hidden"><div className={`h-full ${over ? 'bg-rose-500' : pct > 80 ? 'bg-amber-500' : 'bg-emerald-500'}`} style={{ width: privacy ? '50%' : pct + '%' }} /></div>
        <p className="mt-2 text-sm">Sisa kuota aman: <b>{privacy ? '••' : Math.max(0, r1(vault.limit - total))} g</b></p>
        <p className="mt-3 bg-amber-50 rounded-xl p-3 text-sm">Setara sekitar <b>{privacy ? '•,•' : r1(total / SDM_GRAM)} sendok makan</b> gula pasir.</p>
      </section>
      <button onClick={onAdd} className="w-full py-4 rounded-2xl bg-[#1f6f54] text-white font-bold text-lg">Catat makanan atau minuman</button>
      </div>
      <section className={card}><h3 className="font-bold">Dicatat hari ini ({today.length})</h3>
        {today.length === 0 ? <p className="text-slate-500 py-4">Belum ada catatan. Mulai dengan mencari makanan atau scan kemasan.</p> : <ul>{today.map((i) => <Row key={i.id} i={i} privacy={privacy} onDelete={onDelete} />)}</ul>}</section>
    </div>
  );
}

export function History({ vault, privacy, onDelete }: { vault: Vault; privacy: boolean; onDelete: (id: number) => void }) {
  return (
    <section className={card + ' max-w-3xl'}><h2 className="text-xl font-extrabold mb-2">Riwayat</h2>
      {vault.intake.length === 0 ? <p className="text-slate-500 py-4">Riwayat kosong.</p> : <ul>{vault.intake.map((i) => <Row key={i.id} i={i} privacy={privacy} onDelete={onDelete} />)}</ul>}</section>
  );
}

export function Settings({ acc, vault, onLimit, onPin, onDeleteAll, onDeleteAccount, onLogout }: { acc: Account; vault: Vault; onLimit: (n: number) => void; onPin: (p: string) => void; onDeleteAll: () => void; onDeleteAccount: () => void; onLogout: () => void }) {
  const [limit, setLimit] = useState(vault.limit); const [pin, setPin] = useState('');
  const [confirm, setConfirm] = useState<'' | 'history' | 'account'>('');
  const inp = 'border border-slate-300 rounded-xl px-3 py-3 text-base';
  return (
    <div className="grid gap-4 lg:grid-cols-2 items-start">
      <section className={card}><p className="font-bold text-lg">{acc.name}</p><p className="text-sm text-slate-500">{acc.contact} · {acc.profile}</p>
        <button onClick={onLogout} className="mt-3 text-sm font-bold text-[#1f6f54]">Keluar</button></section>
      <section className={card}><h3 className="font-bold mb-2">Batas gula harian</h3>
        <div className="flex gap-2"><input type="number" min={5} max={150} className={inp + ' flex-1'} value={limit} onChange={(e) => setLimit(Number(e.target.value))} />
          <button disabled={limit < 5 || limit > 150} onClick={() => onLimit(limit)} className="px-4 rounded-xl bg-[#1f6f54] text-white font-bold disabled:bg-slate-300">Simpan</button></div></section>
      <section className={card}><h3 className="font-bold mb-2">Ganti PIN</h3>
        <div className="flex gap-2"><input type="password" inputMode="numeric" maxLength={6} placeholder="PIN baru 6 angka" className={inp + ' flex-1'} value={pin} onChange={(e) => setPin(e.target.value.replace(/\D/g, ''))} />
          <button disabled={pin.length !== 6} onClick={() => { onPin(pin); setPin(''); }} className="px-4 rounded-xl bg-[#1f6f54] text-white font-bold disabled:bg-slate-300">Ganti</button></div></section>
      <section className={card}><h3 className="font-bold mb-2">Log aktivitas akun</h3>
        <ul className="text-xs font-mono bg-[#14261f] text-emerald-300 rounded-xl p-3 space-y-1 max-h-32 overflow-y-auto">{vault.logs.map((l, i) => <li key={i}>{l}</li>)}</ul></section>
      <section className={card + ' space-y-3'}><h3 className="font-bold">Hapus data</h3>
        {confirm === '' ? (<>
          <button onClick={() => setConfirm('history')} className="w-full py-3 rounded-xl border border-rose-300 text-rose-700 font-bold">Hapus semua riwayat</button>
          <button onClick={() => setConfirm('account')} className="w-full py-3 rounded-xl bg-rose-50 border border-rose-300 text-rose-700 font-bold">Hapus akun dan semua data</button></>
        ) : (
          <div role="alertdialog" className="bg-rose-50 border border-rose-300 rounded-xl p-3 space-y-3">
            <p className="font-bold text-rose-900">{confirm === 'history' ? `Hapus ${vault.intake.length} catatan riwayat? Tindakan ini tidak bisa dibatalkan.` : 'Hapus akun beserta seluruh riwayat secara permanen?'}</p>
            <div className="flex gap-2"><button onClick={() => { confirm === 'history' ? onDeleteAll() : onDeleteAccount(); setConfirm(''); }} className="flex-1 py-3 rounded-xl bg-rose-600 text-white font-bold">Ya, hapus</button>
              <button onClick={() => setConfirm('')} className="flex-1 py-3 rounded-xl bg-white border font-bold">Batal</button></div></div>)}
      </section>
    </div>
  );
}
