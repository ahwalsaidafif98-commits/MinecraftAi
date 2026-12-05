# Perang 40 - mod Fabric untuk Minecraft Java 26.2

Versi 1.2.0. Sudah di-compile dan dites otomatis di server (map, chest, bot).
Tampilan di layar (wujud bot dan posisi senjata) belum bisa dites otomatis.

## Cara membuat file .jar

### Cara A: lewat GitHub (tidak perlu install apa-apa)
1. Buat akun di github.com, lalu buat repository baru.
2. Ekstrak zip ini. Di repository pilih "Add file" > "Upload files", seret SEMUA isi
   folder perang-mod (termasuk folder src), lalu "Commit changes".
3. Folder .github sering tersembunyi dan tidak ikut terunggah. Kalau tidak ada di repository,
   pilih "Add file" > "Create new file", beri nama  .github/workflows/build.yml
   lalu tempel isi file build.yml dari zip, dan commit.
4. Buka tab "Actions", tunggu sampai centang hijau, klik hasilnya,
   unduh "mod-perang" di bagian Artifacts. Di dalamnya ada perang-1.2.0.jar.

### Cara B: di PC sendiri
Install JDK 25 dan Gradle 9.5.1, buka terminal di folder perang-mod, jalankan:  gradle build
Hasilnya ada di build/libs/

## Cara pasang
1. Install Fabric Loader (0.19.3 atau lebih baru) untuk Minecraft 26.2.
2. Masukkan Fabric API (versi 26.2) dan perang-1.2.0.jar ke folder mods.

## Cara main
Pakai WORLD BARU khusus (mod mengubah difficulty, waktu, cuaca, world border,
gamerule spawn_mobs, dan tim scoreboard).

    /perang solo   -> kamu sendiri melawan 39 bot (bot juga saling menyerang)
    /perang tim    -> kamu + 3 bot melawan 9 tim berisi 4 bot
    /perang stop   -> berhenti dan kembali ke tempat semula

- Map dibangun otomatis di langit (x=3000, y=200, z=3000). Tunggu sekitar 5 detik.
- Ada 10 detik persiapan, lalu zona mengecil selama 5 menit.
- Klik kanan untuk menembak (arahkan ke udara atau musuh, bukan ke chest). Peluru wajib ada di inventory.
- Kalau kamu mati, pertandingan selesai (termasuk di mode tim).
- Item hasil loot tetap ada di inventory setelah pertandingan.
- Jangan keluar game di tengah pertandingan. Kalau terlanjur, ketik /perang stop,
  lalu /gamemode survival dan /tp ke tempat yang aman.
- Dibuat untuk main sendiri; di server ramai, semua orang bisa memakai perintahnya.

## Senjata
| Senjata     | Damage    | Jeda     | Jarak |
|-------------|-----------|----------|-------|
| Pistol      | 5         | 0,6 dtk  | 32    |
| Revolver    | 9         | 1 dtk    | 40    |
| SMG         | 3         | 0,2 dtk  | 28    |
| Rifle       | 6         | 0,4 dtk  | 48    |
| AK-47       | 7         | 0,4 dtk  | 44    |
| Machine Gun | 4         | 0,2 dtk  | 40    |
| Shotgun     | 2,5 x 8   | 1,2 dtk  | 16    |
| Sniper      | 18        | 2 dtk    | 96    |
| Bazooka     | 16 (area) | 3 dtk    | 64    |

Tahan klik kanan untuk menembak beruntun. Semua senjata memakai item "Peluru".
Angka senjata bisa diubah di Gun.java.

## Fitur versi 1.2.0
- Map satu kota menyatu: 12 rumah mengelilingi alun-alun, 4 menara pengintai.
- Granat (klik kanan, meledak 1,5 detik kemudian) dan Medkit (pulih 6 hati).
- Peti bantuan jatuh di alun-alun setiap 45 detik (ikuti cahaya).
- Bos JUGGERNAUT: nyawa 4x lipat, badan lebih besar, hadiah kalau kamu tumbangkan.
- Hadiah kill: 3 = granat + medkit, 6 = sniper, 10 = kecepatan dan ketahanan.
- Headshot memberi damage 1,5x.
- Suara tembakan berbeda tiap senjata (suara buatan komputer, bukan rekaman asli).
- 39 bot dengan nama dan skin sendiri-sendiri (mode tim: 10 tim berisi 4).
