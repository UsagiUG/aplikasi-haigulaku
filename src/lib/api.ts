/* Open Food Facts API v2: https://world.openfoodfacts.org */
export interface Product { name: string; brand: string; sugar: number; basis: string; }
export async function fetchProduct(code: string): Promise<Product | null> {
  const r = await fetch(`https://world.openfoodfacts.org/api/v2/product/${code}.json?fields=product_name,product_name_id,brands,nutriments`);
  if (!r.ok) throw new Error('http');
  const d = await r.json();
  if (d.status !== 1 || !d.product) return null;
  const n = d.product.nutriments || {};
  const sugar = n.sugars_serving ?? n.sugars_100g;
  if (sugar == null) return null; // produk ada tapi tanpa data gula → arahkan ke OCR
  return {
    name: d.product.product_name_id || d.product.product_name || 'Produk kemasan',
    brand: d.product.brands || '-', sugar: Math.round(Number(sugar) * 10) / 10,
    basis: n.sugars_serving != null ? 'per sajian' : 'per 100 g/ml',
  };
}
