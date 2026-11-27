import { useRef, useState } from 'react';
import { Account, Vault, NewItem } from './types';
import { loadAccounts, saveAccounts, todayStr, nowTime } from './lib/storage';
import { deriveKey, encrypt, decrypt, newSalt, sanitize } from './lib/security';
import { SelectScreen, RegisterScreen, PinScreen } from './components/Auth';
import { Dashboard, History, Settings } from './components/Panels';
import AddIntake from './components/AddIntake';

type View = 'select' | 'register' | 'pin' | 'app';
type Tab = 'home' | 'add' | 'history' | 'settings';
const TABS: [Tab, string][] = [['home', 'Beranda'], ['add', 'Catat'], ['history', 'Riwayat'], ['settings', 'Pengaturan']];

export default function App() {
  const [accounts, setAccounts] = useState<Account[]>(loadAccounts);
  const accRef = useRef(accounts);
  const [view, setView] = useState<View>('select');
  const [selId, setSelId] = useState<string | null>(null);
  const [key, setKey] = useState<CryptoKey | null>(null);
  const [vault, setVault] = useState<Vault | null>(null);
  const [tab, setTab] = useState<Tab>('home');
  const [privacy, setPrivacy] = useState(false);
  const [toast, setToast] = useState<{ msg: string; warn: boolean } | null>(null);

  const acc = accounts.find((a) => a.id === selId) || null;
  const say = (msg: string, warn = false) => { setToast({ msg, warn }); setTimeout(() => setToast(null), 3500); };
  const setAccs = (next: Account[]) => { accRef.current = next; setAccounts(next); saveAccounts(next); };

  async function commit(v: Vault, k = key, id = selId) {
    setVault(v);
    const cipher = await encrypt(k!, v);
    setAccs(accRef.current.map((a) => (a.id === id ? { ...a, vault: cipher } : a)));
  }
  const log = (v: Vault, text: string): Vault => ({ ...v, logs: [`${nowTime()} · ${text}`, ...v.logs].slice(0, 20) });

  async function register(d: { name: string; contact: string; profile: string; limit: number; pin: string }) {
    const salt = newSalt(), k = await deriveKey(d.pin, salt);
    const v: Vault = log({ limit: d.limit, intake: [], logs: [] }, 'Akun dibuat, persetujuan UU PDP diberikan');
    const a: Account = { id: 'u' + Date.now(), name: sanitize(d.name), contact: sanitize(d.contact), profile: d.profile, salt, vault: await encrypt(k, v), createdAt: todayStr() };
    setAccs([...accRef.current, a]);
    setSelId(a.id); setKey(k); setVault(v); setTab('home'); setView('app');
  }
  async function unlock(pin: string): Promise<boolean> {
    if (!acc) return false;
    try {
      const k = await deriveKey(pin, acc.salt);
      const v = await decrypt<Vault>(k, acc.vault);
      setKey(k); setVault(log(v, 'Masuk dengan PIN')); setTab('home'); setView('app');
      return true;
    } catch { return false; }
  }
  const lock = (toList = false) => { setKey(null); setVault(null); setPrivacy(false); if (toList) setSelId(null); setView(toList ? 'select' : 'pin'); };

  function addIntake(item: NewItem) {
    if (!vault) return;
    const name = sanitize(item.name);
    if (!name) return say('Nama tidak valid.', true);
    const sugar = Math.max(0, Math.round(item.sugar * 10) / 10);
    const today = todayStr();
    const before = vault.intake.filter((i) => i.date === today).reduce((s, i) => s + i.sugar, 0);
    const entry = { id: Date.now(), name, sugar, portion: sanitize(item.portion), source: item.source, time: nowTime(), date: today };
    commit(log({ ...vault, intake: [entry, ...vault.intake] }, `Mencatat ${name}`));
    setTab('home');
    if (before + sugar > vault.limit) say(`Batas harian terlampaui: total ${Math.round((before + sugar) * 10) / 10} g dari ${vault.limit} g.`, true);
    else say(`Tercatat: ${name} (${sugar} g gula)`);
  }
  const deleteOne = (id: number) => vault && commit(log({ ...vault, intake: vault.intake.filter((i) => i.id !== id) }, 'Menghapus 1 entri'));
  const deleteAll = () => { if (vault) { commit(log({ ...vault, intake: [] }, 'Seluruh riwayat dihapus')); say('Seluruh riwayat telah dihapus.'); } };
  async function changePin(pin: string) {
    if (!acc || !vault) return;
    const salt = newSalt(), k = await deriveKey(pin, salt), v = log(vault, 'PIN diganti');
    const cipher = await encrypt(k, v);
    setAccs(accRef.current.map((a) => (a.id === acc.id ? { ...a, salt, vault: cipher } : a)));
    setKey(k); setVault(v); say('PIN berhasil diganti.');
  }
  function deleteAccount() {
    setAccs(accRef.current.filter((a) => a.id !== selId));
    lock(true); say('Akun dan seluruh datanya telah dihapus permanen.');
  }

  const authView = view !== 'app' || !vault || !acc;
  return (
    <div className="min-h-screen">
      {toast && <div role="status" className={`fixed top-3 left-1/2 -translate-x-1/2 w-[calc(100%-1.5rem)] max-w-md z-50 p-3 rounded-xl text-sm font-semibold text-white shadow-lg ${toast.warn ? 'bg-amber-600' : 'bg-[#14261f]'}`}>{toast.msg}</div>}
      {authView ? (
        <div className="min-h-screen flex items-center justify-center sm:p-6">
          <div className="w-full max-w-md min-h-screen sm:min-h-0 sm:h-[760px] sm:rounded-3xl bg-[#fbfcfa] shadow-xl overflow-hidden flex flex-col">
            {view === 'register' ? <RegisterScreen onBack={() => setView('select')} onRegister={register} />
              : view === 'pin' && acc ? <PinScreen name={acc.name} onUnlock={unlock} onBack={() => lock(true)} />
              : <SelectScreen accounts={accounts} onPick={(id) => { setSelId(id); setView('pin'); }} onRegister={() => setView('register')} />}
          </div>
        </div>
      ) : (
        <div className="min-h-screen lg:flex bg-[#fbfcfa]">
          <aside className="hidden lg:flex w-64 shrink-0 flex-col justify-between bg-[#1f6f54] text-white p-6 sticky top-0 h-screen">
            <div>
              <h1 className="text-2xl font-extrabold">HaiGulaku</h1>
              <p className="text-sm text-emerald-100 mt-1 mb-8">{privacy ? 'Data disamarkan' : acc.name}</p>
              <nav className="space-y-2">
                {TABS.map(([t, label]) => <button key={t} onClick={() => setTab(t)} aria-current={tab === t} className={`w-full text-left px-4 py-3 rounded-xl font-bold ${tab === t ? 'bg-white text-[#1f6f54]' : 'hover:bg-white/10'}`}>{label}</button>)}
              </nav>
            </div>
            <div className="space-y-2 text-sm font-semibold">
              <button onClick={() => setPrivacy(!privacy)} className="w-full px-4 py-3 rounded-xl bg-white/15">{privacy ? 'Tampilkan data' : 'Samarkan data'}</button>
              <button onClick={() => lock()} className="w-full px-4 py-3 rounded-xl bg-white/15">Kunci layar</button>
            </div>
          </aside>
          <div className="flex-1 min-w-0 flex flex-col">
            <header className="lg:hidden bg-[#1f6f54] text-white px-4 py-3 flex items-center justify-between">
              <div><h1 className="text-lg font-extrabold">HaiGulaku</h1><p className="text-xs text-emerald-100">{privacy ? 'Data disamarkan' : acc.name}</p></div>
              <div className="flex gap-2 text-xs font-semibold">
                <button onClick={() => setPrivacy(!privacy)} className="px-3 py-2 rounded-lg bg-white/15">{privacy ? 'Tampilkan' : 'Samarkan'}</button>
                <button onClick={() => lock()} className="px-3 py-2 rounded-lg bg-white/15">Kunci</button>
              </div>
            </header>
            <main className="w-full max-w-5xl mx-auto p-4 sm:p-6 lg:p-10 pb-28 lg:pb-10">
              {tab === 'home' && <Dashboard vault={vault} privacy={privacy} onAdd={() => setTab('add')} onDelete={deleteOne} />}
              {tab === 'add' && <AddIntake onAdd={addIntake} />}
              {tab === 'history' && <History vault={vault} privacy={privacy} onDelete={deleteOne} />}
              {tab === 'settings' && <Settings acc={acc} vault={vault} onLimit={(n) => commit(log({ ...vault, limit: n }, `Batas diubah ke ${n} g`))} onPin={changePin} onDeleteAll={deleteAll} onDeleteAccount={deleteAccount} onLogout={() => lock(true)} />}
            </main>
            <nav className="lg:hidden fixed bottom-0 inset-x-0 bg-white border-t grid grid-cols-4 z-40">
              {TABS.map(([t, label]) => (
                <button key={t} onClick={() => setTab(t)} aria-current={tab === t} className={`py-4 text-sm font-bold ${tab === t ? 'text-[#1f6f54] border-t-4 border-[#1f6f54]' : 'text-slate-500'}`}>{label}</button>
              ))}
            </nav>
          </div>
        </div>
      )}
    </div>
  );
}
