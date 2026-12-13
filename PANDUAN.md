# Survival Games (versi 2.0.1) - mod Fabric untuk Minecraft Java 26.2

Senjata api dan map tembak-tembakan sudah dihapus.

## Pasang
Fabric Loader 0.19.3+, Fabric API 26.2, dan survival-games-2.0.1.jar di folder mods. Hapus jar versi lama.

## Cara main (pakai WORLD BARU)
    /practice mulai         -> mulai (inventory harus kosong)
    /practice mulai hapus   -> mulai dan HAPUS PERMANEN semua barang di inventory
    /practice lanjut        -> lompat ke fase berikutnya
    /practice stop          -> berhenti

1. Tempat dipilih di daratan Overworld, 600-1200 blok dari posisimu. Tanah radius 20 diratakan
   (bangunan di area itu akan tertimpa).
2. Masa damai 5 menit: rebut barang dari piramida 165 chest. Bot juga membuka chest dan memakai armor.
3. Masa bebas 20 menit: boleh membunuh. Beberapa bot suka menyerang duluan; yang sekarat akan kabur.
4. Perang akhir: semua yang hidup dipindah 2000-4000 blok ke tempat acak. 10 detik bersiap, zona mengecil.

Tim: klik kanan bot untuk mengajak (maksimal 5), klik kanan lagi untuk mengeluarkan.
Memukul teman = pengkhianatan, dia keluar dari tim. Menang kalau semua bot di luar timmu tumbang.
Kalau kamu mati, pertandingan selesai.
Jangan keluar game di tengah pertandingan.

Setelah masa damai, bot menyebar jauh dari piramida. Sebagian bot membentuk tim 2-3 bot (tidak saling serang), dan aliansi bubar 3 menit setelah perang akhir dimulai.

## Bedwars (versi 2.1.0)
/practice bedwars -> 4 tim x 4: kamu + 3 bot (Merah) melawan 3 tim bot. Inventory harus kosong.
Ambil besi/emas dari generator di pulaumu, diamond/emerald dari pulau tengah. Hancurkan bed lawan, jaga bedmu.
/shop = buka GUI toko (klik item untuk beli), /shop <id> = beli lewat chat, /sell = jual barang di tangan (harga jual setengah harga beli).
Bot ikut upgrade pedang dan armor seiring waktu; satu bot per tim menjaga bed, satu menyerang.

## Skywars (versi 2.2.0)
/practice skywars -> kamu + 11 bot, masing-masing di pulau langit dengan 2 chest. Inventory harus kosong.
30 detik pertama damai untuk loot, jembatan ke pulau tengah (chest terbaik) muncul di detik ke-60.
Yang terakhir hidup menang. Jatuh ke bawah = tersingkir.

## Crystal PvP (versi 2.3.0)
/practice crystal -> tim Hijau (kamu + 3 bot) lawan tim Merah (4 bot) di arena obsidian. Inventory harus kosong.
Kit: armor dan pedang netherite, 64 end crystal, golden apple, totem. Pasang crystal di lantai obsidian, lalu pukul untuk meledak.
Bot juga memakai crystal, totem, dan golden apple. Batas waktu 8 menit.

Versi 2.4.0: peta Bedwars dan Skywars dibuat ala Hypixel (pulau melayang bulat, tiang lentera, pohon, ender chest dan crafting table di tiap pulau tim).

Versi 2.5.0: Bedwars 4 orang per tim, /shop berupa GUI, bot Survival tidak macet di luar border saat perang akhir.

## FFA Mace (versi 2.6.0)
/practice ffamace -> kamu + 19-29 bot (total 20-30) semua lawan semua di arena langit dengan menara tinggi. Inventory harus kosong.
Kit: elytra, armor netherite, mace (Wind Burst III, Density V), pedang, spear, 64 firework, 64 wind charge, golden apple, potion, 10 totem (+1 di tangan kiri).
Terbang dengan elytra + firework, lalu hantam dari atas dengan mace. Zona mengecil setelah 30 detik.

