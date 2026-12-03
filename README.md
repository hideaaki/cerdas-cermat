# Cerdas Cermat (Fabric 1.21.11)

Mod kuis cerdas cermat multiplayer. Semua lewat menu (bukan chat).

## Membangun
1. Pasang JDK 21.
2. Buat Gradle wrapper sekali saja: `gradle wrapper --gradle-version 9.5.1`
   (atau salin `gradle/`, `gradlew`, `gradlew.bat` dari template di https://fabricmc.net/develop)
3. `./gradlew build`  -> jar ada di `build/libs/`
4. Tes: `./gradlew runServer` dan `./gradlew runClient` (jalankan 2 client untuk tes multiplayer)

Mod harus terpasang di **server dan semua pemain** (Fabric API juga).

## Cara pakai
- **F7** membuka menu. Tombolnya bisa diganti di Options > Controls > Key Binds > Cerdas Cermat.
- **Menu Pengaturan:** pilih satu pemain jadi Host, lalu tandai pemain lain sebagai Peserta.
  Kalau belum ada host, siapa saja boleh menunjuk host pertama; setelah itu hanya host yang mengatur.
- **Panel Host:** ketik pertanyaan, isi waktu (detik), tekan *Mulai Pertanyaan*.
  Peserta otomatis dibukakan layar jawaban dengan countdown.
- Host melihat jawaban masuk secara langsung. Saat waktu habis (atau host menekan *Akhiri Sekarang*),
  host menilai tiap peserta dengan *Benar* / *Salah*.
- **Benar:** konfeti + suara. **Salah:** pemain itu dilempari tomat.
- *Ronde Berikutnya* kembali ke persiapan; skor tersimpan selama host dan peserta masih online.

## Struktur
- `src/main`   : QuizSession (logika, tanpa kelas Minecraft), paket, jaringan server
- `src/client` : keybinding, layar (screen/), efek (fx/)

## Belum punya .jar?
Zip ini berisi source code. File .jar baru ada setelah di-build.
- **Tanpa install apa pun:** upload semua isi folder ini ke repo GitHub, lalu buka tab Actions -> "Build mod" -> unduh artifact `cerdascermat-jar`. Pakai jar yang TIDAK berakhiran `-sources`.
- **Di komputer sendiri:** ikuti bagian "Membangun" di atas.
