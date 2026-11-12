import React, { useState, useEffect } from 'react';
import { 
  Heart, Plus, Camera, Search, Trash2, AlertTriangle, 
  Settings, History, Home, CheckCircle2, RefreshCw, Barcode, 
  Sparkles, ShieldCheck, ChevronRight, Info, AlertCircle
} from 'lucide-react';

// Dataset Makanan Lokal Nusantara (Mock Database)
const LOCAL_FOODS = [
  { id: 'lf1', name: 'Nasi Gudeg Jogja', servingUnit: 'piring', defaultGram: 150, sugarPerServing: 18, desc: 'Manis gurih khas Yogyakarta' },
  { id: 'lf2', name: 'Es Cendol / Dawet', servingUnit: 'gelas', defaultGram: 200, sugarPerServing: 25, desc: 'Mengandung santan & gula merah' },
  { id: 'lf3', name: 'Kue Hajatan / Apem', servingUnit: 'potong', defaultGram: 50, sugarPerServing: 12, desc: 'Kue tradisional manis' },
  { id: 'lf4', name: 'Nasi Goreng Spesial', servingUnit: 'piring', defaultGram: 200, sugarPerServing: 6, desc: 'Kecap manis & bumbu' },
  { id: 'lf5', name: 'Teh Manis Hangat', servingUnit: 'cangkir', defaultGram: 150, sugarPerServing: 14, desc: 'Gula pasir 1.5 sendok' },
  { id: 'lf6', name: 'Bubur Sumsum', servingUnit: 'mangkok', defaultGram: 150, sugarPerServing: 22, desc: 'Dengan kuah kinca gula jawa' }
];

// Mock Products untuk Barcode Scanner (Simulasi Open Food Facts)
const BARCODE_PRODUCTS = {
  '8991001100114': { name: 'Teh Botol Sosro 450ml', sugar: 29, brand: 'PT Sinar Sosro', code: '8991001100114' },
  '8996001600123': { name: 'Ultra Milk Rasa Cokelat 250ml', sugar: 19, brand: 'Ultrajaya', code: '8996001600123' },
  '8992753123456': { name: 'Biskuit Roma Kelapa', sugar: 11, brand: 'Mayora', code: '8992753123456' }
};

