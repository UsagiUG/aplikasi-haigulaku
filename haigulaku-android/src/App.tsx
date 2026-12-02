import { useEffect, useRef, useState } from 'react';
import { Vault, NewItem } from './types';
import { loadCache, saveCache, clearCache, todayStr, nowTime } from './lib/storage';
import { deriveKey, encrypt, decrypt, newSalt, sanitize, isWeakPin, MAX_SUGAR } from './lib/security';
import { supabase, configured } from './lib/supabase';
import { Cache, mergeServer } from './lib/sync';
import { LoginScreen, RegisterScreen, PinScreen, LoadingScreen, ConfigMissing, SetupData } from './components/Auth';
import { Dashboard, History, Settings } from './components/Panels';
import AddIntake from './components/AddIntake';
import { Prefs } from './components/Prefs';

type View = 'loading' | 'login' | 'register' | 'setup' | 'pin' | 'app';
type Tab = 'home' | 'add' | 'history' | 'settings';
type Sync = 'synced' | 'pending' | 'offline' | 'error';
const TABS: [Tab, string, string][] = [['home', 'Beranda', '🏠'], ['add', 'Catat', '➕'], ['history', 'Riwayat', '📖'], ['settings', 'Pengaturan', '⚙️']];
const SYNC: Record<Sync, string> = { synced: '☁️ Tersinkron', pending: '⏳ Menunggu sinkron', offline: '📴 Offline', error: '⚠️ Gagal sinkron' };
const authMsg = (m: string) =>
  /invalid login/i.test(m) ? 'Email atau kata sandi salah.'
  : /already registered|already been registered/i.test(m) ? 'Email sudah terdaftar. Silakan masuk.'
  : /not confirmed/i.test(m) ? 'Email belum dikonfirmasi. Cek kotak masuk emailmu.'
  : /rate limit|too many/i.test(m) ? 'Terlalu banyak percobaan. Coba lagi beberapa menit lagi.'
  : /fetch|network/i.test(m) ? 'Tidak bisa terhubung. Periksa internet.'
  : /password/i.test(m) ? 'Kata sandi tidak memenuhi syarat (minimal 8 karakter).'
  : 'Terjadi kesalahan: ' + m;

