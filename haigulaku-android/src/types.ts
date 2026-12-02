export interface Intake { id: number; name: string; sugar: number; portion: string; source: 'LOKAL' | 'BARCODE' | 'OCR'; time: string; date: string; }
/* Isi vault (dienkripsi PIN sebelum dikirim ke server) */
export interface Vault { limit: number; intake: Intake[]; logs: string[]; name: string; profile: string; }
export interface NewItem { name: string; sugar: number; portion: string; source: Intake['source']; }
