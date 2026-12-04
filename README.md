# Cerdas Cermat (Fabric 1.21.11)

Mod kuis cerdas cermat multiplayer. Semua lewat menu (bukan chat).

## Membangun
- **Online (tanpa install):** upload isi folder ini ke repo GitHub. Tab Actions -> "Build mod" -> unduh artifact `cerdascermat-jar`
  (pakai jar yang TIDAK berakhiran `-sources`).
- **Di komputer:** JDK 21 + Gradle 9.5.1, lalu `gradle build`. Jar ada di `build/libs/`.

Mod dan Fabric API harus terpasang di **server dan semua pemain**.

## Cara pakai
- **F7** membuka menu (bisa diganti di Options > Controls > Key Binds > Cerdas Cermat).
- **Menunjuk host:** OP server menunjuk host lewat menu F7. Kalau tidak ada OP yang online (misalnya LAN),
  siapa saja boleh menunjuk host pertama. Host bisa menyerahkan perannya ke pemain lain saat persiapan.
- **Peserta:** host (atau OP) menandai pemain sebagai peserta di menu F7.
- **Panel Host:** ketik pertanyaan, isi waktu (detik), *Mulai Pertanyaan*. Peserta otomatis dibukakan layar jawaban.
- **Menjawab:** ketik jawaban lalu tekan **Enter** atau tombol *Kirim Jawaban*. Jawaban bisa dikirim ulang sebelum waktu habis.
- **Papan skor di atas layar:** sejak pertanyaan pertama dimulai, strip papan skor muncul di tengah-atas layar semua
  peserta dan host: kepala tiap pemain, nama, dan skor, urut dari tertinggi (tiga teratas berbingkai emas, perak,
  perunggu; namamu berwarna hijau). Tetap tampil antar ronde, dan hilang saat kuis diakhiri atau host keluar.
- **Penilaian:** host menilai tiap peserta dengan *Benar* / *Salah* (daftar peserta berhalaman bila banyak).
  Benar = konfeti + suara. Salah = pemain itu dilempari tomat.
- **Ronde Berikutnya** kembali ke persiapan. **Akhiri Kuis** (host atau OP) membuka papan skor dengan peringkat;
  host bisa memilih **Kuis Baru** (skor direset, peserta tetap).

## Struktur
- `src/main`   : QuizSession (logika, tanpa kelas Minecraft), paket, jaringan server, ModSounds
- `src/client` : keybinding, layar (screen/), papan skor (hud/), efek (fx/), suara (assets/cerdascermat)