export default function App() {
  const [view, setView] = useState<View>(configured ? 'loading' : 'login');
  const [user, setUser] = useState<{ id: string; email: string } | null>(null);
  const [cache, setCache] = useState<Cache | null>(null);
  const cacheRef = useRef<Cache | null>(null);
  const uidRef = useRef<string | null>(null);
  const syncing = useRef(false);
  const [key, setKey] = useState<CryptoKey | null>(null);
  const [vault, setVault] = useState<Vault | null>(null);
  const [tab, setTab] = useState<Tab>('home');
  const [privacy, setPrivacy] = useState(false);
  const [sync, setSync] = useState<Sync>('synced');
  const [toast, setToast] = useState<{ msg: string; warn: boolean } | null>(null);
  const [theme, setTheme] = useState<'haigulaku' | 'dark'>(() => { try { return localStorage.getItem('hg_theme') === 'dark' ? 'dark' : 'haigulaku'; } catch { return 'haigulaku'; } });
  const [big, setBig] = useState<boolean>(() => { try { return localStorage.getItem('hg_big') === '1'; } catch { return false; } });
  useEffect(() => { // preferensi tampilan (bukan data pribadi)
    document.documentElement.setAttribute('data-theme', theme);
    document.documentElement.style.fontSize = big ? '20px' : '';
    try { localStorage.setItem('hg_theme', theme); localStorage.setItem('hg_big', big ? '1' : '0'); } catch { /* abaikan */ }
  }, [theme, big]);
  const prefs = (tone: 'plain' | 'primary') => <Prefs tone={tone} dark={theme === 'dark'} big={big} onDark={() => setTheme(theme === 'dark' ? 'haigulaku' : 'dark')} onBig={() => setBig(!big)} />;

  const say = (msg: string, warn = false) => { setToast({ msg, warn }); setTimeout(() => setToast(null), 4000); };
  const log = (v: Vault, text: string): Vault => ({ ...v, logs: [`${nowTime()} · ${text}`, ...v.logs].slice(0, 20) });
  const writeCache = (c: Cache) => { cacheRef.current = c; setCache(c); if (uidRef.current) saveCache(uidRef.current, c); };

  /* ---------- sinkronisasi dengan Supabase ---------- */
  async function pushNow() {
    const c = cacheRef.current, uid = uidRef.current;
    if (!supabase || !c || !uid || !c.dirty || syncing.current) return;
    if (!navigator.onLine) { setSync('offline'); return; }
    syncing.current = true;
    try {
      const { data: ex, error: e1 } = await supabase.from('vaults').select('updated_at').eq('user_id', uid).maybeSingle();
      if (e1) throw e1;
      if (ex && Date.parse(ex.updated_at) > Date.parse(c.updatedAt)) { setSync('error'); say('Data di server lebih baru (dari perangkat lain). Keluar lalu masuk lagi untuk memuatnya.', true); return; }
      const payload = { salt: c.salt, vault: c.vault, updated_at: c.updatedAt };
      const r = ex ? await supabase.from('vaults').update(payload).eq('user_id', uid) : await supabase.from('vaults').insert({ user_id: uid, ...payload, consent_at: c.consentAt });
      if (r.error) throw r.error;
      const now = cacheRef.current!;
      if (now.updatedAt === c.updatedAt) { writeCache({ ...now, dirty: false }); setSync('synced'); } else setSync('pending');
    } catch { setSync(navigator.onLine ? 'error' : 'offline'); } finally { syncing.current = false; }
  }
  useEffect(() => {
    if (view !== 'app') return;
    const t = setInterval(pushNow, 20000), on = () => pushNow();
    window.addEventListener('online', on);
    return () => { clearInterval(t); window.removeEventListener('online', on); };
  }, [view]);

  /* Setelah login / pulih sesi: ambil data server, gabungkan dengan salinan lokal, lalu minta PIN */
  async function bootstrap(u: { id: string; email: string }) {
    uidRef.current = u.id; setUser(u);
    let row = null, online = true;
    try {
      const { data, error } = await supabase!.from('vaults').select('salt,vault,updated_at,consent_at').eq('user_id', u.id).maybeSingle();
      if (error) throw error; row = data;
    } catch { online = false; }
    const merged = online ? mergeServer(loadCache(u.id), row) : loadCache(u.id);
    if (merged) { writeCache(merged); setSync(merged.dirty ? 'pending' : online ? 'synced' : 'offline'); setView('pin'); }
    else if (online) setView('setup');
    else { setView('login'); say('Tidak bisa terhubung. Periksa internet lalu coba lagi.', true); }
  }
  useEffect(() => {
    if (!supabase) return;
    supabase.auth.getSession().then(({ data }) => { const u = data.session?.user; if (u) bootstrap({ id: u.id, email: u.email || '' }); else setView('login'); }).catch(() => setView('login'));
  }, []);

  /* ---------- akun ---------- */
  async function login(email: string, password: string): Promise<string> {
    const { data, error } = await supabase!.auth.signInWithPassword({ email, password });
    if (error) return authMsg(error.message);
    await bootstrap({ id: data.user.id, email: data.user.email || email });
    return '';
  }
  async function finishSetup(u: { id: string; email: string }, d: { name: string; profile: string; limit: number; pin: string }) {
    uidRef.current = u.id; setUser(u);
    const salt = newSalt(), k = await deriveKey(d.pin, salt);
    const v = log({ limit: d.limit, intake: [], logs: [], name: sanitize(d.name), profile: d.profile }, 'Akun dibuat, persetujuan UU PDP diberikan');
    const now = new Date().toISOString();
    writeCache({ salt, vault: await encrypt(k, v), updatedAt: now, dirty: true, consentAt: now, fails: 0, lockUntil: 0, failLog: [] });
    setKey(k); setVault(v); setTab('home'); setView('app'); setSync('pending'); pushNow();
  }
  async function register(d: SetupData): Promise<string> {
    const { data, error } = await supabase!.auth.signUp({ email: d.email, password: d.password });
    if (error) return authMsg(error.message);
    if (data.user && data.user.identities && data.user.identities.length === 0) return 'Email sudah terdaftar. Silakan masuk.';
    if (!data.session) return 'CONFIRM';
    await finishSetup({ id: data.user!.id, email: d.email }, d);
    return '';
  }
  async function unlock(pin: string): Promise<boolean> {
    const c = cacheRef.current;
    if (!c || c.lockUntil > Date.now()) return false;
    try {
      const k = await deriveKey(pin, c.salt);
      let v = await decrypt<Vault>(k, c.vault);
      v = log(v, 'Masuk dengan PIN');
      if (c.failLog.length) v = log(v, `${c.failLog.length} percobaan PIN gagal sebelum masuk (terakhir ${c.failLog[0]})`);
      setKey(k); setVault(v); setTab('home'); setView('app');
      writeCache({ ...c, fails: 0, lockUntil: 0, failLog: [] });
      return true;
    } catch {
      const f = c.fails + 1, wait = f >= 3 ? Math.min(30 * 2 ** (f - 3), 600) : 0;
      writeCache({ ...c, fails: f, lockUntil: wait ? Date.now() + wait * 1000 : 0, failLog: [new Date().toLocaleString('id-ID'), ...c.failLog].slice(0, 10) });
      return false;
    }
  }
  async function persist(v: Vault, k: CryptoKey, salt?: string) {
    setVault(v);
    const cipher = await encrypt(k, v);
    writeCache({ ...cacheRef.current!, ...(salt ? { salt } : {}), vault: cipher, updatedAt: new Date().toISOString(), dirty: true });
    setSync('pending'); pushNow();
  }
  const commit = (v: Vault) => persist(v, key!);
  async function verifyPin(pin: string): Promise<boolean> {
    const c = cacheRef.current;
    if (!c) return false;
    try { await decrypt(await deriveKey(pin, c.salt), c.vault); return true; }
    catch { if (vault) commit(log(vault, 'Verifikasi PIN gagal')); return false; }
  }
  const lock = () => { setKey(null); setVault(null); setPrivacy(false); setView('pin'); };
  const resetLocal = () => { setKey(null); setVault(null); setPrivacy(false); setUser(null); setCache(null); cacheRef.current = null; uidRef.current = null; setView('login'); };
  async function logout() {
    await pushNow();
    try { await supabase!.auth.signOut(); } catch { /* abaikan */ }
    resetLocal();
  }
  async function wipeAccount(): Promise<boolean> {
    const r = await supabase!.rpc('delete_my_account');
    if (r.error) return false;
    if (uidRef.current) clearCache(uidRef.current);
    try { await supabase!.auth.signOut(); } catch { /* akun sudah terhapus */ }
    resetLocal();
    return true;
  }
  async function deleteAccount(pin: string): Promise<boolean> {
    if (!(await verifyPin(pin))) return false;
    if (!(await wipeAccount())) { say('Gagal menghapus akun. Periksa internet.', true); return false; }
    say('Akun dan seluruh datanya telah dihapus permanen.'); return true;
  }
  async function forgotPin(password: string): Promise<string> {
    if (!user) return 'Terjadi kesalahan.';
    const { error } = await supabase!.auth.signInWithPassword({ email: user.email, password });
    if (error) return authMsg(error.message);
    if (!(await wipeAccount())) return 'Gagal menghapus akun. Periksa internet.';
    say('Akun dihapus. Silakan daftar ulang.'); return '';
  }

  /* Kunci otomatis setelah 5 menit tanpa aktivitas */
  useEffect(() => {
    if (view !== 'app') return;
    let t = 0;
    const reset = () => { clearTimeout(t); t = window.setTimeout(() => { lock(); say('Layar dikunci otomatis karena tidak dipakai.'); }, 5 * 60 * 1000); };
    const ev = ['pointerdown', 'keydown', 'scroll'];
    ev.forEach((e) => window.addEventListener(e, reset)); reset();
    return () => { clearTimeout(t); ev.forEach((e) => window.removeEventListener(e, reset)); };
  }, [view]);

  /* ---------- pencatatan ---------- */
  function addIntake(item: NewItem) {
    if (!vault) return;
    const name = sanitize(item.name);
    if (!name) return say('Nama tidak valid.', true);
    const sugar = Math.min(MAX_SUGAR, Math.max(0, Math.round(item.sugar * 10) / 10));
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
  async function changePin(oldPin: string, pin: string): Promise<string> {
    if (!vault) return 'Terjadi kesalahan.';
    if (!(await verifyPin(oldPin))) return 'PIN lama salah.';
    if (isWeakPin(pin)) return 'PIN baru terlalu mudah ditebak (mis. 123456 atau 111111).';
    const salt = newSalt(), k = await deriveKey(pin, salt);
    setKey(k); await persist(log(vault, 'PIN diganti'), k, salt); say('PIN berhasil diganti.');
    return '';
  }

  /* ---------- tampilan ---------- */
  const inApp = view === 'app' && vault && user;
  return (
    <div className="min-h-screen">
      {toast && <div role="status" className={`fixed top-3 left-1/2 -translate-x-1/2 w-[calc(100%-1.5rem)] max-w-md z-50 p-3 rounded-xl text-sm font-semibold shadow-lg ${toast.warn ? 'bg-warning text-warning-content' : 'bg-neutral text-neutral-content'}`}>{toast.msg}</div>}
      {!inApp ? (
        <div className="min-h-screen flex items-center justify-center sm:p-6">
          <div className="fixed top-3 right-3 z-40">{prefs('plain')}</div>
          <div className="w-full max-w-md min-h-screen sm:min-h-0 sm:h-[760px] sm:rounded-3xl bg-base-100 shadow-xl overflow-hidden flex flex-col">
            {!configured ? <ConfigMissing />
              : view === 'loading' ? <LoadingScreen />
              : view === 'register' ? <RegisterScreen mode="register" onBack={() => setView('login')} onSubmit={register} />
              : view === 'setup' && user ? <RegisterScreen mode="setup" onBack={logout} onSubmit={async (d) => { await finishSetup(user, d); return ''; }} />
              : view === 'pin' && user && cache ? <PinScreen title={user.email} fails={cache.fails} lockUntil={cache.lockUntil} onUnlock={unlock} onBack={logout} onForgot={forgotPin} />
              : <LoginScreen onLogin={login} onRegister={() => setView('register')} />}
          </div>
        </div>
      ) : (
        <div className="min-h-screen lg:flex bg-base-200">
          <aside className="hidden lg:flex w-64 shrink-0 flex-col justify-between bg-base-100 border-r border-base-300 p-6 sticky top-0 h-screen">
            <div>
              <h1 className="text-2xl font-black bg-gradient-to-r from-primary to-secondary bg-clip-text text-transparent w-fit">HaiGulaku</h1>
              <p className="text-sm text-base-content/60 mt-1">{privacy ? 'Data disamarkan' : vault.name}</p>
              <p className="text-xs text-base-content/50 mb-8">{SYNC[sync]}</p>
              <nav className="space-y-2">
                {TABS.map(([t, label, icon]) => <button key={t} onClick={() => setTab(t)} aria-current={tab === t} className={`w-full text-left px-4 py-3 rounded-xl font-bold ${tab === t ? 'bg-gradient-to-r from-primary to-secondary text-primary-content shadow-md' : 'text-base-content/70 hover:bg-base-200'}`}>{icon} {label}</button>)}
              </nav>
            </div>
            <div className="space-y-2 text-sm font-semibold">
              <button onClick={() => setPrivacy(!privacy)} className="w-full px-4 py-3 rounded-xl bg-base-200">{privacy ? 'Tampilkan data' : 'Samarkan data'}</button>
              <button onClick={lock} className="w-full px-4 py-3 rounded-xl bg-base-200">Kunci layar</button>
              <div className="pt-1">{prefs('plain')}</div>
            </div>
          </aside>
          <div className="flex-1 min-w-0 flex flex-col">
            <header className="lg:hidden bg-gradient-to-r from-primary to-secondary text-primary-content px-4 py-3 shadow-md flex items-center justify-between flex-wrap gap-2">
              <div><h1 className="text-lg font-extrabold">HaiGulaku</h1><p className="text-xs opacity-90">{privacy ? 'Data disamarkan' : vault.name} · {SYNC[sync]}</p></div>
              <div className="flex gap-2 text-xs font-semibold">
                <button onClick={() => setPrivacy(!privacy)} className="px-3 py-2 rounded-lg bg-primary-content/15">{privacy ? 'Tampilkan' : 'Samarkan'}</button>
                <button onClick={lock} className="px-3 py-2 rounded-lg bg-primary-content/15">Kunci</button>
              </div>
              <div className="w-full text-xs">{prefs('primary')}</div>
            </header>
            <main className="w-full max-w-5xl mx-auto p-4 sm:p-6 lg:p-10 pb-28 lg:pb-10">
              {tab === 'home' && <Dashboard name={vault.name} vault={vault} privacy={privacy} onAdd={() => setTab('add')} onDelete={deleteOne} />}
              {tab === 'add' && <AddIntake onAdd={addIntake} />}
              {tab === 'history' && <History vault={vault} privacy={privacy} onDelete={deleteOne} />}
              {tab === 'settings' && <Settings email={user.email} vault={vault} onLimit={(n) => commit(log({ ...vault, limit: n }, `Batas diubah ke ${n} g`))} onChangePin={changePin} onDeleteAll={deleteAll} onDeleteAccount={deleteAccount} onLogout={logout} />}
            </main>
            <nav className="lg:hidden fixed bottom-0 inset-x-0 bg-base-100 border-t border-base-300 grid grid-cols-4 z-40">
              {TABS.map(([t, label, icon]) => (
                <button key={t} onClick={() => setTab(t)} aria-current={tab === t} className={`py-2.5 text-xs font-bold ${tab === t ? 'text-primary border-t-4 border-primary' : 'text-base-content/60'}`}><span className="block text-lg leading-none mb-0.5">{icon}</span>{label}</button>
              ))}
            </nav>
          </div>
        </div>
      )}
    </div>
  );
}
