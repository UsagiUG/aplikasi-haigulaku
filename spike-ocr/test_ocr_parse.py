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


def test_label_mie_sedaap_huruf_k_hilang():
    # Sampel server 2026-11-29: OCR membaca "arbohidrat total 48 g" (huruf K hilang).
    lines = [
        L("Taburkan", 1289, 75, 1445, 163),
        L("Sedaap s", 1285, 135, 1431, 226),
        L("Tuangkan mi beserta kuahnya ke", 568, 138, 1022, 263),
        L("dalam mangkok yang sudah berisi", 571, 182, 1045, 310),
        L("bumbu.Aduk sampai rata.", 573, 261, 910, 359),
        L("Siapkan bumbu, minyak bumbu dan", 91, 264, 427, 382),
        L("bubuk cabe di mangkok, sambil", 85, 316, 374, 420),
        L("menunggu mi masak.", 85, 391, 280, 461),
        L("INFORMASI", 72, 900, 460, 982),
        L("JUMLAH PERSAJIAN %AKG*", 510, 887, 989, 943),
        L("MLAH PERSAJIAN %AKG", 1111, 887, 1496, 947),
        L("NILAI GIZI", 93, 983, 455, 1071),
        L("Lemak total", 516, 993, 673, 1044),
        L("12 g 19%", 786, 1000, 967, 1056),
        L("arbohidrat total 48 g 15%", 1059, 987, 1474, 1060),
        L("Kolesterol", 538, 1068, 666, 1124),
        L("0 mg 0%", 771, 1084, 967, 1138),
        L("Serat pangan", 1071, 1088, 1297, 1152),
        L("5 g 16%", 1359, 1066, 1460, 1124),
        L("Takaran saji 1 bungkus (76g)", 51, 1119, 456, 1216),
        L("Lemak jenuh", 513, 1141, 698, 1209),
        L("4,0 g 21%", 773, 1168, 965, 1223),
        L("Gula", 1046, 1174, 1135, 1224),
        L("3 g", 1351, 1155, 1387, 1199),
        L("1 Sajian per Kemasan", 62, 1181, 364, 1263),
        L("Energi total 340 kkal", 65, 1234, 354, 1323),
        L("Protein", 515, 1218, 622, 1273),
        L("9 g 15%", 799, 1248, 964, 1307),
        L("Garam (Nomium) 1060 mg 71%", 1043, 1205, 1440, 1320),
        L("Energi dari lemak 110 kkal", 67, 1290, 423, 1398),
        L("20%", 1365, 1317, 1423, 1375),
        L("femten AKG berdasarkan kebutunan energi 2150kkal. Kebutuhan energi anda munck :. /muggi atau lebin renudil", 73, 1356, 1425, 1584),
    ]
    g = parse(lines)
    assert g["karbohidrat_total"]["nilai"] == 48
    assert g["takaran_saji"]["nilai"] == 76
    assert g["sajian_per_kemasan"]["nilai"] == 1


def test_label_roma_biskuit_sajien():
    # Sampel server 2026-11-29: OCR membaca "13 Sajien per Kemasan"; dulu terbaca 23 (dari "23 g").
    lines = [
        L("INFORMASI NILAI GIZI/", 896, 20, 984, 701),
        L("JUMLAH PER SAJIANI", 924, 727, 964, 1076),
        L("%AKG'", 920, 1181, 959, 1326),
        L("JUMLAH PER SAJIAN/", 911, 1344, 958, 1682),
        L("%AKG'", 901, 1772, 942, 1896),
        L("NUTRITION FACTS", 850, 21, 921, 570),
        L("AMOUNT PER SERVING", 881, 729, 927, 1098),
        L("%DV", 882, 1209, 923, 1318),
        L("AMOUNT PER SERVING", 870, 1346, 921, 1696),
        L("%%DV\"", 866, 1800, 906, 1890),
        L("Takaran Saji/Serving Size: 23 g", 802, 18, 857, 465),
        L("Lemak Total/Total Fat", 828, 720, 872, 1006),
        L("4.5g 7%", 825, 1122, 862, 1304),
        L("Karbohidrat Total/Total Carbohydrate 16 g 6%", 803, 1337, 867, 1888),
        L("13 Sajien per Kemasan/Servings per Container", 767, 14, 824, 692),
        L("Kolesterol/Cholesterol", 789, 742, 832, 1019),
        L("0", 794, 1121, 821, 1165),
        L("mg", 789, 1166, 817, 1228),
        L("0%", 788, 1259, 820, 1307),
        L("Serat Pangan/Dietary Fiber", 778, 1372, 825, 1688),
        L("Lemak Jenuh/Saturated Fat", 751, 724, 796, 1081),
        L("1 mg 2%", 773, 1747, 815, 1896),
        L("2", 758, 1113, 785, 1164),
        L("9%", 758, 1260, 790, 1308),
        L("Energi Total/Total Energy", 725, 9, 778, 360),
        L("Gule/Sugar", 740, 1346, 789, 1515),
        L("110 kkal/kcal", 724, 495, 766, 692),
        L("Garam (Natrium)/Salt (Sodium) 80 mg 5%", 696, 1340, 753, 1906),
        L("5 g", 732, 1748, 772, 1823),
        L("Protein/Protein", 715, 726, 759, 925),
        L("2%", 717, 1256, 752, 1311),
        L("Energi dant Lemak/Energy from Fat", 689, 12, 739, 460),
        L("40 kkal/kcal", 684, 499, 728, 680),
    ]
    g = parse(lines)
    assert g["karbohidrat_total"]["nilai"] == 16
    assert g["takaran_saji"]["nilai"] == 23
    assert g["sajian_per_kemasan"]["nilai"] == 13



