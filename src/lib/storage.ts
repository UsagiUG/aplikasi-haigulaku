import { Account } from '../types';
const KEY = 'haigulaku_accounts_v3';
export const loadAccounts = (): Account[] => { try { return JSON.parse(localStorage.getItem(KEY) || '[]'); } catch { return []; } };
export const saveAccounts = (a: Account[]) => localStorage.setItem(KEY, JSON.stringify(a));
export const todayStr = () => new Date().toLocaleDateString('sv-SE'); // YYYY-MM-DD (waktu lokal)
export const nowTime = () => new Date().toLocaleTimeString('id-ID', { hour: '2-digit', minute: '2-digit' });
