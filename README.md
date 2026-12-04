# Yuki & Jarvis Ai (Fabric, Minecraft 1.21.11)

> Status: berhasil di-compile lewat GitHub Actions, belum dites di dalam game.

## Build jadi .jar
Cara A (komputer): pasang JDK 25 dan Gradle 9.8.2, lalu di folder ini jalankan `gradle build`.
Hasil: `build/libs/jarvis-3.3.0.jar` (jangan pakai yang berakhiran -sources).

Cara B (tanpa pasang apa-apa): buat repository GitHub, upload SEMUA isi folder ini termasuk
folder `.github`, buka tab Actions, tunggu selesai, unduh artifact `jarvis-mod`.

Kalau build gagal, kirim pesan error lengkapnya.

## Pasang
Folder `mods`: jarvis-3.3.0.jar, Fabric API untuk 1.21.11, dan (untuk voice) Simple Voice Chat
untuk Fabric 1.21.11. Perlu Fabric Loader. Di server, Jarvis dipasang di server;
Simple Voice Chat di server dan di setiap pemain.

## API key
Jalankan game sekali, buka `config/jarvis.json`, isi `apiKey` (buat di https://console.groq.com),
lalu restart. Jangan bagikan file itu.

## Pakai (lewat chat)
- yuki cari biome hutan sakura
- yuki cari structure desa
- yuki minta 5 diamond   (atau: jarvis berikan aku diamond 64x)
- terima kasih jarvis
- yuki stop   (matikan penunjuk jalan)
- yuki ya   (menerima saran nama kalau salah ketik)
- yuki setuju / jarvis selesai / jarvis batal
- yuki apa bahan untuk membuat beacon?   (butuh apiKey)

Voice: ketik `yuki voice on`, lalu bicara: "Yuki, carikan desa terdekat".
Matikan dengan `yuki voice off`. Pilihan voice on tersimpan. Kalau tidak dijawab, ketik `yuki status`.

## Suara dan dynamic island
Mod harus terpasang di game pemain (bukan hanya di server). Jawaban dibacakan oleh text-to-speech
sistem operasi (matikan dengan "balasSuara": false). Logatnya tergantung suara yang terpasang.

## Penunjuk jalan
Setelah biome/structure ketemu, muncul jejak partikel di depanmu panah dan jarak di atas hotbar, dan arahan di chat
(maju, belok kanan/kiri, putar balik) sesuai arahmu menghadap.
Koordinat structure menunjuk pusat bangunannya, termasuk Y.
Arahnya garis lurus (tidak menghindari gunung, air, atau lava).

## Di server
Harus server Fabric 1.21.11 dengan mod ini terpasang (tidak jalan di Paper/Spigot). apiKey diisi di
config server. Pemain yang ingin suara balasan dan dynamic island juga memasang mod ini.
Pemberian item mati di server; ubah "itemDiServer": true untuk menyalakan.

## Rumah dan resep
- yuki buatkan rumah sakura besar   (gaya: kayu, batu, modern, sakura, gurun; kecil/sedang/besar)
- yuki resep piston
- yuki buatkan farm tebu   (gandum, wortel, kentang, bit, semangka, labu, tebu, kaktus, netherwart,
  sapi, domba, babi, ayam, daging; dipanen manual)
Rumah dibangun di depanmu saat bilang selesai. Syarat bunuh: monster dimunculkan bergelombang (maks 5).

## Suara
`yuki suara off` / `yuki suara on`. Volume: "volumeSuara" (0.0 - 1.0). Dengan Mod Menu: Mods > Jarvis Ai > tombol pengaturan.
Menu Karakter AI & Suara: pilih Yuki atau Jarvis, suara, arahan jalan, volume. Menu HUD: koordinat, nama biome, dynamic island, warna kaca. Menu Particle: efek saat pukulan/tembakan kena.
Menu Cosmetic: kepala, muka, badan, tangan, kaki, sepatu, sayap, topi (Natal, rubah, axolotl), boneka bahu; warna pink/kuning/biru/putih; tombol sembunyikan tampilan armor (hanya terlihat di layarmu; tekan F5).

## Suara Yuki
Isi "geminiKey" di config/jarvis.json (di komputer pemain) dengan API key dari Google AI Studio.
Teks balasan dikirim ke Google untuk dijadikan suara. Tanpa key: suara sistem.
Ganti "suaraNama" (mis. Leda, Zephyr, Aoede) atau "gayaSuara" sesuai selera.

## Karakter
Yuki (ceria) atau Jarvis (tenang). Kata panggil mengikuti pilihan: "yuki ..." atau "jarvis ...".
Suara Jarvis: "suaraJarvis" dan "gayaJarvis". Di server, karakter ditentukan config server.

## Pengaturan
namaAi (kata panggil), maksJumlahItem, harga (nilai per item, makin tinggi makin berat syaratnya),
baseUrl + modelChat + modelSuara (layanan lain yang kompatibel OpenAI).

## Batasan
- Tawaran dan progres hilang kalau server/game ditutup.
- Siapa pun di server bisa memakai Jarvis.
- Mencari structure yang jauh bisa membuat game tersendat sebentar.
