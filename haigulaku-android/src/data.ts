export interface Food { id: string; name: string; unit: string; sugar: number; desc: string; }
export const FOODS: Food[] = [
  { id: 'f1', name: 'Nasi Gudeg Jogja', unit: 'piring', sugar: 18, desc: 'Manis gurih khas Yogyakarta' },
  { id: 'f2', name: 'Es Cendol / Dawet', unit: 'gelas', sugar: 25, desc: 'Santan dan gula merah' },
  { id: 'f3', name: 'Kue Apem', unit: 'potong', sugar: 12, desc: 'Kue tradisional manis' },
  { id: 'f4', name: 'Nasi Goreng Spesial', unit: 'piring', sugar: 6, desc: 'Kecap manis dan bumbu' },
  { id: 'f5', name: 'Teh Manis Hangat', unit: 'cangkir', sugar: 14, desc: 'Sekitar 1,5 sendok gula pasir' },
  { id: 'f6', name: 'Bubur Sumsum', unit: 'mangkok', sugar: 22, desc: 'Kuah kinca gula jawa' },
  { id: 'f7', name: 'Wedang Ronde', unit: 'mangkok', sugar: 20, desc: 'Kuah jahe dan gula' },
  { id: 'f8', name: 'Es Teh Manis', unit: 'gelas', sugar: 20, desc: 'Teh dingin bergula' },
];
export const SDM_GRAM = 12.5; // 50 g = 4 sendok makan (rujukan Kemenkes)
export const ANJURAN_G = 50;  // batas maksimal Kemenkes RI per hari