## FFA Crystal (versi 2.7.0)
/practice ffacrystal -> kamu + 19-29 bot (total 20-30) semua lawan semua di arena obsidian. Inventory harus kosong.
Kit: armor dan pedang netherite, 64 end crystal, 64 obsidian, golden apple, ender pearl, potion, 10 totem (+1 di tangan kiri). Bot juga memakai crystal.

## Versi 2.8.0
- Tambah "hapus" di semua mode: /practice bedwars hapus, skywars hapus, crystal hapus, ffamace hapus, ffacrystal hapus (inventory dikosongkan otomatis, lalu game mulai).
- FFA: pedang netherite full enchant, spear dengan Lunge III, dan makanan (64 steak, 64 golden carrot).

## Versi 2.9.0
- Mod diganti nama jadi **Practice Offline**. Semua perintah /perang sekarang /practice (contoh: /practice mulai, /practice bedwars hapus, /practice stop).

## Versi 2.9.1
- Bot lebih mudah: serangan lebih lambat, kadang meleset.
- Bot yang sekarat (darah < 3 hati) lari terus sampai darahnya pulih, di masa bebas maupun perang akhir.

## Versi 2.10.0
- Skywars: ada ore di pulau. Iron ore = panah/snowball/TNT, redstone ore = makanan/golden apple/ender pearl/kayu, diamond ore (di pulau tengah) = armor atau tools diamond, emerald ore (tengah) = item random. Tambang pakai tangan atau pickaxe.
- Bedwars: TNT langsung menyala saat dipasang.

## Versi 2.10.1
- Skywars: kamu dapat pickaxe besi (Efficiency III) di awal game untuk menambang ore.

## Versi 2.11.0
- Bedwars: tiap kali gear bot naik tingkat (pedang/armor), gear kamu ikut naik otomatis: pedang + beliung + kapak (stone, iron, diamond) dan armor (chain, iron, diamond). Mengikuti bot paling maju.

## Versi 3.0.0
- Mode FFA dihapus.
- Mode baru **/practice gem** (atau /practice gem hapus): survival saling bunuh, kamu + 8 bot dekat satu sama lain. 9 gem (Api, Es, Racun, Petir, Kekuatan, Teleport, Angin, Gelap, Penyembuh), tiap peserta dapat 1 secara acak. Klik kanan gem untuk pakai (cooldown 15 detik). Bunuh orang yang sama 3x untuk ambil gemnya.
- Uang: mulai $1000. /shop (GUI banyak halaman, harga sesuai kelangkaan), /sell (jual barang di tangan, setengah harga). Membunuh = ambil setengah uang korban.
- /practice tp <nama> untuk teleport ke peserta.

## Versi 3.1.0
- Mode baru **/practice duels <nama bot>** (contoh: /practice duels bang jago; /practice duels hapus bang jago). 1 lawan 1 di arena kaca, kit diamond SMP: armor diamond Prot IV, pedang Sharp V, kapak, shield, bow, golden apple, ender pearl, makanan, totem.
- Survival Games: bot yang menyentuh batas pertempuran sekarang tertahan di tepi, tidak terpental/teleport lagi.

## Versi 3.2.0
- Chest Survival Games: tambah flint and steel, cobweb, item netherite acak, dan spear Lunge/Knockback (iron/diamond). Chest paling atas piramida = terbaik: set armor netherite, pedang Sharp V, pickaxe Eff V, kapak, 3 totem, 2 spear netherite (Lunge III dan Knockback II), flint and steel, cobweb, golden apple, daging.

## Versi 3.2.1
- Survival Games: masa damai sekarang 1 menit 30 detik (sebelumnya 5 menit).

## Versi 3.3.0
- Mode Gem dan perintah /practice tp dihapus. Icon mod diganti (pedang bersilang dan perisai).

## Versi 3.4.0
- Skywars dihapus.
- Bedwars: upgrade gear mengganti item lama (wooden sword jadi stone sword, bukan menambah).
- Survival Games: bot ngobrol di chat seperti pemain, jual-beli pakai diamond antar bot, mining (menggali shaft), dan bikin farm gandum. Ketik nama bot + "beli" di chat untuk beli barangnya, lalu "ok <nama bot>" dan bayar diamond.