def test_angka_tidak_dipakai_dua_kolom():
    # "23 g" sejajar dengan "Takaran saji" dan "Karbohidrat total" (baris karbo tanpa angka sendiri).
    # Takaran mengambilnya lebih dulu; karbohidrat tidak boleh memakai angka di letak yang sama.
    lines = [L("Takaran saji", 0, 0, 200, 30), L("Karbohidrat total", 0, 4, 220, 34),
             L("23 g", 300, 2, 360, 32)]
    g = parse(lines)
    assert g["takaran_saji"]["nilai"] == 23
    assert "karbohidrat_total" not in g


def test_nilai_sama_di_letak_berbeda_boleh():
    # Nissin: takaran 18 g dan 18 sajian sah bernilai sama karena letaknya berbeda.
    lines = [L("Takaran Saji", 0, 0, 200, 30), L("18 g", 300, 0, 360, 30),
             L("Sajian per Kemasan", 0, 40, 260, 70), L("18", 300, 40, 340, 70)]
    g = parse(lines)
    assert g["takaran_saji"]["nilai"] == 18 and g["sajian_per_kemasan"]["nilai"] == 18


def test_kata_kunci_salah_baca_sampai_2_huruf():
    # Kata kunci dicocokkan dengan jarak edit, bukan harus persis.
    lines = [L("Takaran Saj/Serving Size: 19.5 g", 0, 0, 500, 30),  # "Saji" kurang i (Roma 19,5 g)
             L("Karbohldrat totaI 7 g", 0, 40, 500, 70),             # i terbaca l
             L("Sajian Per kemasn", 0, 80, 300, 110), L("9", 400, 80, 430, 110)]
    g = parse(lines)
    assert g["takaran_saji"]["nilai"] == 19.5
    assert g["karbohidrat_total"]["nilai"] == 7
    assert g["sajian_per_kemasan"]["nilai"] == 9
    assert parse([L("KARBO HIDRAT 5 g", 0, 0, 400, 30)])["karbohidrat_total"]["nilai"] == 5


def test_salah_baca_lebih_dari_2_huruf_ditolak():
    # "krbhdrt" salah 4 huruf dari "karbohidrat": jangan ditebak.
    assert "karbohidrat_total" not in parse([L("krbhdrt total 7 g", 0, 0, 400, 30)])


def test_kata_kunci_harus_utuh_kalau_ada_salah_baca():
    # "Servings pe(r Container)" hanya salah 2 dari "serving size", tetapi berhenti di tengah kata.
    # Tanpa syarat kata utuh, takaran saji ikut mengambil angka di baris sajian.
    lines = [L("Servings per Container 3 g", 0, 0, 500, 30)]
    assert "takaran_saji" not in parse(lines)


def test_label_chocolatos_rich_per_terbaca_der():
    # Sampel server 2026-11-29 (paragraf): "per" terbaca "Der"; dulu sajian tidak terbaca.
    teks = ["Pag. 1 Sajian Der kemasan JUMLAH PER SAJIAN Energi Total 80 kkal,",
            "Yrans do, Kolesterol 0mo (0% AKB), Lemak Jenuh 2g (11% AKG), Protein 1g (1% AKG), Karbene",
            "(0) Gula Sg, Garam (Natrium) 15mg (1% AKG)."]
    g = parse([L(t, 0, i * 40, 900, i * 40 + 30) for i, t in enumerate(teks)])
    assert g["sajian_per_kemasan"]["nilai"] == 1
    assert "karbohidrat_total" not in g  # "Karbene" tanpa angka: tetap tidak ditebak
