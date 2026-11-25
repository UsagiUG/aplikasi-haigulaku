import React, { useState, useEffect } from 'react';
import {
  Heart,
  Plus,
  Camera,
  Search,
  Trash2,
  AlertTriangle,
  Settings,
  History,
  Home,
  CheckCircle2,
  RefreshCw,
  Barcode,
  Sparkles,
  ShieldCheck,
  Info,
  AlertCircle,
  FileText,
  Edit3,
  Lock,
  Eye,
  EyeOff,
  KeyRound,
  ShieldAlert,
  FileCheck,
  UserPlus,
  LogOut,
  Users,
  ArrowLeft,
  UserCheck,
} from 'lucide-react';

/* TIPE DATA */
interface IntakeItem {
  id: number;
  name: string;
  sugar: number;
  time: string;
  source: string;
  portion: string;
}

interface SecurityLog {
  id: number;
  event: string;
  time: string;
}

interface UserAccount {
  id: string;
  name: string;
  contact: string;
  roleLabel: string;
  pin: string;
  dailyLimit: number;
  intakeList: IntakeItem[];
  securityLogs: SecurityLog[];
  createdAt: string;
}

interface LocalFood {
  id: string;
  name: string;
  servingUnit: string;
  defaultGram: number;
  sugarPerServing: number;
  desc: string;
}

interface BarcodeProduct {
  name: string;
  sugar: number;
  brand: string;
  code: string;
}

interface OcrSample {
  id: string;
  label: string;
  detectedName: string;
  extractedSugar: number;
  rawText: string;
}