export default function App() {
  // Navigation State
  const [activeTab, setActiveTab] = useState('dashboard'); // 'dashboard', 'add', 'history', 'settings'
  const [addMethod, setAddMethod] = useState('search'); // 'search', 'barcode', 'ocr'

  // User Preferences & State (SRS FR-01)
  const [dailyLimit, setDailyLimit] = useState(30); // Default 30g gula/hari
  const [userName, setUserName] = useState('Pak Asdi'); // Persona default
  
  // Intake Log Entries
  const [intakeList, setIntakeList] = useState([
    { id: 1, name: 'Teh Manis Hangat', sugar: 14, time: '07:30', source: 'MANUAL', portion: '1 cangkir' },
    { id: 2, name: 'Kue Hajatan / Apem', sugar: 12, time: '10:15', source: 'MANUAL', portion: '1 potong' }
  ]);

  // Toast Notification State
  const [toast, setToast] = useState<{ message: string; type: string } | null>(null);


  const showToast = (message: string, type: string = 'success') => {
    setToast({ message, type });
    setTimeout(() => setToast(null), 3000);
  };

  // Calculations (SRS FR-07, FR-09)
  const totalSugarToday = intakeList.reduce((sum, item) => sum + item.sugar, 0);
  const remainingSugar = dailyLimit - totalSugarToday;
  const isExceeded = totalSugarToday > dailyLimit;
  // Konversi Gram ke Sendok Makan (1 sdm ≈ 15 gram gula) (FR-09)
  const tablespoonsValue = (totalSugarToday / 15).toFixed(1);

  // Helper Add Item
  const handleAddIntake = (item: any) => {
    const newItem = {
      id: Date.now(),
      name: item.name,
      sugar: Number(item.sugar),
      time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      source: item.source || 'MANUAL',
      portion: item.portion || '1 Porsi'
    };
    
    const newTotal = totalSugarToday + Number(item.sugar);
    setIntakeList([newItem, ...intakeList]);
    setActiveTab('dashboard');

    if (newTotal > dailyLimit) {
      showToast(`Peringatan! Total konsumsi (${newTotal}g) telah melebihi batas harian!`, 'warning');
    } else {
      showToast(`Berhasil mencatat ${item.name} (${item.sugar}g gula)`);
    }
  };

  const handleDeleteIntake = (id: number | string) => {
    const item = intakeList.find(i => i.id === id);
    setIntakeList(intakeList.filter(i => i.id !== id));
    showToast(`Dihapus: ${item ? item.name : 'Entri'}`);
  };

  return (
    <div className="min-h-screen bg-slate-900 flex justify-center items-center p-0 sm:p-4 font-sans text-slate-800">
      {/* Container Frame Smartphone Android */}
      <div className="w-full max-w-md bg-slate-50 min-h-screen sm:min-h-[844px] sm:max-h-[844px] sm:rounded-[40px] shadow-2xl flex flex-col overflow-hidden relative border-4 border-slate-700">
        
        {/* Status Bar Top Simulator */}
        <div className="bg-emerald-700 text-white px-5 pt-3 pb-2 flex justify-between items-center text-xs font-semibold select-none">
          <span>09:41</span>
          <div className="flex items-center space-x-2">
            <span className="text-[10px] bg-emerald-800 px-1.5 py-0.5 rounded">4G</span>
            <span>85%</span>
          </div>
        </div>

        {/* Top Header App */}
        <header className="bg-emerald-600 text-white px-5 py-3 shadow-md flex justify-between items-center">
          <div className="flex items-center space-x-2">
            <div className="bg-white p-1.5 rounded-full text-emerald-600 font-bold shadow">
              <Heart className="w-5 h-5 fill-emerald-600" />
            </div>
            <div>
              <h1 className="font-extrabold text-lg leading-tight tracking-wide">HaiGulaku</h1>
              <p className="text-[11px] text-emerald-100">Pantau Gula Harian Nusantara</p>
            </div>
          </div>
          <div className="text-right">
            <span className="text-xs bg-emerald-700 px-2.5 py-1 rounded-full text-emerald-100 border border-emerald-500 font-medium">
              {userName}
            </span>
          </div>
        </header>

        {/* Floating Toast Notification */}
        {toast && (
          <div className={`absolute top-16 left-4 right-4 z-50 p-3 rounded-xl shadow-lg text-sm flex items-center space-x-2 transition-all duration-300 ${
            toast.type === 'warning' ? 'bg-amber-500 text-white font-bold' : 'bg-slate-800 text-white'
          }`}>
            {toast.type === 'warning' ? <AlertTriangle className="w-5 h-5 shrink-0 text-amber-200" /> : <CheckCircle2 className="w-5 h-5 text-emerald-400 shrink-0" />}
            <span className="flex-1">{toast.message}</span>
          </div>
        )}

        {/* MAIN BODY CONTAINER (Scrollable) */}
        <main className="flex-1 overflow-y-auto p-4 space-y-4 pb-24">
          
          {/* TAB 1: DASHBOARD UTAMA (FR-01, FR-07, FR-08, FR-09) */}
          {activeTab === 'dashboard' && (
            <div className="space-y-4">
              
              {/* Banner Peringatan Jika Melebihi Batas (FR-08) */}
              {isExceeded && (
                <div className="bg-rose-50 border-2 border-rose-500 rounded-2xl p-4 flex items-start space-x-3 text-rose-800 shadow-sm animate-pulse">
                  <AlertCircle className="w-6 h-6 text-rose-600 shrink-0 mt-0.5" />
                  <div>
                    <h3 className="font-bold text-sm text-rose-900">Peringatan: Batas Terlampaui!</h3>
                    <p className="text-xs mt-0.5 leading-relaxed">
                      Total konsumsi gula Anda ({totalSugarToday}g) telah melebihi batas aman harian ({dailyLimit}g). Harap kurangi makanan manis hari ini.
                    </p>
                  </div>
                </div>
              )}

              {/* Progress Card Kuota Gula Harian (FR-07, FR-09) */}
              <div className="bg-white rounded-2xl p-5 shadow-sm border border-slate-200 space-y-4">
                <div className="flex justify-between items-center border-b border-slate-100 pb-3">
                  <div>
                    <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">Total Konsumsi Hari Ini</span>
                    <div className="flex items-baseline space-x-1 mt-0.5">
                      <span className={`text-3xl font-extrabold ${isExceeded ? 'text-rose-600' : 'text-slate-800'}`}>
                        {totalSugarToday}
                      </span>
                      <span className="text-sm font-semibold text-slate-500">/ {dailyLimit} gram</span>
                    </div>
                  </div>
                  
                  {/* Status Indicator Badge */}
                  <div className={`px-3 py-1.5 rounded-xl text-xs font-bold flex items-center space-x-1 ${
                    isExceeded ? 'bg-rose-100 text-rose-700' : 'bg-emerald-100 text-emerald-800'
                  }`}>
                    <span>{isExceeded ? 'Bahaya' : 'Aman'}</span>
                  </div>
                </div>

                {/* Visual Progress Bar */}
                <div>
                  <div className="w-full bg-slate-100 h-3.5 rounded-full overflow-hidden p-0.5 border border-slate-200">
                    <div 
                      className={`h-full rounded-full transition-all duration-500 ${
                        isExceeded ? 'bg-rose-500' : totalSugarToday > dailyLimit * 0.8 ? 'bg-amber-500' : 'bg-emerald-500'
                      }`}
                      style={{ width: `${Math.min((totalSugarToday / dailyLimit) * 100, 100)}%` }}
                    />
                  </div>
                  <div className="flex justify-between text-[11px] text-slate-500 mt-1.5 font-medium">
                    <span>Sisa Kuota: <strong>{remainingSugar > 0 ? remainingSugar : 0}g</strong></span>
                    <span>{Math.round((totalSugarToday / dailyLimit) * 100)}% Terpakai</span>
                  </div>
                </div>

                {/* Analogi Sederhana Sendok Makan (FR-09) - Ramah Lansia */}
                <div className="bg-amber-50 border border-amber-200 rounded-xl p-3 flex items-center space-x-3">
                  <div className="bg-amber-500 text-white p-2 rounded-lg font-bold text-xs shrink-0">
                    Sdm
                  </div>
                  <div>
                    <span className="text-xs text-amber-900 font-medium block">Analogi Takaran Sederhana:</span>
                    <p className="text-sm font-bold text-amber-950">
                      Setara ± <span className="text-amber-700 text-base">{tablespoonsValue}</span> Sendok Makan Gula Pasir
                    </p>
                  </div>
                </div>
              </div>

              {/* Quick Action Button */}
              <button 
                onClick={() => setActiveTab('add')}
                className="w-full bg-emerald-600 hover:bg-emerald-700 text-white font-bold py-3.5 px-4 rounded-2xl shadow-md flex justify-center items-center space-x-2 transition text-sm active:scale-95"
              >
                <Plus className="w-5 h-5" />
                <span>Tambah Asupan Gula Baru</span>
              </button>

              {/* Daftar Catatan Hari Ini */}
              <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200">
                <div className="flex justify-between items-center mb-3">
                  <h3 className="font-bold text-slate-800 text-sm flex items-center space-x-1.5">
                    <History className="w-4 h-4 text-emerald-600" />
                    <span>Riwayat Konsumsi Hari Ini</span>
                  </h3>
                  <span className="text-xs bg-slate-100 text-slate-600 px-2 py-0.5 rounded-full font-medium">
                    {intakeList.length} Entri
                  </span>
                </div>

                {intakeList.length === 0 ? (
                  <div className="text-center py-8 text-slate-400 space-y-2">
                    <Info className="w-8 h-8 mx-auto stroke-1" />
                    <p className="text-xs">Belum ada makanan/minuman yang dicatat hari ini.</p>
                  </div>
                ) : (
                  <div className="space-y-2.5">
                    {intakeList.map((item) => (
                      <div key={item.id} className="flex justify-between items-center p-3 bg-slate-50 hover:bg-slate-100/80 rounded-xl border border-slate-100 transition">
                        <div className="space-y-0.5">
                          <div className="flex items-center space-x-2">
                            <span className="font-bold text-sm text-slate-800">{item.name}</span>
                            <span className={`text-[10px] px-1.5 py-0.2 rounded font-semibold ${
                              item.source === 'BARCODE' ? 'bg-blue-100 text-blue-700' : 
                              item.source === 'OCR' ? 'bg-purple-100 text-purple-700' : 'bg-emerald-100 text-emerald-700'
                            }`}>
                              {item.source}
                            </span>
                          </div>
                          <p className="text-xs text-slate-500">Porsi: {item.portion} • {item.time} WIB</p>
                        </div>
                        <div className="flex items-center space-x-3">
                          <span className="font-extrabold text-emerald-700 text-sm">+{item.sugar}g</span>
                          <button 
                            onClick={() => handleDeleteIntake(item.id)}
                            className="text-slate-400 hover:text-rose-500 p-1.5 rounded-lg hover:bg-rose-50 transition"
                            title="Hapus Catatan"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

            </div>
          )}

          {/* TAB 2: CATAT ASUPAN (METODE: SEARCH, BARCODE, OCR) */}
          {activeTab === 'add' && (
            <div className="space-y-4">
              
              {/* Header Navigation Tab Selector */}
              <div className="bg-slate-200 p-1 rounded-2xl flex text-xs font-bold text-slate-700 shadow-inner">
                <button
                  onClick={() => setAddMethod('search')}
                  className={`flex-1 py-2.5 rounded-xl transition flex justify-center items-center space-x-1 ${
                    addMethod === 'search' ? 'bg-white text-emerald-700 shadow-sm' : 'hover:bg-slate-300/50'
                  }`}
                >
                  <Search className="w-4 h-4" />
                  <span>Cari Makanan</span>
                </button>
                <button
                  onClick={() => setAddMethod('barcode')}
                  className={`flex-1 py-2.5 rounded-xl transition flex justify-center items-center space-x-1 ${
                    addMethod === 'barcode' ? 'bg-white text-emerald-700 shadow-sm' : 'hover:bg-slate-300/50'
                  }`}
                >
                  <Barcode className="w-4 h-4" />
                  <span>Scan Barcode</span>
                </button>
                <button
                  onClick={() => setAddMethod('ocr')}
                  className={`flex-1 py-2.5 rounded-xl transition flex justify-center items-center space-x-1 ${
                    addMethod === 'ocr' ? 'bg-white text-emerald-700 shadow-sm' : 'hover:bg-slate-300/50'
                  }`}
                >
                  <Camera className="w-4 h-4" />
                  <span>OCR Label Gizi</span>
                </button>
              </div>

              {/* METHOD 1: TEXT SEARCH LOKAL NUSANTARA (FR-02, FR-03) */}
              {addMethod === 'search' && (
                <TextSearchModule onAdd={handleAddIntake} />
              )}

              {/* METHOD 2: BARCODE SCANNER (FR-04) */}
              {addMethod === 'barcode' && (
                <BarcodeScannerModule onAdd={handleAddIntake} />
              )}

              {/* METHOD 3: OCR LABEL SCANNER (FR-05, FR-06) */}
              {addMethod === 'ocr' && (
                <OCRScannerModule onAdd={handleAddIntake} />
              )}

            </div>
          )}

          {/* TAB 3: HISTORI DETAIL */}
          {activeTab === 'history' && (
            <div className="space-y-4">
              <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200">
                <h2 className="font-bold text-slate-800 text-base mb-3 flex items-center space-x-2">
                  <History className="w-5 h-5 text-emerald-600" />
                  <span>Riwayat Lengkap Konsumsi</span>
                </h2>
                <div className="space-y-3">
                  {intakeList.map((item) => (
                    <div key={item.id} className="p-3 bg-slate-50 rounded-xl border border-slate-200 flex justify-between items-center">
                      <div>
                        <h4 className="font-bold text-slate-800 text-sm">{item.name}</h4>
                        <p className="text-xs text-slate-500">
                          {item.portion} • Metrologi: {item.source} • {item.time} WIB
                        </p>
                      </div>
                      <div className="text-right">
                        <span className="font-extrabold text-emerald-700 block text-sm">+{item.sugar} gram</span>
                        <span className="text-[10px] text-slate-400">≈ {(item.sugar / 15).toFixed(1)} sdm</span>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          )}

          {/* TAB 4: PENGATURAN & NFR CONFIGURATION */}
          {activeTab === 'settings' && (
            <div className="space-y-4">
              <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200 space-y-4">
                <h2 className="font-bold text-slate-800 text-base flex items-center space-x-2 border-b pb-2">
                  <Settings className="w-5 h-5 text-emerald-600" />
                  <span>Pengaturan Batas & Profil</span>
                </h2>

                {/* FR-01: Atur Batas Asupan Gula Harian */}
                <div className="space-y-2">
                  <label className="text-xs font-bold text-slate-700 block">
                    Batas Asupan Gula Harian (Gram)
                  </label>
                  <div className="flex items-center space-x-2">
                    <input 
                      type="number" 
                      value={dailyLimit}
                      onChange={(e) => setDailyLimit(Number(e.target.value))}
                      className="w-full bg-slate-50 border border-slate-300 rounded-xl p-2.5 text-sm font-bold text-slate-800 focus:ring-2 focus:ring-emerald-500 outline-none"
                    />
                    <span className="text-xs font-semibold text-slate-500">Gram/Hari</span>
                  </div>
                  <p className="text-[11px] text-slate-500">
                    *Rekomendasi standar WHO/Kemenkes RI untuk pra-diabetes adalah maksimal 25g - 30g per hari.
                  </p>
                </div>

                {/* Ganti Persona Pengguna */}
                <div className="space-y-2 pt-2 border-t">
                  <label className="text-xs font-bold text-slate-700 block">
                    Ganti Profil Pengguna (Persona)
                  </label>
                  <div className="grid grid-cols-2 gap-2">
                    <button
                      onClick={() => setUserName('Pak Asdi (Lansia)')}
                      className={`p-2.5 rounded-xl border text-xs font-bold transition ${
                        userName.includes('Asdi') ? 'border-emerald-600 bg-emerald-50 text-emerald-800' : 'border-slate-200 text-slate-600'
                      }`}
                    >
                      Pak Asdi (67 Th - Lansia)
                    </button>
                    <button
                      onClick={() => setUserName('Rani (Pekerja)')}
                      className={`p-2.5 rounded-xl border text-xs font-bold transition ${
                        userName.includes('Rani') ? 'border-emerald-600 bg-emerald-50 text-emerald-800' : 'border-slate-200 text-slate-600'
                      }`}
                    >
                      Rani (29 Th - Pekerja)
                    </button>
                  </div>
                </div>

                {/* Compliance & Security Information (NFR-02, NFR-05) */}
                <div className="bg-slate-50 rounded-xl p-3 border border-slate-200 text-xs space-y-1.5 pt-3">
                  <div className="flex items-center space-x-1.5 text-emerald-700 font-bold">
                    <ShieldCheck className="w-4 h-4" />
                    <span>Keamanan & Privasi (UU PDP compliant)</span>
                  </div>
                  <p className="text-[11px] text-slate-500 leading-relaxed">
                    Data riwayat enkripsi HTTPS TLS 1.2+ (NFR-02). Hak akses data terlindungi sesuai UU No. 27 Tahun 2022 (NFR-05).
                  </p>
                </div>
              </div>
            </div>
          )}

        </main>

        {/* FOOTER NAVIGATION BAR (Android System Navigation) */}
        <nav className="absolute bottom-0 left-0 right-0 bg-white border-t border-slate-200 px-4 py-2 flex justify-around items-center z-40">
          <button 
            onClick={() => setActiveTab('dashboard')}
            className={`flex flex-col items-center space-y-1 transition ${activeTab === 'dashboard' ? 'text-emerald-600 font-bold' : 'text-slate-400'}`}
          >
            <Home className="w-5 h-5" />
            <span className="text-[10px]">Beranda</span>
          </button>
          
          <button 
            onClick={() => setActiveTab('add')}
            className={`flex flex-col items-center space-y-1 transition ${activeTab === 'add' ? 'text-emerald-600 font-bold' : 'text-slate-400'}`}
          >
            <div className="bg-emerald-600 text-white p-2 rounded-full -mt-5 shadow-lg border-2 border-white">
              <Plus className="w-5 h-5" />
            </div>
            <span className="text-[10px]">Catat</span>
          </button>

          <button 
            onClick={() => setActiveTab('history')}
            className={`flex flex-col items-center space-y-1 transition ${activeTab === 'history' ? 'text-emerald-600 font-bold' : 'text-slate-400'}`}
          >
            <History className="w-5 h-5" />
            <span className="text-[10px]">Riwayat</span>
          </button>

          <button 
            onClick={() => setActiveTab('settings')}
            className={`flex flex-col items-center space-y-1 transition ${activeTab === 'settings' ? 'text-emerald-600 font-bold' : 'text-slate-400'}`}
          >
            <Settings className="w-5 h-5" />
            <span className="text-[10px]">Pengaturan</span>
          </button>
        </nav>

      </div>
    </div>
  );
}

// ==========================================
// SUB-MODULE 1: SEARCH NUSANTARA (FR-02, FR-03)
// ==========================================
function TextSearchModule({ onAdd }: { onAdd: (item: any) => void }) {
  const [searchTerm, setSearchTerm] = useState('');
  const [selectedFood, setSelectedFood] = useState<any>(null);
  const [portionCount, setPortionCount] = useState(1);

  const filteredFoods = LOCAL_FOODS.filter(food => 
    food.name.toLowerCase().includes(searchTerm.toLowerCase())
  );

  const calculatedSugar = selectedFood ? selectedFood.sugarPerServing * portionCount : 0;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedFood) return;
    onAdd({
      name: selectedFood.name,
      sugar: calculatedSugar,
      portion: `${portionCount} ${selectedFood.servingUnit}`,
      source: 'LOKAL'
    });
  };

  return (
    <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200 space-y-4">
      <div>
        <h3 className="font-bold text-slate-800 text-sm">Pencarian Makanan Nusantara</h3>
        <p className="text-xs text-slate-500">Ketik nama makanan tradisional/lokal (Ramah Lansia)</p>
      </div>

      {/* Input Search Box */}
      <div className="relative">
        <Search className="w-4 h-4 text-slate-400 absolute left-3 top-3.5" />
        <input 
          type="text"
          placeholder="Cari contoh: Gudeg, Es Cendol, Nasi Goreng..."
          value={searchTerm}
          onChange={(e) => setSearchTerm(e.target.value)}
          className="w-full bg-slate-50 border border-slate-200 rounded-xl pl-9 pr-3 py-2.5 text-xs text-slate-800 font-medium focus:ring-2 focus:ring-emerald-500 outline-none"
        />
      </div>

      {/* List Hasil Pencarian */}
      {!selectedFood && (
        <div className="space-y-2 max-h-56 overflow-y-auto">
          {filteredFoods.map(food => (
            <div 
              key={food.id}
              onClick={() => setSelectedFood(food)}
              className="p-3 bg-slate-50 hover:bg-emerald-50 hover:border-emerald-300 border border-slate-200 rounded-xl cursor-pointer transition flex justify-between items-center"
            >
              <div>
                <h4 className="font-bold text-xs text-slate-800">{food.name}</h4>
                <p className="text-[11px] text-slate-500">{food.desc}</p>
              </div>
              <div className="text-right">
                <span className="text-xs font-bold text-emerald-700">~{food.sugarPerServing}g gula</span>
                <span className="text-[10px] text-slate-400 block">per {food.servingUnit}</span>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Modal / Form Detail Porsi Takaran Rumah Tangga (FR-03) */}
      {selectedFood && (
        <div className="bg-emerald-50 border-2 border-emerald-500 rounded-xl p-4 space-y-3">
          <div className="flex justify-between items-start">
            <div>
              <h4 className="font-bold text-sm text-emerald-900">{selectedFood.name}</h4>
              <p className="text-xs text-emerald-700">Estimasi: {selectedFood.sugarPerServing}g gula per {selectedFood.servingUnit}</p>
            </div>
            <button 
              onClick={() => setSelectedFood(null)}
              className="text-xs text-slate-500 underline"
            >
              Ganti
            </button>
          </div>

          {/* Selector Porsi Rumah Tangga */}
          <div className="space-y-1">
            <label className="text-xs font-bold text-slate-700 block">Jumlah Porsi ({selectedFood.servingUnit}):</label>
            <div className="flex items-center space-x-3">
              <button 
                onClick={() => setPortionCount(Math.max(0.5, portionCount - 0.5))}
                className="bg-white border border-slate-300 font-bold px-3 py-1 rounded-lg text-sm shadow-sm"
              >
                -
              </button>
              <span className="font-extrabold text-base text-slate-800">{portionCount} {selectedFood.servingUnit}</span>
              <button 
                onClick={() => setPortionCount(portionCount + 0.5)}
                className="bg-white border border-slate-300 font-bold px-3 py-1 rounded-lg text-sm shadow-sm"
              >
                +
              </button>
            </div>
          </div>

          <div className="pt-2 border-t border-emerald-200 flex justify-between items-center">
            <span className="text-xs font-bold text-emerald-900">Total Gula: <strong>{calculatedSugar} gram</strong></span>
            <button 
              onClick={handleSubmit}
              className="bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold py-2 px-4 rounded-xl shadow transition"
            >
              Simpan ke Harian
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

// ==========================================
// SUB-MODULE 2: BARCODE SCANNER (FR-04)
// ==========================================
function BarcodeScannerModule({ onAdd }: { onAdd: (item: any) => void }) {
  const [scannedCode, setScannedCode] = useState('');
  const [productResult, setProductResult] = useState<any>(null);
  const [isScanning, setIsScanning] = useState(false);

  const handleSimulateScan = (code: string) => {
    setIsScanning(true);
    setScannedCode(code);
    setTimeout(() => {
      setIsScanning(false);
      if ((BARCODE_PRODUCTS as any)[code]) {
        setProductResult((BARCODE_PRODUCTS as any)[code]);
      } else {
        setProductResult('NOT_FOUND');
      }
    }, 1000);
  };

  return (
    <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200 space-y-4">
      <div>
        <h3 className="font-bold text-slate-800 text-sm">Scan Barcode Kemasan (Open Food Facts)</h3>
        <p className="text-xs text-slate-500">Pindai kode batang untuk produk kemasan pabrik</p>
      </div>

      {/* Visual Camera Scanner Box Simulator */}
      <div className="bg-slate-900 rounded-2xl h-48 relative overflow-hidden flex flex-col justify-center items-center text-white border-2 border-dashed border-emerald-400">
        {isScanning ? (
          <div className="text-center space-y-2">
            <RefreshCw className="w-8 h-8 animate-spin text-emerald-400 mx-auto" />
            <p className="text-xs font-medium">Mencari data produk di Open Food Facts API...</p>
          </div>
        ) : (
          <div className="text-center space-y-2 p-4">
            <div className="w-36 h-20 border-2 border-emerald-400 rounded-lg mx-auto relative flex items-center justify-center">
              <div className="w-full h-0.5 bg-rose-500 absolute top-1/2 animate-pulse" />
              <Barcode className="w-12 h-12 text-slate-500 opacity-40" />
            </div>
            <p className="text-[11px] text-slate-300">Arahkan kamera ke barcode produk kemasan</p>
          </div>
        )}
      </div>

      {/* Tombol Uji Coba Barcode Simulator */}
      <div className="space-y-1">
        <span className="text-[11px] font-bold text-slate-500 block">Simulasi Pindai Produk:</span>
        <div className="grid grid-cols-2 gap-2">
          {Object.keys(BARCODE_PRODUCTS).map(code => (
            <button
              key={code}
              onClick={() => handleSimulateScan(code)}
              className="text-left p-2 bg-slate-50 border border-slate-200 rounded-lg text-xs hover:bg-emerald-50 transition"
            >
              <span className="font-bold block text-slate-800">{(BARCODE_PRODUCTS as any)[code].name}</span>
              <span className="text-[10px] text-slate-400">{code}</span>
            </button>
          ))}
        </div>
      </div>

      {/* Hasil Pembacaan Barcode */}
      {productResult && productResult !== 'NOT_FOUND' && (
        <div className="bg-blue-50 border border-blue-200 rounded-xl p-3 space-y-2">
          <div className="flex justify-between items-start">
            <div>
              <span className="text-[10px] bg-blue-200 text-blue-800 font-bold px-1.5 py-0.5 rounded">Produk Ditemukan</span>
              <h4 className="font-bold text-xs text-slate-800 mt-1">{productResult.name}</h4>
              <p className="text-[11px] text-slate-500">{productResult.brand}</p>
            </div>
            <span className="font-extrabold text-blue-700 text-sm">{productResult.sugar}g Gula</span>
          </div>
          <button 
            onClick={() => onAdd({ name: productResult.name, sugar: productResult.sugar, portion: '1 Kemasan', source: 'BARCODE' })}
            className="w-full bg-blue-600 hover:bg-blue-700 text-white text-xs font-bold py-2 rounded-lg transition"
          >
            Simpan Asupan Ini
          </button>
        </div>
      )}

      {productResult === 'NOT_FOUND' && (
        <div className="bg-amber-50 border border-amber-200 rounded-xl p-3 text-xs text-amber-900 space-y-2">
          <p className="font-medium">Barcode tidak ditemukan di Open Food Facts API.</p>
          <p className="text-[11px] text-amber-700">Silakan gunakan fitur <strong>Scan Label Gizi (OCR)</strong> sebagai alternatif.</p>
        </div>
      )}
    </div>
  );
}

// ==========================================
// SUB-MODULE 3: OCR LABEL SCANNER (FR-05, FR-06)
// ==========================================
function OCRScannerModule({ onAdd }: { onAdd: (item: any) => void }) {
  const [isProcessing, setIsProcessing] = useState(false);
  const [ocrResult, setOcrResult] = useState<any>(null);
  const [editableSugar, setEditableSugar] = useState(0);

  const handleSimulateOCR = () => {
    setIsProcessing(true);
    setTimeout(() => {
      setIsProcessing(false);
      const mockExtractedSugar = 16;
      setOcrResult({
        detectedText: 'Informasi Nilai Gizi / Nutrition Facts\nGula Total / Total Sugars: 16g',
        sugar: mockExtractedSugar
      });
      setEditableSugar(mockExtractedSugar);
    }, 1500);
  };

  return (
    <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200 space-y-4">
      <div>
        <h3 className="font-bold text-slate-800 text-sm">Scan Label Gizi (OCR Photo)</h3>
        <p className="text-xs text-slate-500">Ambil foto tabel nilai gizi pada kemasan produk</p>
      </div>

      {/* Frame Foto OCR */}
      <div className="bg-slate-800 rounded-2xl h-44 border-2 border-dashed border-purple-400 flex flex-col items-center justify-center text-white relative overflow-hidden">
        {isProcessing ? (
          <div className="text-center space-y-2">
            <Sparkles className="w-8 h-8 text-purple-400 animate-spin mx-auto" />
            <p className="text-xs">Mengekstrak teks angka gula dari gambar (OCR)...</p>
          </div>
        ) : (
          <div className="text-center space-y-2 p-4">
            <Camera className="w-10 h-10 text-purple-300 mx-auto" />
            <button 
              onClick={handleSimulateOCR}
              className="bg-purple-600 hover:bg-purple-700 text-white text-xs font-bold px-4 py-2 rounded-xl shadow transition"
            >
              Simulasi Ambil Foto Label
            </button>
          </div>
        )}
      </div>

      {/* Konfirmasi & Koreksi Hasil OCR (FR-06) */}
      {ocrResult && (
        <div className="bg-purple-50 border border-purple-200 rounded-xl p-4 space-y-3">
          <div className="flex items-center space-x-2 text-purple-900 font-bold text-xs border-b border-purple-200 pb-2">
            <CheckCircle2 className="w-4 h-4 text-purple-600" />
            <span>Konfirmasi & Koreksi Hasil OCR (FR-06)</span>
          </div>

          <p className="text-[11px] text-slate-600 italic bg-white p-2 rounded border border-purple-100">
            "{ocrResult.detectedText}"
          </p>

          <div className="space-y-1">
            <label className="text-xs font-bold text-slate-700 block">Kandungan Gula Terdeteksi (Gram):</label>
            <input 
              type="number"
              value={editableSugar}
              onChange={(e) => setEditableSugar(Number(e.target.value))}
              className="w-full bg-white border border-purple-300 rounded-xl p-2 text-sm font-extrabold text-purple-900 focus:ring-2 focus:ring-purple-500 outline-none"
            />
            <span className="text-[10px] text-slate-500 block">*Pengguna dapat mengedit angka jika hasil OCR keliru.</span>
          </div>

          <button 
            onClick={() => onAdd({ name: 'Produk Hasil OCR Label', sugar: editableSugar, portion: '1 Kemasan', source: 'OCR' })}
            className="w-full bg-purple-600 hover:bg-purple-700 text-white text-xs font-bold py-2.5 rounded-xl shadow transition"
          >
            Konfirmasi & Simpan
          </button>
        </div>
      )}
    </div>
  );
}