"""Ambil angka gizi dari baris-baris teks hasil OCR label "Informasi Nilai Gizi".

Gula sengaja tidak dibaca: aplikasi hanya mencatat karbohidrat total, dan gula sudah termasuk di dalamnya.

Masukan: daftar baris {"text": str, "box": [x_kiri, y_atas, x_kanan, y_bawah]}.
OCR sering memecah tabel: label di kiri, angka di kanan jadi baris terpisah.
Jadi kalau angka tidak ada di baris yang sama, dicari baris lain yang sejajar (y mirip) di kanannya.
"""
import re

# Angka + satuan. Angka yang diikuti '%' (kolom %AKG) diabaikan.
_VAL = re.compile(r"(<\s*)?(\d+(?:[.,]\d+)?)\s*(mg|ml|gr|gram|g)\b(?!\s*%)", re.I)
_NUM = re.compile(r"(\d+(?:[.,]\d+)?)(?!\s*%)")

FIELDS = {
    # nama: (pola kata kunci, satuan yang diterima)
    "takaran_saji": (re.compile(r"takaran\s*saji|serving\s*size", re.I), ("g", "ml")),
    "karbohidrat_total": (re.compile(r"karbo\s*hidrat|carbohydrate", re.I), ("g",)),
}
_SAJIAN = re.compile(r"sajian\s*per\s*kemasan|servings?\s*per\s*(container|package)", re.I)

# Untuk label berbentuk paragraf ("..., Karbohidrat Total 15 g (5% AKG), Serat ...") yang
# terpecah di akhir baris: cari di gabungan semua baris, angka harus langsung setelah kata kunci.
_PARAGRAF = {
    "karbohidrat_total": re.compile(r"karbo\s*hidrat\s*(?:total)?\s*:?\s*(<\s*)?(\d+(?:[.,]\d+)?)\s*(?:g|gr|gram)\b(?!\s*%)", re.I),
}
# "4 Sajian per Kemasan": angka SEBELUM kata kunci. "per kemasan" boleh di baris berikut,
# bahkan diselingi teks lain yang ikut terbaca (mis. '"12g untuk 1'), asal dekat.
_SAJIAN_DEPAN = re.compile(r"(\d+(?:[.,]\d+)?)\s*sajian\b", re.I)
_PER_KEMASAN = re.compile(r"per\s*kemasan", re.I)


def _rapikan(t: str) -> str:
    # Salah baca umum: huruf O/o di tengah angka -> 0 ("1O g" -> "10 g")
    t = re.sub(r"(?<=\d)[oO](?=\s*\d|\s*g\b)", "0", t)
    return t.replace("|", " ")


def _ambil_nilai(text, satuan_ok):
    for m in _VAL.finditer(text):
        sat = m.group(3).lower()
        sat = "g" if sat in ("gr", "gram") else sat
        if sat == "mg" and "g" in satuan_ok:
            continue  # mis. "Natrium 120 mg" bukan karbohidrat
        if sat in satuan_ok:
            return {"nilai": float(m.group(2).replace(",", ".")), "satuan": sat,
                    "kurang_dari": bool(m.group(1))}
    return None


def _sejajar(base, lines):
    """Baris lain yang sejajar dengan `base` dan berada di kanannya.
    Urut dari yang paling sejajar (selisih tinggi tengah), baru dari yang terdekat ke kanan."""
    x1, y1, x2, y2 = base["box"]
    tinggi = max(y2 - y1, 1)
    tengah = (y1 + y2) / 2
    hasil = []
    for ln in lines:
        if ln is base:
            continue
        a1, b1, a2, b2 = ln["box"]
        if abs((b1 + b2) / 2 - tengah) <= 0.6 * tinggi and a1 >= x1 + 0.5 * (x2 - x1):
            hasil.append((round(abs((b1 + b2) / 2 - tengah) / tinggi, 1), a1 - x2, ln))
    return [p[2] for p in sorted(hasil, key=lambda p: (p[0], p[1]))]


def parse(lines):
    lines = [{"text": _rapikan(l["text"]), "box": l["box"]} for l in lines]
    out = {}
    for nama, (pola, satuan_ok) in FIELDS.items():
        for ln in lines:
            m = pola.search(ln["text"])
            if not m:
                continue
            # Cari angka sesudah kata kunci di baris yang sama, lalu di baris sejajar.
            v = _ambil_nilai(ln["text"][m.end():], satuan_ok)
            sumber = ln["text"]
            if v is None:
                for lain in _sejajar(ln, lines):
                    v = _ambil_nilai(lain["text"], satuan_ok)
                    if v:
                        sumber = ln["text"] + "  ->  " + lain["text"]
                        break
            if v:
                v["dari_teks"] = sumber
                out[nama] = v
                break
    gabung = " ".join(l["text"] for l in lines)
    for nama, pola in _PARAGRAF.items():
        if nama in out:
            continue
        m = pola.search(gabung)
        if m:
            out[nama] = {"nilai": float(m.group(2).replace(",", ".")), "satuan": "g",
                         "kurang_dari": bool(m.group(1)), "dari_teks": m.group(0)}
    for m in _SAJIAN_DEPAN.finditer(gabung):
        if _PER_KEMASAN.search(gabung[m.end():m.end() + 40]):
            out["sajian_per_kemasan"] = {"nilai": float(m.group(1).replace(",", ".")),
                                         "dari_teks": gabung[m.start():m.end() + 40]}
            return out
    for ln in lines:
        m = _SAJIAN.search(ln["text"])
        if m:
            teks = ln["text"][m.end():]
            cand = [teks] + [l["text"] for l in _sejajar(ln, lines)]
            for c in cand:
                n = _NUM.search(c)
                if n:
                    out["sajian_per_kemasan"] = {"nilai": float(n.group(1).replace(",", ".")),
                                                 "dari_teks": ln["text"]}
                    break
            break
    return out
