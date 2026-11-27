export interface Intake { id: number; name: string; sugar: number; portion: string; source: 'LOKAL' | 'BARCODE' | 'OCR'; time: string; date: string; }
export interface Vault { limit: number; intake: Intake[]; logs: string[]; }
export interface Account { id: string; name: string; contact: string; profile: string; salt: string; vault: string; createdAt: string; }
export interface NewItem { name: string; sugar: number; portion: string; source: Intake['source']; }
