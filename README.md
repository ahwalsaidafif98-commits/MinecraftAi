# Izumi – AI Girlfriend Assistant (Fabric, Minecraft 1.21.11)

Izumi bukan mob, tapi **asisten AI bergaya anime** yang muncul sebagai *dynamic island* di atas layar. Saat dia bicara, island melebar dan **bergelombang** mengikuti suaranya ("Unya~").

## Cara memanggil
- `/izumi <pesan>`  atau
- tulis kata **izumi** di chat, mis. `izumi cari village`.

## Yang bisa dilakukan
| Perintah (contoh) | Hasil |
|---|---|
| `izumi cari village` / `stronghold` / `mansion` / `ancient city` / `trial chambers` / `nether fortress` ... | Mencari struktur terdekat memakai mesin generator dunia (akurat seperti `/locate`), lalu **partikel putih menuntun** ke arahnya dan **suara Izumi** bilang *kanan / kiri / lurus / putar balik*. `izumi stop` untuk berhenti. |
| `izumi cari diamond di chest` | Menghitung item di semua kontainer dalam 24 blok. Izumi **menyebut jumlahnya dengan suara** ("ada dua puluh tiga buah") dan menandai chest-nya dengan partikel hijau. |
| `izumi kasih aku diamond 5` | Memberi item apa pun (kecuali item admin seperti command block). |
| `izumi cara bikin nether portal?` | Menjawab pertanyaan Minecraft dari basis pengetahuannya (`MinecraftFaq.java`). |
| `izumi kamu cantik` | Digoda → wajah di island **memerah** dan dia bereaksi ala **tsundere** ("B-bukan berarti aku suka kamu ya!"). |

**Ngambek:** kalau digoda terlalu sering, dihina, atau minta item terus-menerus, Izumi **ngambek** (wajah cemberut, island bergetar merah) dan menolak membantu. Redakan dengan `izumi maaf` setelah beberapa saat, atau beri hadiah (pegang cookie/cake/bunga lalu `izumi nih hadiah`).

## Build (jar otomatis lewat GitHub Actions)
Setiap push ke `main` dijalankan workflow **Build mod** (`.github/workflows/build.yml`). Unduh jar dari tab **Actions → run terbaru → Artifacts**, atau dari **Releases** jika kamu push tag `v*` (mis. `v1.0.0`).

Build lokal: JDK 21 + Gradle 9.2+, lalu `gradle build`; hasilnya di `build/libs/`.

Pasang di folder `mods/` bersama **Fabric Loader 0.18.1+** dan **Fabric API** untuk 1.21.11. Mod harus ada di **client dan server** (di singleplayer cukup satu instalasi).

## Tentang suara
Suara dibuat oleh synthesizer formant (`tools/izumi_voice.py`) dan ditala dari pengukuran nada suara Izumi di video referensi (median sekitar 320 Hz). Ini suara "babble" anime, **bukan suara manusia/TTS asli** dan **bukan kloning**. Izumi hanya mengucapkan frasa kunci (arah, angka, reaksi); penjelasan panjang tampil sebagai teks di island dan chat.

Untuk suara yang benar-benar mengucapkan kalimat Jepang ala anime, pakai VOICEVOX lokal:
```bash
python tools/izumi_voice.py --voicevox --speaker 8
```
(belum diuji; angka belasan mungkin kurang natural). Atau ganti file `.ogg` di `src/main/resources/assets/izumi/sounds/` dengan rekamanmu sendiri (nama file harus sama).

## Catatan
- Pemberian item tidak dibatasi per izin; di server publik sebaiknya dipakai hanya oleh admin atau dihapus dari `IzumiBrain.give`.
- Kode ditulis untuk Mojang mappings 1.21.11 dan belum pernah dijalankan di game; error kompilasi/runtime, jika ada, akan terlihat di log GitHub Actions.
