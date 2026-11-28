"""Uji parser dengan tata letak tipikal hasil OCR. Jalankan: python -m pytest -q"""
from ocr_parse import parse


def L(text, x1, y1, x2, y2):
    return {"text": text, "box": [x1, y1, x2, y2]}


def test_tabel_terpecah_kolom():
    # Label di kiri, gram di tengah, %AKG di kanan: baris OCR terpisah.
    lines = [
        L("INFORMASI NILAI GIZI", 100, 50, 600, 90),
        L("Takaran saji 30 g", 100, 100, 400, 130),
        L("Jumlah Sajian per Kemasan : 4", 100, 140, 500, 170),
        L("Lemak total", 100, 300, 300, 330), L("7 g", 420, 302, 480, 330), L("10 %", 560, 300, 620, 330),
        L("Karbohidrat total", 100, 400, 330, 430), L("2O g", 420, 401, 480, 431), L("7 %", 560, 400, 610, 430),
        L("Gula", 130, 440, 200, 470), L("1O g", 420, 441, 480, 470),
        L("Natrium", 100, 480, 230, 510), L("120 mg", 420, 480, 500, 510), L("8 %", 560, 480, 610, 510),
    ]
    g = parse(lines)
    assert g["takaran_saji"]["nilai"] == 30 and g["takaran_saji"]["satuan"] == "g"
    assert g["sajian_per_kemasan"]["nilai"] == 4
    assert g["karbohidrat_total"]["nilai"] == 20  # "2O" dibetulkan jadi 20
    assert "gula" not in g  # gula sengaja tidak dibaca


def test_satu_baris_desimal_koma_dan_kurang_dari():
    lines = [L("Takaran Saji / Serving Size 200 ml", 0, 0, 500, 30),
             L("Karbohidrat Total / Total Carbohydrate 12,5 g 4%", 0, 40, 600, 70),
             L("Gula / Sugars 3 g", 0, 80, 400, 110)]
    g = parse(lines)
    assert g["takaran_saji"] == {"nilai": 200.0, "satuan": "ml", "kurang_dari": False,
                                 "dari_teks": "Takaran Saji / Serving Size 200 ml"}
    assert g["karbohidrat_total"]["nilai"] == 12.5
    assert "gula" not in g
    g2 = parse([L("Karbohidrat total <1 g", 0, 0, 400, 30)])
    assert g2["karbohidrat_total"]["nilai"] == 1 and g2["karbohidrat_total"]["kurang_dari"]


def test_komposisi_diabaikan_dan_persen_tidak_dipakai():
    lines = [L("Komposisi: tepung terigu, gula, minyak nabati, garam", 0, 0, 900, 30),
             L("Karbohidrat total", 0, 100, 300, 130), L("15%", 420, 100, 480, 130)]
    g = parse(lines)
    assert "gula" not in g
    assert "karbohidrat_total" not in g  # hanya ada %AKG, gram tidak terbaca -> jangan menebak


def test_label_paragraf_bango():
    # Kasus nyata dari uji Galih (kecap, label berbentuk paragraf, 2026-11-27).
    teks = [
        "Komposisi: Gula, Air, Garam Beriodium,",
        "INFORMASI NILAI GINI Takaran Saji: 20g, 4 Sajian",
        '"12g untuk 1',
        "per Kemasan JUMLAH PER SAJIAN: Energi Total",
        "60 kkal, Energi dari Lemak 0 kkal, Lemak Total 0 g",
        "(0% AKG), Lemak Jenuh 0 g (0% AKG),",
        "Protein 0 g (0% AKG), Karbohidrat Total 15 g",
        "(5% AKG), Serat Pangan 0 g (0% AKG), Gula",
        "11 g, Garam (Natrium) 380 mg (25% AKG).",
    ]
    lines = [L(t, 0, i * 40, 600, i * 40 + 30) for i, t in enumerate(teks)]
    lines[2]["box"] = [650, 80, 800, 110]  # teks dari samping kemasan
    g = parse(lines)
    assert g["takaran_saji"]["nilai"] == 20
    assert g["karbohidrat_total"]["nilai"] == 15
    assert "gula" not in g
    assert g["sajian_per_kemasan"]["nilai"] == 4


def test_kosong():
    assert parse([]) == {}


def test_label_sambal_heic_sajian_desimal():
    # Foto HEIC asli (2026-11-28): "27,5 Sajian per Kemasan" dulu terbaca 5, dan "0 g" milik
    # Protein sedikit lebih dekat secara horizontal ke "Karbohidrat total" daripada "4 g".
    lines = [
        L("INFORMASI NILAI GIZI", 223, 380, 603, 449),
        L("Takaran saji :", 175, 437, 346, 493),
        L("27,5 Sajian per Kemasan", 176, 482, 482, 546),
        L("12 g (10 ml)", 478, 455, 634, 504),
        L("JUMLAH PER SAJIAN", 176, 544, 454, 599),
        L("Energi total", 176, 587, 329, 641),
        L("20 kkal", 448, 604, 545, 643),
        L("%AKG*", 535, 663, 620, 696),
        L("Lemak total", 175, 689, 331, 735),
        L("0 g", 470, 705, 513, 744),
        L("0 %", 551, 705, 595, 738),
        L("Lemak jenuh", 176, 727, 341, 783),
        L("0 g", 465, 748, 510, 786),
        L("0 %", 545, 745, 593, 777),
        L("Protein", 179, 768, 269, 812),
        L("0 %", 543, 784, 587, 818),
        L("Karbohidrat total", 174, 805, 388, 866),
        L("0 g", 463, 789, 506, 823),
        L("4 g", 458, 830, 502, 862),
        L("1 %", 541, 824, 585, 856),
        L("Gula", 181, 849, 236, 886),
        L("3 g", 459, 868, 499, 902),
        L("Garam (natrium)", 177, 888, 380, 938),
        L("290 mg 20 %", 433, 896, 587, 937),
        L("*Persen AKG berdasarkan kebutuhan", 181, 938, 564, 985),
        L("energi 2150 kkal.", 179, 978, 366, 1024),
        L("Kebutuhan energi anda mungkin lebih", 177, 1010, 568, 1061),
        L("tinggi atau lebih rendah.", 177, 1048, 433, 1096),
    ]
    g = parse(lines)
    assert g["takaran_saji"]["nilai"] == 12 and g["takaran_saji"]["satuan"] == "g"
    assert g["karbohidrat_total"]["nilai"] == 4
    assert g["sajian_per_kemasan"]["nilai"] == 27.5