/* MODUL KEAMANAN */
const sanitizeInput = (str: string): string => {
  if (typeof str !== 'string') return '';
  return str.replace(/[<>"'`;(){}[\]\\]/g, '').trim();
};

const MULTI_USER_STORAGE_KEY = 'haigulaku_multiuser_vault_v2';
const SECRET_SALT = 'HG_UU_PDP_2022_MULTI_USER_KEY';

const encryptPayload = (dataObj: unknown): string | null => {
  try {
    const jsonStr = JSON.stringify(dataObj);
    const xored = jsonStr
      .split('')
      .map((char, idx) =>
        String.fromCharCode(
          char.charCodeAt(0) ^ SECRET_SALT.charCodeAt(idx % SECRET_SALT.length),
        ),
      )
      .join('');
    return btoa(encodeURIComponent(xored));
  } catch {
    return null;
  }
};

const decryptPayload = (cipherText: string | null): any => {
  try {
    if (!cipherText) return null;
    const xored = decodeURIComponent(atob(cipherText));
    const jsonStr = xored
      .split('')
      .map((char, idx) =>
        String.fromCharCode(
          char.charCodeAt(0) ^ SECRET_SALT.charCodeAt(idx % SECRET_SALT.length),
        ),
      )
      .join('');
    return JSON.parse(jsonStr);
  } catch {
    return null;
  }
};

/* DATASET MOCK & AKUN DEMO AWAL */
const INITIAL_USERS: UserAccount[] = [
  {
    id: 'usr_asdi',
    name: 'Pak Asdi',
    contact: '0812-3456-7890',
    roleLabel: '67 Th • Lansia (Pra-Diabetes)',
    pin: '1234',
    dailyLimit: 30,
    intakeList: [
      {
        id: 1,
        name: 'Teh Manis Hangat',
        sugar: 14,
        time: '07:30',
        source: 'MANUAL',
        portion: '1 cangkir',
      },
      {
        id: 2,
        name: 'Kue Hajatan / Apem',
        sugar: 12,
        time: '10:15',
        source: 'MANUAL',
        portion: '1 potong',
      },
    ],
    securityLogs: [
      { id: 101, event: 'Akun terdaftar & menyetujui UU PDP', time: 'Sistem' },
    ],
    createdAt: '2026-11-20',
  },
  {
    id: 'usr_rani',
    name: 'Rani Wijaya',
    contact: 'rani.wijaya@email.com',
    roleLabel: '29 Th • Pekerja Kantoran',
    pin: '2580',
    dailyLimit: 25,
    intakeList: [
      {
        id: 3,
        name: 'Ultra Milk Rasa Cokelat 250ml',
        sugar: 19,
        time: '08:45',
        source: 'BARCODE',
        portion: '1 Kemasan',
      },
    ],
    securityLogs: [
      { id: 102, event: 'Akun terdaftar & menyetujui UU PDP', time: 'Sistem' },
    ],
    createdAt: '2026-11-22',
  },
];

const LOCAL_FOODS: LocalFood[] = [
  {
    id: 'lf1',
    name: 'Nasi Gudeg Jogja',
    servingUnit: 'piring',
    defaultGram: 150,
    sugarPerServing: 18,
    desc: 'Manis gurih khas Yogyakarta',
  },
  {
    id: 'lf2',
    name: 'Es Cendol / Dawet',
    servingUnit: 'gelas',
    defaultGram: 200,
    sugarPerServing: 25,
    desc: 'Mengandung santan & gula merah',
  },
  {
    id: 'lf3',
    name: 'Kue Hajatan / Apem',
    servingUnit: 'potong',
    defaultGram: 50,
    sugarPerServing: 12,
    desc: 'Kue tradisional manis',
  },
  {
    id: 'lf4',
    name: 'Nasi Goreng Spesial',
    servingUnit: 'piring',
    defaultGram: 200,
    sugarPerServing: 6,
    desc: 'Kecap manis & bumbu',
  },
  {
    id: 'lf5',
    name: 'Teh Manis Hangat',
    servingUnit: 'cangkir',
    defaultGram: 150,
    sugarPerServing: 14,
    desc: 'Gula pasir 1.5 sendok',
  },
  {
    id: 'lf6',
    name: 'Bubur Sumsum',
    servingUnit: 'mangkok',
    defaultGram: 150,
    sugarPerServing: 22,
    desc: 'Dengan kuah kinca gula jawa',
  },
];

const BARCODE_PRODUCTS: Record<string, BarcodeProduct> = {
  '8991001100114': {
    name: 'Teh Botol Sosro 450ml',
    sugar: 29,
    brand: 'PT Sinar Sosro',
    code: '8991001100114',
  },
  '8996001600123': {
    name: 'Ultra Milk Rasa Cokelat 250ml',
    sugar: 19,
    brand: 'Ultrajaya',
    code: '8996001600123',
  },
  '8992753123456': {
    name: 'Biskuit Roma Kelapa',
    sugar: 11,
    brand: 'Mayora',
    code: '8992753123456',
  },
};

const OCR_SAMPLES: OcrSample[] = [
  {
    id: 'ocr1',
    label: 'Minuman Kemasan Kaleng',
    detectedName: 'Minuman Soda Lemon 330ml',
    extractedSugar: 35,
    rawText:
      'INFORMASI NILAI GIZI\nTakaran Saji 330ml\nKarbohidrat Total 35g\nGula 35g\nNatrium 40mg',
  },
  {
    id: 'ocr2',
    label: 'Susu Kental Manis Sachet',
    detectedName: 'Krimer Kental Manis 37g',
    extractedSugar: 19,
    rawText:
      'INFORMASI NILAI GIZI\nTakaran Saji 1 Sachet (37g)\nEnergi Total 130 kkal\nGula 19g',
  },
  {
    id: 'ocr3',
    label: 'Biskuit Cokelat Kemasan',
    detectedName: 'Wafer Cokelat 3 Keping',
    extractedSugar: 14,
    rawText: 'INFORMASI NILAI GIZI\nTakaran Saji 30g\nLemak Total 7g\nGula 14g',
  },
];

export default function App() {
  const savedUsers: UserAccount[] | null = decryptPayload(
    localStorage.getItem(MULTI_USER_STORAGE_KEY),
  );

  const [users, setUsers] = useState<UserAccount[]>(
    savedUsers && savedUsers.length > 0 ? savedUsers : INITIAL_USERS,
  );

  const [selectedUserId, setSelectedUserId] = useState<string | null>(null);
  const [isAuthenticated, setIsAuthenticated] = useState<boolean>(false);
  const [authView, setAuthView] = useState<'select' | 'pin' | 'register'>(
    'select',
  );

  const [privacyMode, setPrivacyMode] = useState<boolean>(false);
  const [activeTab, setActiveTab] = useState<
    'dashboard' | 'add' | 'history' | 'settings'
  >('dashboard');
  const [addMethod, setAddMethod] = useState<'search' | 'barcode' | 'ocr'>(
    'search',
  );
  const [toast, setToast] = useState<{
    message: string;
    type: 'success' | 'warning';
  } | null>(null);

  useEffect(() => {
    const encrypted = encryptPayload(users);
    if (encrypted) {
      localStorage.setItem(MULTI_USER_STORAGE_KEY, encrypted);
    }
  }, [users]);

  const currentUser = users.find((u) => u.id === selectedUserId) || null;

  const showToast = (
    message: string,
    type: 'success' | 'warning' = 'success',
  ) => {
    setToast({ message, type });
    setTimeout(() => setToast(null), 3000);
  };

  const updateCurrentUser = (updater: (user: UserAccount) => UserAccount) => {
    if (!selectedUserId) return;
    setUsers((prevUsers) =>
      prevUsers.map((u) => (u.id === selectedUserId ? updater(u) : u)),
    );
  };

  const appendUserSecurityLog = (userId: string, eventText: string) => {
    const timeStr = new Date().toLocaleTimeString([], {
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
    });
    setUsers((prevUsers) =>
      prevUsers.map((u) =>
        u.id === userId
          ? {
              ...u,
              securityLogs: [
                { id: Date.now(), event: eventText, time: timeStr },
                ...u.securityLogs.slice(0, 9),
              ],
            }
          : u,
      ),
    );
  };

  const handleRegisterUser = (newUserData: {
    name: string;
    contact: string;
    roleLabel: string;
    pin: string;
    dailyLimit: number;
  }) => {
    const newId = `usr_${Date.now()}`;
    const timeStr = new Date().toLocaleTimeString([], {
      hour: '2-digit',
      minute: '2-digit',
    });
    const createdUser: UserAccount = {
      id: newId,
      name: sanitizeInput(newUserData.name),
      contact: sanitizeInput(newUserData.contact),
      roleLabel: sanitizeInput(newUserData.roleLabel) || 'Pengguna Umum',
      pin: newUserData.pin,
      dailyLimit: Math.max(1, Number(newUserData.dailyLimit) || 30),
      intakeList: [],
      securityLogs: [
        {
          id: Date.now(),
          event: 'Akun dibuat & menyetujui UU PDP',
          time: timeStr,
        },
      ],
      createdAt: new Date().toISOString().split('T')[0],
    };

    setUsers((prev) => [...prev, createdUser]);
    setSelectedUserId(newId);
    setIsAuthenticated(true);
    setActiveTab('dashboard');
    showToast(
      `Selamat datang, ${createdUser.name}! Akun terenkripsi berhasil dibuat.`,
    );
  };

  const handleAddIntake = (item: {
    name: string;
    sugar: number;
    portion?: string;
    source?: string;
  }) => {
    if (!currentUser) return;
    const cleanName = sanitizeInput(item.name);
    const cleanPortion = sanitizeInput(item.portion || '1 Porsi');
    const cleanSugar = Math.max(0, Number(item.sugar) || 0);

    if (!cleanName) {
      showToast('Input tidak valid terdeteksi dan diblokir.', 'warning');
      return;
    }

    const newItem: IntakeItem = {
      id: Date.now(),
      name: cleanName,
      sugar: cleanSugar,
      time: new Date().toLocaleTimeString([], {
        hour: '2-digit',
        minute: '2-digit',
      }),
      source: item.source || 'MANUAL',
      portion: cleanPortion,
    };

    const currentTotal = currentUser.intakeList.reduce(
      (sum, i) => sum + i.sugar,
      0,
    );
    const newTotal = currentTotal + cleanSugar;

    updateCurrentUser((u) => ({
      ...u,
      intakeList: [newItem, ...u.intakeList],
      securityLogs: [
        {
          id: Date.now() + 1,
          event: `Data terenkripsi disimpan: ${cleanName}`,
          time: new Date().toLocaleTimeString([], {
            hour: '2-digit',
            minute: '2-digit',
            second: '2-digit',
          }),
        },
        ...u.securityLogs.slice(0, 9),
      ],
    }));

    setActiveTab('dashboard');
    if (newTotal > currentUser.dailyLimit) {
      showToast(
        `Peringatan! Total konsumsi (${newTotal}g) melebihi batas harian!`,
        'warning',
      );
    } else {
      showToast(`Berhasil mencatat ${cleanName} (${cleanSugar}g gula)`);
    }
  };

  const handleDeleteIntake = (id: number) => {
    if (!currentUser) return;
    const item = currentUser.intakeList.find((i) => i.id === id);
    updateCurrentUser((u) => ({
      ...u,
      intakeList: u.intakeList.filter((i) => i.id !== id),
      securityLogs: [
        {
          id: Date.now(),
          event: `Entri dihapus oleh ${u.name}`,
          time: new Date().toLocaleTimeString([], {
            hour: '2-digit',
            minute: '2-digit',
            second: '2-digit',
          }),
        },
        ...u.securityLogs.slice(0, 9),
      ],
    }));
    showToast(`Dihapus: ${item ? item.name : 'Entri'}`);
  };

  const handleLogout = () => {
    if (currentUser) {
      appendUserSecurityLog(currentUser.id, 'Sesi berakhir (Logout)');
    }
    setIsAuthenticated(false);
    setSelectedUserId(null);
    setAuthView('select');
    setPrivacyMode(false);
  };

  const handleQuickLock = () => {
    if (currentUser) {
      appendUserSecurityLog(currentUser.id, 'Aplikasi dikunci manual');
    }
    setIsAuthenticated(false);
    setAuthView('pin');
  };

  const handleDeleteCurrentAccount = () => {
    if (!currentUser) return;
    const remainingUsers = users.filter((u) => u.id !== currentUser.id);
    setUsers(remainingUsers);
    setIsAuthenticated(false);
    setSelectedUserId(null);
    setAuthView('select');
    showToast('Akun dan seluruh data pribadi telah dihapus permanen (UU PDP).');
  };

  const safeDailyLimit = currentUser
    ? Math.max(1, Number(currentUser.dailyLimit) || 30)
    : 30;
  const totalSugarToday = currentUser
    ? currentUser.intakeList.reduce((sum, item) => sum + item.sugar, 0)
    : 0;
  const remainingSugar = safeDailyLimit - totalSugarToday;
  const isExceeded = totalSugarToday > safeDailyLimit;
  const tablespoonsValue = (totalSugarToday / 15).toFixed(1);

  return (
    <div className="min-h-screen bg-slate-900 flex justify-center items-center p-0 sm:p-4 font-sans text-slate-800">
      <div className="w-full max-w-md bg-slate-50 min-h-screen sm:min-h-[844px] sm:max-h-[844px] sm:rounded-[40px] shadow-2xl flex flex-col overflow-hidden relative border-4 border-slate-700">
        <div className="bg-emerald-700 text-white px-5 pt-3 pb-2 flex justify-between items-center text-xs font-semibold select-none">
          <div className="flex items-center space-x-1.5">
            <span>09:41</span>
            <ShieldCheck className="w-3.5 h-3.5 text-emerald-200" />
          </div>
          <div className="flex items-center space-x-2">
            <span className="text-[10px] bg-emerald-800 px-1.5 py-0.5 rounded">
              TLS 1.3
            </span>
            <span className="text-[10px] bg-emerald-800 px-1.5 py-0.5 rounded">
              4G
            </span>
            <span>85%</span>
          </div>
        </div>

        {!isAuthenticated || !currentUser ? (
          authView === 'register' ? (
            <RegisterUserScreen
              onBack={() => setAuthView('select')}
              onRegister={handleRegisterUser}
            />
          ) : authView === 'pin' && currentUser ? (
            <PinLockScreen
              user={currentUser}
              onBackToAccounts={() => {
                setSelectedUserId(null);
                setAuthView('select');
              }}
              onSuccess={() => {
                setIsAuthenticated(true);
                setActiveTab('dashboard');
                appendUserSecurityLog(currentUser.id, 'Login berhasil via PIN');
              }}
              onFailedAttempt={(count) => {
                appendUserSecurityLog(
                  currentUser.id,
                  `Percobaan PIN gagal (${count}x)`,
                );
              }}
            />
          ) : (
            <AccountSelectorScreen
              users={users}
              onSelectUser={(user) => {
                setSelectedUserId(user.id);
                setAuthView('pin');
              }}
              onGoRegister={() => setAuthView('register')}
            />
          )
        ) : (
          <>
            <header className="bg-emerald-600 text-white px-4 py-3 shadow-md flex justify-between items-center">
              <div className="flex items-center space-x-2">
                <div className="bg-white p-1.5 rounded-full text-emerald-600 font-bold shadow">
                  <Heart className="w-5 h-5 fill-emerald-600" />
                </div>
                <div>
                  <h1 className="font-extrabold text-base leading-tight tracking-wide">
                    HaiGulaku
                  </h1>
                  <p className="text-[10px] text-emerald-100">
                    Vault Terisolasi • UU PDP
                  </p>
                </div>
              </div>

              <div className="flex items-center space-x-1.5">
                <button
                  onClick={() => setPrivacyMode(!privacyMode)}
                  className="p-1.5 bg-emerald-700 hover:bg-emerald-800 rounded-lg text-emerald-100 transition"
                  title={privacyMode ? 'Tampilkan Data' : 'Mode Privasi'}
                >
                  {privacyMode ? (
                    <EyeOff className="w-4 h-4 text-amber-300" />
                  ) : (
                    <Eye className="w-4 h-4" />
                  )}
                </button>

                <button
                  onClick={handleQuickLock}
                  className="p-1.5 bg-emerald-700 hover:bg-emerald-800 rounded-lg text-emerald-100 transition"
                  title="Kunci Layar"
                >
                  <Lock className="w-4 h-4" />
                </button>

                <button
                  onClick={handleLogout}
                  className="text-xs bg-emerald-700 hover:bg-emerald-800 px-2.5 py-1 rounded-full text-emerald-100 border border-emerald-500 font-medium flex items-center space-x-1 transition"
                  title="Ganti Akun / Logout"
                >
                  <span>
                    {privacyMode ? 'Akun •••' : currentUser.name.split(' ')[0]}
                  </span>
                  <LogOut className="w-3 h-3 text-emerald-200" />
                </button>
              </div>
            </header>

            {toast && (
              <div
                className={`absolute top-20 left-4 right-4 z-50 p-3 rounded-xl shadow-lg text-sm flex items-center space-x-2 transition-all duration-300 ${
                  toast.type === 'warning'
                    ? 'bg-amber-500 text-white font-bold'
                    : 'bg-slate-800 text-white'
                }`}
              >
                {toast.type === 'warning' ? (
                  <AlertTriangle className="w-5 h-5 shrink-0 text-amber-200" />
                ) : (
                  <CheckCircle2 className="w-5 h-5 text-emerald-400 shrink-0" />
                )}
                <span className="flex-1">{toast.message}</span>
              </div>
            )}

            <main className="flex-1 overflow-y-auto p-4 space-y-4 pb-24">
              {activeTab === 'dashboard' && (
                <div className="space-y-4">
                  <div className="bg-emerald-50/80 border border-emerald-200 rounded-xl px-3.5 py-2 flex justify-between items-center text-xs">
                    <div className="flex items-center space-x-2">
                      <UserCheck className="w-4 h-4 text-emerald-700" />
                      <span className="text-emerald-950 font-semibold">
                        {privacyMode ? 'Pengguna Tersamar' : currentUser.name}
                      </span>
                    </div>
                    <span className="text-[10px] text-emerald-700 font-medium">
                      {privacyMode ? '••••••••' : currentUser.roleLabel}
                    </span>
                  </div>

                  {isExceeded && !privacyMode && (
                    <div className="bg-rose-50 border-2 border-rose-500 rounded-2xl p-4 flex items-start space-x-3 text-rose-800 shadow-sm animate-pulse">
                      <AlertCircle className="w-6 h-6 text-rose-600 shrink-0 mt-0.5" />
                      <div>
                        <h3 className="font-bold text-sm text-rose-900">
                          Peringatan: Batas Terlampaui!
                        </h3>
                        <p className="text-xs mt-0.5 leading-relaxed">
                          Total konsumsi gula {currentUser.name} (
                          {totalSugarToday}g) telah melebihi batas aman harian (
                          {safeDailyLimit}g).
                        </p>
                      </div>
                    </div>
                  )}

                  <div className="bg-white rounded-2xl p-5 shadow-sm border border-slate-200 space-y-4">
                    <div className="flex justify-between items-center border-b border-slate-100 pb-3">
                      <div>
                        <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">
                          Total Konsumsi Hari Ini
                        </span>
                        <div className="flex items-baseline space-x-1 mt-0.5">
                          <span
                            className={`text-3xl font-extrabold ${
                              isExceeded && !privacyMode
                                ? 'text-rose-600'
                                : 'text-slate-800'
                            }`}
                          >
                            {privacyMode ? '••' : totalSugarToday}
                          </span>
                          <span className="text-sm font-semibold text-slate-500">
                            / {privacyMode ? '••' : safeDailyLimit} gram
                          </span>
                        </div>
                      </div>

                      <div
                        className={`px-3 py-1.5 rounded-xl text-xs font-bold flex items-center space-x-1 ${
                          privacyMode
                            ? 'bg-slate-100 text-slate-600'
                            : isExceeded
                              ? 'bg-rose-100 text-rose-700'
                              : 'bg-emerald-100 text-emerald-800'
                        }`}
                      >
                        <span>
                          {privacyMode
                            ? 'Tersamar'
                            : isExceeded
                              ? 'Bahaya'
                              : 'Aman'}
                        </span>
                      </div>
                    </div>

                    <div>
                      <div className="w-full bg-slate-100 h-3.5 rounded-full overflow-hidden p-0.5 border border-slate-200">
                        <div
                          className={`h-full rounded-full transition-all duration-500 ${
                            privacyMode
                              ? 'bg-slate-400'
                              : isExceeded
                                ? 'bg-rose-500'
                                : totalSugarToday > safeDailyLimit * 0.8
                                  ? 'bg-amber-500'
                                  : 'bg-emerald-500'
                          }`}
                          style={{
                            width: privacyMode
                              ? '50%'
                              : `${Math.min(
                                  (totalSugarToday / safeDailyLimit) * 100,
                                  100,
                                )}%`,
                          }}
                        />
                      </div>
                      <div className="flex justify-between text-[11px] text-slate-500 mt-1.5 font-medium">
                        <span>
                          Sisa Kuota:{' '}
                          <strong>
                            {privacyMode
                              ? '••g'
                              : `${remainingSugar > 0 ? remainingSugar : 0}g`}
                          </strong>
                        </span>
                        <span>
                          {privacyMode
                            ? '••%'
                            : `${Math.round(
                                (totalSugarToday / safeDailyLimit) * 100,
                              )}%`}{' '}
                          Terpakai
                        </span>
                      </div>
                    </div>

                    <div className="bg-amber-50 border border-amber-200 rounded-xl p-3 flex items-center space-x-3">
                      <div className="bg-amber-500 text-white p-2 rounded-lg font-bold text-xs shrink-0">
                        Sdm
                      </div>
                      <div>
                        <span className="text-xs text-amber-900 font-medium block">
                          Analogi Takaran Sederhana:
                        </span>
                        <p className="text-sm font-bold text-amber-950">
                          Setara ±{' '}
                          <span className="text-amber-700 text-base">
                            {privacyMode ? '•.•' : tablespoonsValue}
                          </span>{' '}
                          Sendok Makan Gula Pasir
                        </p>
                      </div>
                    </div>
                  </div>

                  <button
                    onClick={() => setActiveTab('add')}
                    className="w-full bg-emerald-600 hover:bg-emerald-700 text-white font-bold py-3.5 px-4 rounded-2xl shadow-md flex justify-center items-center space-x-2 transition text-sm active:scale-95"
                  >
                    <Plus className="w-5 h-5" />
                    <span>Tambah Asupan Gula Baru</span>
                  </button>

                  <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200">
                    <div className="flex justify-between items-center mb-3">
                      <h3 className="font-bold text-slate-800 text-sm flex items-center space-x-1.5">
                        <History className="w-4 h-4 text-emerald-600" />
                        <span>Riwayat Konsumsi Hari Ini</span>
                      </h3>
                      <span className="text-xs bg-slate-100 text-slate-600 px-2 py-0.5 rounded-full font-medium">
                        {currentUser.intakeList.length} Entri
                      </span>
                    </div>

                    {currentUser.intakeList.length === 0 ? (
                      <div className="text-center py-8 text-slate-400 space-y-2">
                        <Info className="w-8 h-8 mx-auto stroke-1" />
                        <p className="text-xs">
                          Belum ada makanan/minuman yang dicatat hari ini.
                        </p>
                      </div>
                    ) : (
                      <div className="space-y-2.5">
                        {currentUser.intakeList.map((item) => (
                          <div
                            key={item.id}
                            className="flex justify-between items-center p-3 bg-slate-50 hover:bg-slate-100/80 rounded-xl border border-slate-100 transition"
                          >
                            <div className="space-y-0.5">
                              <div className="flex items-center space-x-2">
                                <span className="font-bold text-sm text-slate-800">
                                  {privacyMode ? '••••••••••••' : item.name}
                                </span>
                                <span
                                  className={`text-[10px] px-1.5 py-0.2 rounded font-semibold ${
                                    item.source === 'BARCODE'
                                      ? 'bg-blue-100 text-blue-700'
                                      : item.source === 'OCR'
                                        ? 'bg-purple-100 text-purple-700'
                                        : 'bg-emerald-100 text-emerald-700'
                                  }`}
                                >
                                  {item.source}
                                </span>
                              </div>
                              <p className="text-xs text-slate-500">
                                Porsi: {item.portion} • {item.time} WIB
                              </p>
                            </div>
                            <div className="flex items-center space-x-3">
                              <span className="font-extrabold text-emerald-700 text-sm">
                                {privacyMode ? '+••g' : `+${item.sugar}g`}
                              </span>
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

              {activeTab === 'add' && (
                <div className="space-y-4">
                  <div className="bg-slate-200 p-1 rounded-2xl flex text-xs font-bold text-slate-700 shadow-inner">
                    <button
                      onClick={() => setAddMethod('search')}
                      className={`flex-1 py-2.5 rounded-xl transition flex justify-center items-center space-x-1 ${
                        addMethod === 'search'
                          ? 'bg-white text-emerald-700 shadow-sm'
                          : 'hover:bg-slate-300/50'
                      }`}
                    >
                      <Search className="w-4 h-4" />
                      <span>Cari Makanan</span>
                    </button>
                    <button
                      onClick={() => setAddMethod('barcode')}
                      className={`flex-1 py-2.5 rounded-xl transition flex justify-center items-center space-x-1 ${
                        addMethod === 'barcode'
                          ? 'bg-white text-emerald-700 shadow-sm'
                          : 'hover:bg-slate-300/50'
                      }`}
                    >
                      <Barcode className="w-4 h-4" />
                      <span>Scan Barcode</span>
                    </button>
                    <button
                      onClick={() => setAddMethod('ocr')}
                      className={`flex-1 py-2.5 rounded-xl transition flex justify-center items-center space-x-1 ${
                        addMethod === 'ocr'
                          ? 'bg-white text-emerald-700 shadow-sm'
                          : 'hover:bg-slate-300/50'
                      }`}
                    >
                      <Camera className="w-4 h-4" />
                      <span>OCR Label Gizi</span>
                    </button>
                  </div>

                  {addMethod === 'search' && (
                    <TextSearchModule onAdd={handleAddIntake} />
                  )}
                  {addMethod === 'barcode' && (
                    <BarcodeScannerModule onAdd={handleAddIntake} />
                  )}
                  {addMethod === 'ocr' && (
                    <OCRScannerModule onAdd={handleAddIntake} />
                  )}
                </div>
              )}

              {activeTab === 'history' && (
                <div className="space-y-4">
                  <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200">
                    <h2 className="font-bold text-slate-800 text-base mb-3 flex items-center space-x-2">
                      <History className="w-5 h-5 text-emerald-600" />
                      <span>Riwayat Konsumsi ({currentUser.name})</span>
                    </h2>
                    {currentUser.intakeList.length === 0 ? (
                      <p className="text-xs text-slate-400 text-center py-6">
                        Belum ada riwayat tercatat untuk akun ini.
                      </p>
                    ) : (
                      <div className="space-y-3">
                        {currentUser.intakeList.map((item) => (
                          <div
                            key={item.id}
                            className="p-3 bg-slate-50 rounded-xl border border-slate-200 flex justify-between items-center"
                          >
                            <div>
                              <h4 className="font-bold text-slate-800 text-sm">
                                {privacyMode ? '••••••••••••' : item.name}
                              </h4>
                              <p className="text-xs text-slate-500">
                                {item.portion} • Metode: {item.source} •{' '}
                                {item.time} WIB
                              </p>
                            </div>
                            <div className="text-right">
                              <span className="font-extrabold text-emerald-700 block text-sm">
                                {privacyMode
                                  ? '+•• gram'
                                  : `+${item.sugar} gram`}
                              </span>
                              <span className="text-[10px] text-slate-400">
                                ≈{' '}
                                {privacyMode
                                  ? '•.•'
                                  : (item.sugar / 15).toFixed(1)}{' '}
                                sdm
                              </span>
                            </div>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                </div>
              )}

              {activeTab === 'settings' && (
                <SettingsAndSecurityTab
                  user={currentUser}
                  onUpdateLimit={(val) => {
                    updateCurrentUser((u) => ({ ...u, dailyLimit: val }));
                  }}
                  onUpdatePin={(newPin) => {
                    updateCurrentUser((u) => ({
                      ...u,
                      pin: newPin,
                      securityLogs: [
                        {
                          id: Date.now(),
                          event: 'PIN keamanan akun diperbarui',
                          time: new Date().toLocaleTimeString([], {
                            hour: '2-digit',
                            minute: '2-digit',
                            second: '2-digit',
                          }),
                        },
                        ...u.securityLogs.slice(0, 9),
                      ],
                    }));
                    showToast('PIN Keamanan berhasil diperbarui!');
                  }}
                  onLogout={handleLogout}
                  onDeleteAccount={handleDeleteCurrentAccount}
                />
              )}
            </main>

            <nav className="absolute bottom-0 left-0 right-0 bg-white border-t border-slate-200 px-4 py-2 flex justify-around items-center z-40">
              <button
                onClick={() => setActiveTab('dashboard')}
                className={`flex flex-col items-center space-y-1 transition ${
                  activeTab === 'dashboard'
                    ? 'text-emerald-600 font-bold'
                    : 'text-slate-400'
                }`}
              >
                <Home className="w-5 h-5" />
                <span className="text-[10px]">Beranda</span>
              </button>

              <button
                onClick={() => setActiveTab('add')}
                className={`flex flex-col items-center space-y-1 transition ${
                  activeTab === 'add'
                    ? 'text-emerald-600 font-bold'
                    : 'text-slate-400'
                }`}
              >
                <div className="bg-emerald-600 text-white p-2 rounded-full -mt-5 shadow-lg border-2 border-white">
                  <Plus className="w-5 h-5" />
                </div>
                <span className="text-[10px]">Catat</span>
              </button>

              <button
                onClick={() => setActiveTab('history')}
                className={`flex flex-col items-center space-y-1 transition ${
                  activeTab === 'history'
                    ? 'text-emerald-600 font-bold'
                    : 'text-slate-400'
                }`}
              >
                <History className="w-5 h-5" />
                <span className="text-[10px]">Riwayat</span>
              </button>

              <button
                onClick={() => setActiveTab('settings')}
                className={`flex flex-col items-center space-y-1 transition ${
                  activeTab === 'settings'
                    ? 'text-emerald-600 font-bold'
                    : 'text-slate-400'
                }`}
              >
                <Settings className="w-5 h-5" />
                <span className="text-[10px]">Keamanan</span>
              </button>
            </nav>
          </>
        )}
      </div>
    </div>
  );
}

/* LAYAR 1: PILIH AKUN PENGGUNA */
function AccountSelectorScreen({
  users,
  onSelectUser,
  onGoRegister,
}: {
  users: UserAccount[];
  onSelectUser: (user: UserAccount) => void;
  onGoRegister: () => void;
}) {
  return (
    <div className="flex-1 flex flex-col justify-between p-6 bg-white overflow-y-auto">
      <div className="space-y-5 mt-2">
        <div className="text-center space-y-2">
          <div className="w-14 h-14 bg-emerald-600 text-white rounded-2xl flex items-center justify-center mx-auto shadow-md">
            <Heart className="w-7 h-7 fill-white" />
          </div>
          <h2 className="text-xl font-extrabold text-slate-800">
            Selamat Datang di HaiGulaku
          </h2>
          <p className="text-xs text-slate-500 leading-relaxed">
            Pilih akun Anda untuk masuk ke brankas data kesehatan pribadi
            terenkripsi.
          </p>
        </div>

        <div className="space-y-2.5">
          <div className="flex justify-between items-center">
            <span className="text-xs font-bold text-slate-600 flex items-center space-x-1.5">
              <Users className="w-4 h-4 text-emerald-600" />
              <span>Akun Terdaftar ({users.length})</span>
            </span>
            <span className="text-[10px] bg-emerald-50 text-emerald-700 px-2 py-0.5 rounded-full font-semibold border border-emerald-200">
              Data Terisolasi
            </span>
          </div>

          <div className="space-y-2.5 max-h-72 overflow-y-auto pr-0.5">
            {users.map((user) => (
              <button
                key={user.id}
                onClick={() => onSelectUser(user)}
                className="w-full p-3.5 bg-slate-50 hover:bg-emerald-50 border border-slate-200 hover:border-emerald-400 rounded-2xl flex items-center justify-between transition text-left group"
              >
                <div className="flex items-center space-x-3">
                  <div className="w-10 h-10 rounded-full bg-emerald-600 text-white font-extrabold flex items-center justify-center text-sm shrink-0">
                    {user.name.charAt(0).toUpperCase()}
                  </div>
                  <div>
                    <h3 className="font-bold text-sm text-slate-800 group-hover:text-emerald-900">
                      {user.name}
                    </h3>
                    <p className="text-[11px] text-slate-500">
                      {user.roleLabel}
                    </p>
                    <p className="text-[10px] text-slate-400 mt-0.5">
                      ID: {user.contact} • PIN Demo: <strong>{user.pin}</strong>
                    </p>
                  </div>
                </div>
                <div className="bg-white p-2 rounded-xl border border-slate-200 text-slate-400 group-hover:text-emerald-600 group-hover:border-emerald-300">
                  <Lock className="w-4 h-4" />
                </div>
              </button>
            ))}
          </div>
        </div>
      </div>

      <div className="space-y-3 pt-4 border-t border-slate-100">
        <button
          onClick={onGoRegister}
          className="w-full bg-emerald-600 hover:bg-emerald-700 text-white font-bold py-3.5 px-4 rounded-2xl shadow-md flex justify-center items-center space-x-2 transition text-sm active:scale-95"
        >
          <UserPlus className="w-5 h-5" />
          <span>Daftar Akun Pengguna Baru</span>
        </button>
        <p className="text-[10px] text-center text-slate-400 flex items-center justify-center space-x-1">
          <ShieldCheck className="w-3.5 h-3.5 text-emerald-600" />
          <span>Dilindungi Enkripsi Lokal & UU PDP No. 27 Tahun 2022</span>
        </p>
      </div>
    </div>
  );
}

/* LAYAR 2: REGISTRASI AKUN BARU */
function RegisterUserScreen({
  onBack,
  onRegister,
}: {
  onBack: () => void;
  onRegister: (data: {
    name: string;
    contact: string;
    roleLabel: string;
    pin: string;
    dailyLimit: number;
  }) => void;
}) {
  const [name, setName] = useState('');
  const [contact, setContact] = useState('');
  const [roleLabel, setRoleLabel] = useState('Pengguna Umum');
  const [dailyLimit, setDailyLimit] = useState(30);
  const [pin, setPin] = useState('');
  const [consentChecked, setConsentChecked] = useState(false);

  const isFormValid =
    sanitizeInput(name).length >= 2 &&
    sanitizeInput(contact).length >= 4 &&
    /^\d{4}$/.test(pin) &&
    consentChecked;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!isFormValid) return;
    onRegister({
      name,
      contact,
      roleLabel,
      pin,
      dailyLimit,
    });
  };

  return (
    <div className="flex-1 flex flex-col justify-between p-5 bg-white overflow-y-auto">
      <form onSubmit={handleSubmit} className="space-y-3.5">
        <div className="flex items-center space-x-2">
          <button
            type="button"
            onClick={onBack}
            className="p-2 rounded-xl bg-slate-100 hover:bg-slate-200 text-slate-700 transition"
          >
            <ArrowLeft className="w-4 h-4" />
          </button>
          <div>
            <h2 className="text-base font-extrabold text-slate-800">
              Buat Akun Baru
            </h2>
            <p className="text-[11px] text-slate-500">
              Data terpisah & terenkripsi khusus untuk Anda
            </p>
          </div>
        </div>

        <div className="space-y-2.5">
          <div>
            <label className="text-xs font-bold text-slate-700 block mb-1">
              Nama Lengkap *
            </label>
            <input
              type="text"
              placeholder="Contoh: Ibu Siti / Budi Santoso"
              value={name}
              onChange={(e) => setName(sanitizeInput(e.target.value))}
              className="w-full bg-slate-50 border border-slate-300 rounded-xl px-3 py-2 text-xs font-semibold outline-none focus:ring-2 focus:ring-emerald-500"
              required
            />
          </div>

          <div>
            <label className="text-xs font-bold text-slate-700 block mb-1">
              No. HP atau Email *
            </label>
            <input
              type="text"
              placeholder="Contoh: 0813-xxxx-xxxx atau email@domain.com"
              value={contact}
              onChange={(e) => setContact(sanitizeInput(e.target.value))}
              className="w-full bg-slate-50 border border-slate-300 rounded-xl px-3 py-2 text-xs font-semibold outline-none focus:ring-2 focus:ring-emerald-500"
              required
            />
          </div>

          <div className="grid grid-cols-2 gap-2">
            <div>
              <label className="text-xs font-bold text-slate-700 block mb-1">
                Kategori Profil
              </label>
              <select
                value={roleLabel}
                onChange={(e) => setRoleLabel(e.target.value)}
                className="w-full bg-slate-50 border border-slate-300 rounded-xl px-2.5 py-2 text-xs font-semibold outline-none focus:ring-2 focus:ring-emerald-500"
              >
                <option value="Lansia (Pra-Diabetes)">Lansia</option>
                <option value="Pekerja / Dewasa">Pekerja / Dewasa</option>
                <option value="Mahasiswa">Mahasiswa</option>
                <option value="Pemantauan Diet">Pemantauan Diet</option>
              </select>
            </div>

            <div>
              <label className="text-xs font-bold text-slate-700 block mb-1">
                Batas Gula/Hari (g)
              </label>
              <input
                type="number"
                min="5"
                max="150"
                value={dailyLimit}
                onChange={(e) =>
                  setDailyLimit(Math.max(5, Number(e.target.value)))
                }
                className="w-full bg-slate-50 border border-slate-300 rounded-xl px-3 py-2 text-xs font-bold outline-none focus:ring-2 focus:ring-emerald-500"
              />
            </div>
          </div>

          <div>
            <label className="text-xs font-bold text-slate-700 block mb-1">
              Buat PIN Keamanan (4 Angka) *
            </label>
            <input
              type="password"
              maxLength={4}
              placeholder="Masukkan 4 digit angka PIN"
              value={pin}
              onChange={(e) => setPin(e.target.value.replace(/\D/g, ''))}
              className="w-full bg-slate-50 border border-slate-300 rounded-xl px-3 py-2 text-sm font-extrabold tracking-[0.5em] outline-none focus:ring-2 focus:ring-emerald-500"
              required
            />
          </div>
        </div>

        <div className="bg-emerald-50 border border-emerald-200 rounded-xl p-3 space-y-2">
          <div className="flex items-center space-x-1.5 text-emerald-800 font-bold text-[11px]">
            <ShieldCheck className="w-4 h-4 shrink-0" />
            <span>Persetujuan Privasi (UU PDP No. 27/2022)</span>
          </div>
          <label className="flex items-start space-x-2 cursor-pointer select-none">
            <input
              type="checkbox"
              checked={consentChecked}
              onChange={(e) => setConsentChecked(e.target.checked)}
              className="mt-0.5 w-4 h-4 accent-emerald-600 rounded"
            />
            <span className="text-[11px] text-slate-700 leading-snug">
              Saya setuju data kesehatan saya disimpan secara terenkripsi &
              terisolasi khusus pada akun ini.
            </span>
          </label>
        </div>

        <button
          type="submit"
          disabled={!isFormValid}
          className={`w-full py-3 rounded-2xl font-bold text-sm transition shadow ${
            isFormValid
              ? 'bg-emerald-600 hover:bg-emerald-700 text-white active:scale-95'
              : 'bg-slate-200 text-slate-400 cursor-not-allowed'
          }`}
        >
          Simpan & Masuk ke Akun
        </button>
      </form>
    </div>
  );
}

/* LAYAR 3: VERIFIKASI PIN AKUN TERPILIH */
function PinLockScreen({
  user,
  onBackToAccounts,
  onSuccess,
  onFailedAttempt,
}: {
  user: UserAccount;
  onBackToAccounts: () => void;
  onSuccess: () => void;
  onFailedAttempt: (count: number) => void;
}) {
  const [inputPin, setInputPin] = useState('');
  const [attempts, setAttempts] = useState(0);
  const [lockoutTimer, setLockoutTimer] = useState(0);
  const [errorMsg, setErrorMsg] = useState('');

  useEffect(() => {
    if (lockoutTimer <= 0) return;
    const timer = setInterval(() => {
      setLockoutTimer((prev) => prev - 1);
    }, 1000);
    return () => clearInterval(timer);
  }, [lockoutTimer]);

  const handleDigitPress = (digit: string) => {
    if (lockoutTimer > 0 || inputPin.length >= 4) return;
    const nextPin = inputPin + digit;
    setInputPin(nextPin);
    setErrorMsg('');

    if (nextPin.length === 4) {
      if (nextPin === user.pin) {
        setTimeout(() => {
          setInputPin('');
          setAttempts(0);
          onSuccess();
        }, 150);
      } else {
        const nextAttempts = attempts + 1;
        setAttempts(nextAttempts);
        onFailedAttempt(nextAttempts);
        setInputPin('');

        if (nextAttempts >= 3) {
          setLockoutTimer(30);
          setAttempts(0);
          setErrorMsg('Terlalu banyak percobaan salah. Terkunci 30 detik.');
        } else {
          setErrorMsg(`PIN salah! Sisa percobaan: ${3 - nextAttempts}x`);
        }
      }
    }
  };

  const handleBackspace = () => {
    if (lockoutTimer > 0) return;
    setInputPin(inputPin.slice(0, -1));
  };

  return (
    <div className="flex-1 flex flex-col justify-between items-center p-6 bg-slate-900 text-white">
      <div className="w-full flex justify-start">
        <button
          onClick={onBackToAccounts}
          className="text-xs text-slate-300 hover:text-white flex items-center space-x-1 bg-slate-800 px-3 py-1.5 rounded-xl"
        >
          <ArrowLeft className="w-3.5 h-3.5" />
          <span>Ganti Akun</span>
        </button>
      </div>

      <div className="text-center space-y-2">
        <div className="w-16 h-16 bg-emerald-600/20 border border-emerald-500/40 rounded-full flex items-center justify-center mx-auto text-emerald-400 font-extrabold text-xl">
          {user.name.charAt(0).toUpperCase()}
        </div>
        <h2 className="text-lg font-extrabold tracking-wide">{user.name}</h2>
        <p className="text-xs text-slate-400">
          Masukkan 4-digit PIN pribadi untuk membuka brankas data Anda
        </p>
        <span className="inline-block text-[11px] bg-slate-800 text-emerald-400 px-3 py-1 rounded-full border border-slate-700">
          Petunjuk PIN Akun Ini: <strong>{user.pin}</strong>
        </span>
      </div>

      <div className="space-y-3 text-center">
        <div className="flex justify-center space-x-4">
          {[0, 1, 2, 3].map((idx) => (
            <div
              key={idx}
              className={`w-4 h-4 rounded-full border-2 transition-all ${
                inputPin.length > idx
                  ? 'bg-emerald-400 border-emerald-400 scale-110'
                  : 'border-slate-500 bg-transparent'
              }`}
            />
          ))}
        </div>
        {errorMsg && (
          <p className="text-xs text-rose-400 font-semibold flex items-center justify-center space-x-1">
            <ShieldAlert className="w-4 h-4" />
            <span>{errorMsg}</span>
          </p>
        )}
        {lockoutTimer > 0 && (
          <p className="text-xs text-amber-400 font-bold">
            Coba lagi dalam {lockoutTimer} detik...
          </p>
        )}
      </div>

      <div className="grid grid-cols-3 gap-3 w-full max-w-[260px] mb-4">
        {['1', '2', '3', '4', '5', '6', '7', '8', '9'].map((num) => (
          <button
            key={num}
            disabled={lockoutTimer > 0}
            onClick={() => handleDigitPress(num)}
            className="h-14 rounded-2xl bg-slate-800 hover:bg-slate-700 active:bg-emerald-600 font-bold text-lg transition disabled:opacity-40"
          >
            {num}
          </button>
        ))}
        <div />
        <button
          disabled={lockoutTimer > 0}
          onClick={() => handleDigitPress('0')}
          className="h-14 rounded-2xl bg-slate-800 hover:bg-slate-700 active:bg-emerald-600 font-bold text-lg transition disabled:opacity-40"
        >
          0
        </button>
        <button
          disabled={lockoutTimer > 0}
          onClick={handleBackspace}
          className="h-14 rounded-2xl bg-slate-800/60 hover:bg-slate-700 text-xs font-bold text-slate-300 transition disabled:opacity-40"
        >
          Hapus
        </button>
      </div>
    </div>
  );
}

/* TAB PENGATURAN & SECURITY CENTER */
function SettingsAndSecurityTab({
  user,
  onUpdateLimit,
  onUpdatePin,
  onLogout,
  onDeleteAccount,
}: {
  user: UserAccount;
  onUpdateLimit: (val: number) => void;
  onUpdatePin: (newPin: string) => void;
  onLogout: () => void;
  onDeleteAccount: () => void;
}) {
  const [newPinInput, setNewPinInput] = useState('');
  const [confirmDelete, setConfirmDelete] = useState(false);

  const handleUpdatePinSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (/^\d{4}$/.test(newPinInput)) {
      onUpdatePin(newPinInput);
      setNewPinInput('');
    }
  };

  return (
    <div className="space-y-4">
      <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200 space-y-4">
        <div className="flex justify-between items-center border-b pb-3">
          <div className="flex items-center space-x-3">
            <div className="w-10 h-10 rounded-full bg-emerald-600 text-white font-extrabold flex items-center justify-center">
              {user.name.charAt(0).toUpperCase()}
            </div>
            <div>
              <h2 className="font-bold text-slate-800 text-sm">{user.name}</h2>
              <p className="text-[11px] text-slate-500">
                {user.contact} • {user.roleLabel}
              </p>
            </div>
          </div>
          <button
            onClick={onLogout}
            className="bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-bold px-3 py-1.5 rounded-xl flex items-center space-x-1 transition"
          >
            <LogOut className="w-3.5 h-3.5" />
            <span>Keluar</span>
          </button>
        </div>

        <div className="space-y-2">
          <label className="text-xs font-bold text-slate-700 block">
            Batas Asupan Gula Harian ({user.name})
          </label>
          <div className="flex items-center space-x-2">
            <input
              type="number"
              min="1"
              max="200"
              value={user.dailyLimit}
              onChange={(e) =>
                onUpdateLimit(Math.max(1, Number(e.target.value)))
              }
              className="w-full bg-slate-50 border border-slate-300 rounded-xl p-2.5 text-sm font-bold text-slate-800 focus:ring-2 focus:ring-emerald-500 outline-none"
            />
            <span className="text-xs font-semibold text-slate-500">
              Gram/Hari
            </span>
          </div>
          <p className="text-[11px] text-slate-500">
            *Perubahan batas ini hanya berlaku untuk akun{' '}
            <strong>{user.name}</strong>.
          </p>
        </div>
      </div>

      <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200 space-y-4">
        <div className="flex items-center space-x-2 border-b pb-2">
          <ShieldCheck className="w-5 h-5 text-emerald-600" />
          <h3 className="font-bold text-slate-800 text-sm">
            Keamanan Akun & Enkripsi (UU PDP)
          </h3>
        </div>

        <form onSubmit={handleUpdatePinSubmit} className="space-y-2">
          <label className="text-xs font-bold text-slate-700 block">
            Ubah PIN Pribadi (Saat ini: {user.pin})
          </label>
          <div className="flex space-x-2">
            <input
              type="password"
              maxLength={4}
              placeholder="PIN baru 4 angka"
              value={newPinInput}
              onChange={(e) =>
                setNewPinInput(e.target.value.replace(/\D/g, ''))
              }
              className="flex-1 bg-slate-50 border border-slate-300 rounded-xl px-3 py-2 text-xs font-bold tracking-widest outline-none focus:ring-2 focus:ring-emerald-500"
            />
            <button
              type="submit"
              disabled={newPinInput.length !== 4}
              className="bg-emerald-600 disabled:bg-slate-300 text-white text-xs font-bold px-4 py-2 rounded-xl transition"
            >
              Simpan PIN
            </button>
          </div>
        </form>

        <div className="space-y-1.5 pt-2 border-t">
          <span className="text-xs font-bold text-slate-700 flex items-center space-x-1">
            <FileCheck className="w-3.5 h-3.5 text-emerald-600" />
            <span>Audit Trail Khusus Akun {user.name}</span>
          </span>
          <div className="bg-slate-900 text-emerald-300 rounded-xl p-2.5 font-mono text-[10px] space-y-1 max-h-28 overflow-y-auto">
            {user.securityLogs.map((log) => (
              <div key={log.id} className="flex justify-between">
                <span>• {log.event}</span>
                <span className="text-slate-400 ml-2 shrink-0">{log.time}</span>
              </div>
            ))}
          </div>
        </div>

        <div className="pt-2 border-t">
          {!confirmDelete ? (
            <button
              onClick={() => setConfirmDelete(true)}
              className="w-full bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 text-xs font-bold py-2.5 rounded-xl transition flex justify-center items-center space-x-1.5"
            >
              <Trash2 className="w-4 h-4" />
              <span>Hapus Akun & Data {user.name} (UU PDP)</span>
            </button>
          ) : (
            <div className="bg-rose-50 border border-rose-300 rounded-xl p-3 space-y-2 text-xs">
              <p className="font-bold text-rose-900">
                Yakin hapus permanen akun {user.name} beserta seluruh
                riwayatnya?
              </p>
              <div className="flex space-x-2">
                <button
                  onClick={onDeleteAccount}
                  className="flex-1 bg-rose-600 text-white font-bold py-1.5 rounded-lg"
                >
                  Ya, Hapus Akun
                </button>
                <button
                  onClick={() => setConfirmDelete(false)}
                  className="flex-1 bg-white border border-slate-300 text-slate-700 font-bold py-1.5 rounded-lg"
                >
                  Batal
                </button>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

/* SUB-MODULE 1: SEARCH NUSANTARA */
function TextSearchModule({
  onAdd,
}: {
  onAdd: (item: {
    name: string;
    sugar: number;
    portion: string;
    source: string;
  }) => void;
}) {
  const [searchTerm, setSearchTerm] = useState('');
  const [selectedFood, setSelectedFood] = useState<LocalFood | null>(null);
  const [portionCount, setPortionCount] = useState(1);

  const cleanSearch = sanitizeInput(searchTerm);
  const filteredFoods = LOCAL_FOODS.filter((food) =>
    food.name.toLowerCase().includes(cleanSearch.toLowerCase()),
  );

  const calculatedSugar = selectedFood
    ? selectedFood.sugarPerServing * portionCount
    : 0;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedFood) return;
    onAdd({
      name: selectedFood.name,
      sugar: calculatedSugar,
      portion: `${portionCount} ${selectedFood.servingUnit}`,
      source: 'LOKAL',
    });
  };

  return (
    <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200 space-y-4">
      <div>
        <h3 className="font-bold text-slate-800 text-sm">
          Pencarian Makanan Nusantara
        </h3>
        <p className="text-xs text-slate-500">
          Ketik nama makanan tradisional/lokal (Input tersanitasi)
        </p>
      </div>

      <div className="relative">
        <Search className="w-4 h-4 text-slate-400 absolute left-3 top-3.5" />
        <input
          type="text"
          placeholder="Cari contoh: Gudeg, Es Cendol, Nasi Goreng..."
          value={searchTerm}
          onChange={(e) => setSearchTerm(sanitizeInput(e.target.value))}
          className="w-full bg-slate-50 border border-slate-200 rounded-xl pl-9 pr-3 py-2.5 text-xs text-slate-800 font-medium focus:ring-2 focus:ring-emerald-500 outline-none"
        />
      </div>

      {!selectedFood && (
        <div className="space-y-2 max-h-56 overflow-y-auto">
          {filteredFoods.map((food) => (
            <div
              key={food.id}
              onClick={() => setSelectedFood(food)}
              className="p-3 bg-slate-50 hover:bg-emerald-50 hover:border-emerald-300 border border-slate-200 rounded-xl cursor-pointer transition flex justify-between items-center"
            >
              <div>
                <h4 className="font-bold text-xs text-slate-800">
                  {food.name}
                </h4>
                <p className="text-[11px] text-slate-500">{food.desc}</p>
              </div>
              <div className="text-right">
                <span className="text-xs font-bold text-emerald-700">
                  ~{food.sugarPerServing}g gula
                </span>
                <span className="text-[10px] text-slate-400 block">
                  per {food.servingUnit}
                </span>
              </div>
            </div>
          ))}
        </div>
      )}

      {selectedFood && (
        <div className="bg-emerald-50 border-2 border-emerald-500 rounded-xl p-4 space-y-3">
          <div className="flex justify-between items-start">
            <div>
              <h4 className="font-bold text-sm text-emerald-900">
                {selectedFood.name}
              </h4>
              <p className="text-xs text-emerald-700">
                Estimasi: {selectedFood.sugarPerServing}g gula per{' '}
                {selectedFood.servingUnit}
              </p>
            </div>
            <button
              onClick={() => setSelectedFood(null)}
              className="text-xs text-slate-500 underline"
            >
              Ganti
            </button>
          </div>

          <div className="space-y-1">
            <label className="text-xs font-bold text-slate-700 block">
              Jumlah Porsi ({selectedFood.servingUnit}):
            </label>
            <div className="flex items-center space-x-3">
              <button
                type="button"
                onClick={() =>
                  setPortionCount(Math.max(0.5, portionCount - 0.5))
                }
                className="bg-white border border-slate-300 font-bold px-3 py-1 rounded-lg text-sm shadow-sm"
              >
                -
              </button>
              <span className="font-extrabold text-base text-slate-800">
                {portionCount} {selectedFood.servingUnit}
              </span>
              <button
                type="button"
                onClick={() => setPortionCount(portionCount + 0.5)}
                className="bg-white border border-slate-300 font-bold px-3 py-1 rounded-lg text-sm shadow-sm"
              >
                +
              </button>
            </div>
          </div>

          <div className="pt-2 border-t border-emerald-200 flex justify-between items-center">
            <span className="text-xs font-bold text-emerald-900">
              Total Gula: <strong>{calculatedSugar} gram</strong>
            </span>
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

/* SUB-MODULE 2: BARCODE SCANNER (TERHUBUNG KE LIVE OPEN FOOD FACTS API) */

function BarcodeScannerModule({
  onAdd,
}: {
  onAdd: (item: {
    name: string;
    sugar: number;
    portion: string;
    source: string;
  }) => void;
}) {
  const [barcodeInput, setBarcodeInput] = useState('');
  const [productResult, setProductResult] = useState<
    BarcodeProduct | 'NOT_FOUND' | null
  >(null);
  const [isScanning, setIsScanning] = useState(false);
  const [apiSourceInfo, setApiSourceInfo] = useState<string>('');

  const handleFetchBarcodeAPI = async (rawCode: string) => {
    const cleanCode = rawCode.replace(/\D/g, '').trim();
    if (!cleanCode) return;

    setBarcodeInput(cleanCode);
    setIsScanning(true);
    setProductResult(null);
    setApiSourceInfo('');

    try {
      /* Tembak Live REST API Open Food Facts via HTTPS */
      const response = await fetch(
        `https://world.openfoodfacts.org/api/v2/product/${cleanCode}.json`,
      );
      const data = await response.json();

      if (data.status === 1 && data.product) {
        const rawName =
          data.product.product_name ||
          data.product.product_name_id ||
          'Produk Kemasan';
        const rawBrand = data.product.brands || 'Merek Terdaftar';
        /* Ambil kadar gula per takaran saji, atau fallback ke per 100g/ml */
        const sugarValue =
          data.product.nutriments?.sugars_serving ??
          data.product.nutriments?.sugars_100g ??
          0;

        setProductResult({
          name: sanitizeInput(rawName),
          sugar: Math.round(Number(sugarValue) * 10) / 10,
          brand: sanitizeInput(rawBrand),
          code: cleanCode,
        });
        setApiSourceInfo('Live Open Food Facts Server');
      } else if (BARCODE_PRODUCTS[cleanCode]) {
        /* Fallback ke dataset lokal jika API belum punya entri tersebut */
        setProductResult(BARCODE_PRODUCTS[cleanCode]);
        setApiSourceInfo('Database Cadangan Lokal');
      } else {
        setProductResult('NOT_FOUND');
      }
    } catch {
      /* Fallback otomatis jika koneksi internet terputus */
      if (BARCODE_PRODUCTS[cleanCode]) {
        setProductResult(BARCODE_PRODUCTS[cleanCode]);
        setApiSourceInfo('Mode Offline (Cadangan Lokal)');
      } else {
        setProductResult('NOT_FOUND');
      }
    } finally {
      setIsScanning(false);
    }
  };

  const handleManualSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    handleFetchBarcodeAPI(barcodeInput);
  };

  return (
    <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200 space-y-4">
      <div>
        <div className="flex justify-between items-center">
          <h3 className="font-bold text-slate-800 text-sm">
            Scan Barcode (Live API)
          </h3>
          <span className="text-[10px] bg-emerald-100 text-emerald-800 font-bold px-2 py-0.5 rounded-full">
            HTTPS Connected
          </span>
        </div>
        <p className="text-xs text-slate-500">
          Tarik data gula produk kemasan langsung dari server Open Food Facts
        </p>
      </div>

      {/* Viewfinder Kamera Simulator */}
      <div className="bg-slate-900 rounded-2xl h-36 relative overflow-hidden flex flex-col justify-center items-center text-white border-2 border-dashed border-emerald-400">
        {isScanning ? (
          <div className="text-center space-y-2">
            <RefreshCw className="w-8 h-8 animate-spin text-emerald-400 mx-auto" />
            <p className="text-xs font-medium text-emerald-200">
              Mengambil JSON dari Open Food Facts...
            </p>
          </div>
        ) : (
          <div className="text-center space-y-1.5 p-3">
            <div className="w-36 h-16 border-2 border-emerald-400 rounded-lg mx-auto relative flex items-center justify-center">
              <div className="w-full h-0.5 bg-rose-500 absolute top-1/2 animate-pulse" />
              <Barcode className="w-10 h-10 text-slate-500 opacity-40" />
            </div>
            <p className="text-[11px] text-slate-300">
              Ketik nomor barcode kemasan di bawah atau pilih contoh
            </p>
          </div>
        )}
      </div>

      {/* Input Nomor Barcode Sungguhan */}
      <form onSubmit={handleManualSubmit} className="flex space-x-2">
        <input
          type="text"
          inputMode="numeric"
          placeholder="Ketik kode barcode (misal: 8996001600123)"
          value={barcodeInput}
          onChange={(e) => setBarcodeInput(e.target.value.replace(/\D/g, ''))}
          className="flex-1 bg-slate-50 border border-slate-300 rounded-xl px-3 py-2 text-xs font-bold text-slate-800 focus:ring-2 focus:ring-emerald-500 outline-none"
        />
        <button
          type="submit"
          disabled={isScanning || !barcodeInput}
          className="bg-emerald-600 hover:bg-emerald-700 disabled:bg-slate-300 text-white text-xs font-bold px-4 py-2 rounded-xl transition"
        >
          Cek API
        </button>
      </form>

      {/* Tombol Uji Cepat Barcode Produk Indonesia */}
      <div className="space-y-1.5">
        <span className="text-[11px] font-bold text-slate-500 block">
          Uji Cepat Barcode Produk Nyata:
        </span>
        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={() => handleFetchBarcodeAPI('8996001600123')}
            className="text-left p-2 bg-slate-50 border border-slate-200 rounded-lg text-xs hover:bg-emerald-50 transition"
          >
            <span className="font-bold block text-slate-800">
              Ultra Milk Cokelat
            </span>
            <span className="text-[10px] text-slate-400">8996001600123</span>
          </button>
          <button
            type="button"
            onClick={() => handleFetchBarcodeAPI('8991001100114')}
            className="text-left p-2 bg-slate-50 border border-slate-200 rounded-lg text-xs hover:bg-emerald-50 transition"
          >
            <span className="font-bold block text-slate-800">
              Teh Botol Sosro
            </span>
            <span className="text-[10px] text-slate-400">8991001100114</span>
          </button>
        </div>
      </div>

      {/* Hasil Ditemukan dari Live API */}
      {productResult && productResult !== 'NOT_FOUND' && (
        <div className="bg-blue-50 border border-blue-200 rounded-xl p-3 space-y-2">
          <div className="flex justify-between items-start">
            <div>
              <span className="text-[10px] bg-blue-200 text-blue-800 font-bold px-1.5 py-0.5 rounded">
                {apiSourceInfo}
              </span>
              <h4 className="font-bold text-xs text-slate-800 mt-1">
                {productResult.name}
              </h4>
              <p className="text-[11px] text-slate-500">
                {productResult.brand} • {productResult.code}
              </p>
            </div>
            <span className="font-extrabold text-blue-700 text-sm">
              {productResult.sugar}g Gula
            </span>
          </div>
          <button
            type="button"
            onClick={() =>
              onAdd({
                name: productResult.name,
                sugar: productResult.sugar,
                portion: '1 Kemasan',
                source: 'BARCODE',
              })
            }
            className="w-full bg-blue-600 hover:bg-blue-700 text-white text-xs font-bold py-2 rounded-lg transition"
          >
            Simpan Asupan Ini
          </button>
        </div>
      )}

      {/* Hasil Tidak Ditemukan */}
      {productResult === 'NOT_FOUND' && (
        <div className="bg-amber-50 border border-amber-200 rounded-xl p-3 text-xs text-amber-900 space-y-1">
          <p className="font-bold">
            Produk belum terdaftar di Open Food Facts.
          </p>
          <p className="text-[11px]">
            Gunakan tab <strong>OCR Label Gizi</strong> untuk memindai tabel
            nutrisinya secara langsung.
          </p>
        </div>
      )}
    </div>
  );
}

/* SUB-MODULE 3: OCR LABEL SCANNER */
function OCRScannerModule({
  onAdd,
}: {
  onAdd: (item: {
    name: string;
    sugar: number;
    portion: string;
    source: string;
  }) => void;
}) {
  const [isProcessing, setIsProcessing] = useState(false);
  const [ocrResult, setOcrResult] = useState<OcrSample | null>(null);
  const [editableName, setEditableName] = useState('');
  const [editableSugar, setEditableSugar] = useState(0);
  const [portionMultiplier, setPortionMultiplier] = useState(1);

  const handleSimulateOCR = (sample: OcrSample) => {
    setIsProcessing(true);
    setOcrResult(null);
    setTimeout(() => {
      setIsProcessing(false);
      setOcrResult(sample);
      setEditableName(sample.detectedName);
      setEditableSugar(sample.extractedSugar);
      setPortionMultiplier(1);
    }, 1000);
  };

  const handleSaveOCR = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanName = sanitizeInput(editableName);
    if (!cleanName || editableSugar < 0) return;
    onAdd({
      name: cleanName,
      sugar: Math.round(Number(editableSugar) * portionMultiplier),
      portion: `${portionMultiplier} Takaran Saji`,
      source: 'OCR',
    });
  };

  return (
    <div className="bg-white rounded-2xl p-4 shadow-sm border border-slate-200 space-y-4">
      <div>
        <h3 className="font-bold text-slate-800 text-sm">
          OCR Tabel Informasi Nilai Gizi
        </h3>
        <p className="text-xs text-slate-500">
          Foto tabel gizi untuk mengekstrak kandungan gula otomatis
        </p>
      </div>

      <div className="bg-slate-900 rounded-2xl h-44 relative overflow-hidden flex flex-col justify-center items-center text-white border-2 border-dashed border-purple-400 p-4">
        {isProcessing ? (
          <div className="text-center space-y-2">
            <Sparkles className="w-8 h-8 animate-bounce text-purple-400 mx-auto" />
            <p className="text-xs font-medium text-purple-200">
              Mengekstrak teks & angka gula dari label...
            </p>
          </div>
        ) : (
          <div className="text-center space-y-2">
            <div className="w-40 h-24 border-2 border-purple-400/80 rounded-lg mx-auto flex flex-col justify-center items-center bg-purple-950/30 p-2">
              <FileText className="w-7 h-7 text-purple-300 mb-1" />
              <span className="text-[10px] font-mono text-purple-200">
                INFORMASI NILAI GIZI
              </span>
              <span className="text-[9px] font-mono text-purple-300">
                Gula: XX g
              </span>
            </div>
            <p className="text-[11px] text-slate-300">
              Posisikan kotak pada tulisan "Gula" di kemasan
            </p>
          </div>
        )}
      </div>

      <div className="space-y-1.5">
        <span className="text-[11px] font-bold text-slate-500 block">
          Simulasi Foto Label Kemasan:
        </span>
        <div className="grid grid-cols-1 gap-2">
          {OCR_SAMPLES.map((sample) => (
            <button
              key={sample.id}
              onClick={() => handleSimulateOCR(sample)}
              className="flex justify-between items-center p-2.5 bg-slate-50 hover:bg-purple-50 border border-slate-200 hover:border-purple-300 rounded-xl text-left transition"
            >
              <div className="flex items-center space-x-2">
                <Camera className="w-4 h-4 text-purple-600 shrink-0" />
                <span className="text-xs font-bold text-slate-700">
                  {sample.label}
                </span>
              </div>
              <span className="text-[11px] font-semibold text-purple-700 bg-purple-100 px-2 py-0.5 rounded-md">
                Pindai Label
              </span>
            </button>
          ))}
        </div>
      </div>

      {ocrResult && (
        <form
          onSubmit={handleSaveOCR}
          className="bg-purple-50 border-2 border-purple-400 rounded-xl p-3.5 space-y-3"
        >
          <div className="flex justify-between items-center">
            <span className="text-[10px] bg-purple-200 text-purple-900 font-bold px-2 py-0.5 rounded flex items-center space-x-1">
              <Sparkles className="w-3 h-3" />
              <span>Hasil Ekstraksi OCR</span>
            </span>
            <span className="text-[10px] text-purple-700 flex items-center space-x-1">
              <Edit3 className="w-3 h-3" />
              <span>Dapat diedit & tersanitasi</span>
            </span>
          </div>

          <div className="bg-white/80 border border-purple-200 rounded-lg p-2 font-mono text-[10px] text-slate-600 whitespace-pre-line">
            {ocrResult.rawText}
          </div>

          <div className="space-y-2">
            <div>
              <label className="text-[11px] font-bold text-slate-700 block mb-0.5">
                Nama Produk:
              </label>
              <input
                type="text"
                value={editableName}
                onChange={(e) => setEditableName(sanitizeInput(e.target.value))}
                className="w-full bg-white border border-purple-300 rounded-lg px-2.5 py-1.5 text-xs font-bold text-slate-800 focus:ring-2 focus:ring-purple-500 outline-none"
                required
              />
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[11px] font-bold text-slate-700 block mb-0.5">
                  Gula / Takaran Saji (g):
                </label>
                <input
                  type="number"
                  min="0"
                  step="0.5"
                  value={editableSugar}
                  onChange={(e) =>
                    setEditableSugar(Math.max(0, Number(e.target.value)))
                  }
                  className="w-full bg-white border border-purple-300 rounded-lg px-2.5 py-1.5 text-xs font-bold text-slate-800 focus:ring-2 focus:ring-purple-500 outline-none"
                  required
                />
              </div>
              <div>
                <label className="text-[11px] font-bold text-slate-700 block mb-0.5">
                  Jumlah Takaran Saji:
                </label>
                <input
                  type="number"
                  min="0.5"
                  step="0.5"
                  value={portionMultiplier}
                  onChange={(e) =>
                    setPortionMultiplier(Math.max(0.5, Number(e.target.value)))
                  }
                  className="w-full bg-white border border-purple-300 rounded-lg px-2.5 py-1.5 text-xs font-bold text-slate-800 focus:ring-2 focus:ring-purple-500 outline-none"
                  required
                />
              </div>
            </div>
          </div>

          <div className="pt-2 border-t border-purple-200 flex justify-between items-center">
            <span className="text-xs font-bold text-purple-950">
              Total:{' '}
              <strong>{Math.round(editableSugar * portionMultiplier)}g</strong>{' '}
              gula
            </span>
            <button
              type="submit"
              className="bg-purple-600 hover:bg-purple-700 text-white text-xs font-bold py-2 px-4 rounded-xl shadow transition"
            >
              Simpan Asupan
            </button>
          </div>
        </form>
      )}
    </div>
  );
}
