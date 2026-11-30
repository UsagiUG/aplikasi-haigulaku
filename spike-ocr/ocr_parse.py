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

# Kata kunci dicocokkan dengan toleransi salah baca OCR (lihat `_cari`), bukan harus persis.
FIELDS = {
    # nama: (kata kunci, satuan yang diterima)
    "takaran_saji": (("takaran saji", "serving size"), ("g", "ml")),
    "karbohidrat_total": (("karbohidrat", "carbohydrate"), ("g",)),
}
_SAJIAN = ("sajian per kemasan", "servings per container", "servings per package")

# Untuk label berbentuk paragraf ("..., Karbohidrat Total 15 g (5% AKG), Serat ...") yang
# terpecah di akhir baris: cari di gabungan semua baris, angka harus langsung setelah kata kunci.
_PARAGRAF = {"karbohidrat_total": ("karbohidrat",)}
_ANGKA_PARAGRAF = re.compile(r"\s*(?:total)?\s*:?\s*(<\s*)?(\d+(?:[.,]\d+)?)\s*(?:g|gr|gram)\b(?!\s*%)", re.I)
# "4 Sajian per Kemasan": angka SEBELUM kata "sajian". "per kemasan" boleh di baris berikut,
# bahkan diselingi teks lain yang ikut terbaca (mis. '"12g untuk 1'), asal dekat.
_ANGKA_KATA = re.compile(r"(\d+(?:[.,]\d+)?)\s*([^\W\d_]+)")


def _toleransi(n):
    """Batas salah baca untuk kata kunci sepanjang `n` huruf (tanpa spasi). Mengikuti aturan
    "AUTO" Elasticsearch: 1-2 huruf harus persis, 3-5 huruf boleh salah 1, 6+ huruf boleh salah 2.
    Maksimal 2: kalau OCR salah lebih dari itu, angkanya pun kemungkinan ikut salah baca."""
    return 0 if n <= 2 else 1 if n <= 5 else 2


def _jarak(a, b):
    """Jarak edit (Levenshtein): jumlah huruf yang ditambah/dihapus/diganti agar a == b."""
    a, b = a.lower(), b.lower()
    prev = list(range(len(b) + 1))
    for i, ca in enumerate(a, 1):
        cur = [i]
        for j, cb in enumerate(b, 1):
            cur.append(min(prev[j - 1] + (ca != cb), prev[j] + 1, cur[j - 1] + 1))
        prev = cur
    return prev[-1]


def _cari(kunci, text):
    """Cari salah satu kata kunci di `text`, boleh salah baca sampai `_toleransi` huruf
    ("arbohidrat", "Sajien per Kemasan", "Takaran Saj"). Spasi diabaikan ("PERSAJIAN",
    "karbo hidrat"), huruf besar/kecil tidak dibedakan.
    Kalau ada salah baca, kata kunci harus utuh (tidak menempel ke huruf lain di depan/belakang):
    tanpa itu "Servings pe(r Container)" dianggap mirip "serving size".
    Hasil (awal, akhir) di `text`, atau None. Dipilih yang salahnya paling sedikit, lalu paling kiri."""
    huruf = [(i, c.lower()) for i, c in enumerate(text) if not c.isspace()]
    terbaik = None  # (jarak, akhir, awal) dalam indeks `huruf`
    for k in kunci:
        p = k.replace(" ", "").lower()
        batas = _toleransi(len(p))
        # Pencocokan sebagian (Sellers): kata kunci boleh mulai di mana saja di `text`.
        # kol[i] = (jarak, awal) untuk p[:i] yang berakhir di huruf saat ini.
        kol = [(i, 0) for i in range(len(p) + 1)]
        for j, (_, c) in enumerate(huruf, 1):
            baru = [(0, j)]
            for i in range(1, len(p) + 1):
                baru.append(min((kol[i - 1][0] + (p[i - 1] != c), kol[i - 1][1]),
                                (kol[i][0] + 1, kol[i][1]),
                                (baru[i - 1][0] + 1, baru[i - 1][1])))
            kol = baru
            d, awal = kol[-1]
            if d > batas or awal >= j or (terbaik is not None and (d, j) >= terbaik[:2]):
                continue
            a, b = huruf[awal][0], huruf[j - 1][0] + 1
            if d == 0 or not ((a > 0 and text[a - 1].isalpha()) or (b < len(text) and text[b].isalpha())):
                terbaik = (d, j, awal)
    if terbaik is None:
        return None
    _, akhir, awal = terbaik
    return huruf[awal][0], huruf[akhir - 1][0] + 1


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
    for nama, (kunci, satuan_ok) in FIELDS.items():
        for i, ln in enumerate(lines):
            m = _cari(kunci, ln["text"])
            if not m:
                continue
            # Cari angka sesudah kata kunci di baris yang sama, lalu di baris sejajar.
            v = _ambil_nilai(ln["text"][m[1]:], satuan_ok, awal=m[1], baris=i, terpakai=terpakai)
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

    for nama, kunci in _PARAGRAF.items():
        p = 0
        while nama not in out:
            k = _cari(kunci, gabung[p:])
            if not k:
                break
            a, p = p + k[0], p + k[1]
            m = _ANGKA_PARAGRAF.match(gabung, p)
            if m and letak(m.start(2)) not in terpakai:
                out[nama] = {"nilai": float(m.group(2).replace(",", ".")), "satuan": "g",
                             "kurang_dari": bool(m.group(1)), "dari_teks": gabung[a:m.end()]}
    for m in _ANGKA_KATA.finditer(gabung):
        # Kata "sajian" sendirian pendek, jadi hanya boleh salah 1 ("Sajien"). Kalau boleh 2,
        # "saji" dari "Takaran saji" ikut dianggap "sajian".
        if _jarak(m.group(2), "sajian") <= 1 and _cari(("per kemasan",), gabung[m.end():m.end() + 40]):
            out["sajian_per_kemasan"] = {"nilai": float(m.group(1).replace(",", ".")),
                                         "dari_teks": gabung[m.start():m.end() + 40]}
            return out
    for i, ln in enumerate(lines):
        m = _cari(_SAJIAN, ln["text"])
        if m:
            # (nomor baris, teks, geser posisi): sisa baris ini dulu, lalu baris sejajar
            cand = [(i, ln["text"][m[1]:], m[1])] + [(lines.index(l), l["text"], 0) for l in _sejajar(ln, lines)]
            for j, c, awal in cand:
                n = next((n for n in _NUM.finditer(c) if (j, awal + n.start(1)) not in terpakai), None)
                if n:
                    out["sajian_per_kemasan"] = {"nilai": float(n.group(1).replace(",", ".")),
                                                 "dari_teks": ln["text"]}
                    break
            break
    return out
