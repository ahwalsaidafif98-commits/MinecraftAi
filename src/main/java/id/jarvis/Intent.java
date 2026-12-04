package id.jarvis;

/** Hasil pemahaman perintah. aksi: biome, structure, item, rumah, disc, resep, setuju, selesai, batal, stop, ngobrol */
public record Intent(String aksi, String target, int jumlah, String jawaban) {
}
