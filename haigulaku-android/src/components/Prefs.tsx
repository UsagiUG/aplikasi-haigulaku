export function Prefs({ dark, big, onDark, onBig, tone = 'plain' }: { dark: boolean; big: boolean; onDark: () => void; onBig: () => void; tone?: 'plain' | 'primary' }) {
  const c = `px-3 py-2 rounded-lg text-sm font-bold ${tone === 'primary' ? 'bg-primary-content/15' : 'bg-base-200 text-base-content border border-base-300'}`;
  return (
    <div className="flex gap-2">
      <button onClick={onDark} aria-pressed={dark} aria-label={dark ? 'Pakai tema terang' : 'Pakai tema gelap'} className={c}>{dark ? '☀️ Terang' : '🌙 Gelap'}</button>
      <button onClick={onBig} aria-pressed={big} aria-label="Huruf besar" className={c}>{big ? 'A− Normal' : 'A+ Besar'}</button>
    </div>
  );
}
