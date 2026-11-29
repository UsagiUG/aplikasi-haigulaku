"""Ambil angka gizi dari baris-baris teks hasil OCR label "Informasi Nilai Gizi".

Gula sengaja tidak dibaca: aplikasi hanya mencatat karbohidrat total, dan gula sudah termasuk di dalamnya.

Masukan: daftar baris {"text": str, "box": [x_kiri, y_atas, x_kanan, y_bawah]}.
OCR sering memecah tabel: label di kiri, angka di kanan jadi baris terpisah.
Jadi kalau angka tidak ada di baris yang sama, dicari baris lain yang sejajar (y mirip) di kanannya.
"""
import re

# Angka + satuan. Angka yang diikuti '%' (kolom %AKG) diabaikan.
_VAL = re.compile(r"(<\s*)?(\d+(?:[.,]\d+)?)\s*(mg|ml|gr|gram|g)\b(?!\s*%)", re.I)
# Jumlah sajian: angka TANPA satuan (bukan "23 g", "80 mg", atau "7 %").
_NUM = re.compile(r"(?<![\d.,])(\d+(?:[.,]\d+)?)(?![\d.,]|\s*(?:%|g\b|gr|gram|mg|ml|kkal|kcal))", re.I)

FIELDS = {
    # nama: (pola kata kunci, satuan yang diterima)
    "takaran_saji": (re.compile(r"takaran\s*saji|serving\s*size", re.I), ("g", "ml")),
    # "k?": OCR kadang menghilangkan huruf K di awal ("arbohidrat total 48 g")
    "karbohidrat_total": (re.compile(r"k?arbo\s*hidrat|carbohydrate", re.I), ("g",)),
}
# "saji[ae]n": OCR kadang membaca "Sajian" sebagai "Sajien"
_SAJIAN = re.compile(r"saji[ae]n\s*per\s*kemasan|servings?\s*per\s*(container|package)", re.I)

# Untuk label berbentuk paragraf ("..., Karbohidrat Total 15 g (5% AKG), Serat ...") yang
# terpecah di akhir baris: cari di gabungan semua baris, angka harus langsung setelah kata kunci.
_PARAGRAF = {
    "karbohidrat_total": re.compile(r"k?arbo\s*hidrat\s*(?:total)?\s*:?\s*(<\s*)?(\d+(?:[.,]\d+)?)\s*(?:g|gr|gram)\b(?!\s*%)", re.I),
}
# "4 Sajian per Kemasan": angka SEBELUM kata kunci. "per kemasan" boleh di baris berikut,
# bahkan diselingi teks lain yang ikut terbaca (mis. '"12g untuk 1'), asal dekat.
_SAJIAN_DEPAN = re.compile(r"(\d+(?:[.,]\d+)?)\s*saji[ae]n\b", re.I)
_PER_KEMASAN = re.compile(r"per\s*kemasan", re.I)


def _rapikan(t: str) -> str:
    # Salah baca umum: huruf O/o di tengah angka -> 0 ("1O g" -> "10 g")
    t = re.sub(r"(?<=\d)[oO](?=\s*\d|\s*g\b)", "0", t)
    return t.replace("|", " ")


def _ambil_nilai(text, satuan_ok, awal=0, baris=None, terpakai=()):
    """Angka pertama dengan satuan yang cocok. `posisi` = letak angka di baris (dipakai untuk
    menandai angka itu sudah diambil). `awal` = geser posisi kalau `text` potongan baris.
    Angka yang letaknya ada di `terpakai` (sudah diambil kolom lain) dilewati."""
    for m in _VAL.finditer(text):
        if (baris, awal + m.start(2)) in terpakai:
            continue
        sat = m.group(3).lower()
        sat = "g" if sat in ("gr", "gram") else sat
        if sat == "mg" and "g" in satuan_ok:
            continue  # mis. "Natrium 120 mg" bukan karbohidrat
        if sat in satuan_ok:
            return {"nilai": float(m.group(2).replace(",", ".")), "satuan": sat,
                    "kurang_dari": bool(m.group(1)), "posisi": awal + m.start(2)}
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
    # Angka yang sudah diambil kolom lain, dicatat per (nomor baris, letak di baris).
    # Dicatat per LETAK, bukan per nilai: takaran 18 g dan 18 sajian (Nissin) sah sama nilainya.
    terpakai = set()
    for nama, (pola, satuan_ok) in FIELDS.items():
        for i, ln in enumerate(lines):
            m = pola.search(ln["text"])
            if not m:
                continue
            # Cari angka sesudah kata kunci di baris yang sama, lalu di baris sejajar.
            v = _ambil_nilai(ln["text"][m.end():], satuan_ok, awal=m.end(), baris=i, terpakai=terpakai)
            sumber, asal = ln["text"], i
            if v is None:
                for lain in _sejajar(ln, lines):
                    v = _ambil_nilai(lain["text"], satuan_ok, baris=lines.index(lain), terpakai=terpakai)
                    if v:
                        sumber, asal = ln["text"] + "  ->  " + lain["text"], lines.index(lain)
                        break
            if v:
                terpakai.add((asal, v.pop("posisi")))
                v["dari_teks"] = sumber
                out[nama] = v
                break
    gabung = " ".join(l["text"] for l in lines)
    mulai, pos = [], 0  # letak awal tiap baris di dalam `gabung`
    for l in lines:
        mulai.append(pos)
        pos += len(l["text"]) + 1

    def letak(p):  # posisi di `gabung` -> (nomor baris, posisi di baris)
        i = max(k for k, a in enumerate(mulai) if a <= p)
        return i, p - mulai[i]

    for nama, pola in _PARAGRAF.items():
        if nama in out:
            continue
        m = next((m for m in pola.finditer(gabung) if letak(m.start(2)) not in terpakai), None)
        if m:
            out[nama] = {"nilai": float(m.group(2).replace(",", ".")), "satuan": "g",
                         "kurang_dari": bool(m.group(1)), "dari_teks": m.group(0)}
    for m in _SAJIAN_DEPAN.finditer(gabung):
        if _PER_KEMASAN.search(gabung[m.end():m.end() + 40]):
            out["sajian_per_kemasan"] = {"nilai": float(m.group(1).replace(",", ".")),
                                         "dari_teks": gabung[m.start():m.end() + 40]}
            return out
    for i, ln in enumerate(lines):
        m = _SAJIAN.search(ln["text"])
        if m:
            # (nomor baris, teks, geser posisi): sisa baris ini dulu, lalu baris sejajar
            cand = [(i, ln["text"][m.end():], m.end())] + [(lines.index(l), l["text"], 0) for l in _sejajar(ln, lines)]
            for j, c, awal in cand:
                n = next((n for n in _NUM.finditer(c) if (j, awal + n.start(1)) not in terpakai), None)
                if n:
                    out["sajian_per_kemasan"] = {"nilai": float(n.group(1).replace(",", ".")),
                                                 "dari_teks": ln["text"]}
                    break
            break
    return out
