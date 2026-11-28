# Hafiz AI Android v2.0

Ini adalah proyek aplikasi Android native (Kotlin), bukan HTML. Target minimum Android 10 (API 29). Aplikasi memakai UI native Android, menyimpan 60 pesan terakhir secara lokal, dan mengirim maksimal 16 pesan terakhir ke backend.

## Yang sudah dibuat

- Nama aplikasi dan ikon Hafiz AI.
- Antarmuka chat native biru-putih.
- Splash/halaman sambutan di dalam aplikasi.
- Percakapan baru, saran prompt, riwayat lokal.
- Koneksi chat ke server melalui HTTPS.
- Server FastAPI yang memakai OpenAI Responses API.
- API key disimpan di server, bukan di APK.

## Yang belum tersedia

Belum ada APK terkompilasi dan belum ada server online/API key yang terpasang. Tanpa server HTTPS dengan API key yang valid, chat tidak dapat memperoleh jawaban AI. Tidak ada AI yang bisa menjawab semua hal secara sempurna; model bisa salah, tidak tahu, atau perlu verifikasi.

## Membangun APK

Buka folder `Hafiz_AI_v2` sebagai proyek di Android Studio atau IDE Android yang mendukung Gradle. Gunakan JDK 17 dan Android SDK Platform 35. Setelah Gradle sync selesai, jalankan tugas `:app:assembleDebug`. APK debug akan dibuat di `app/build/outputs/apk/debug/app-debug.apk`.

Tidak tersedia Android SDK/Gradle build environment pada mesin pembuat berkas saat proyek ini dibuat, jadi APK belum dapat dikompilasi di sini.

## Menghubungkan AI

1. Siapkan backend pada folder `backend/` dan deploy ke layanan server HTTPS.
2. Pemilik/dewasa tepercaya perlu mengatur akun API dan penagihan. Pemakaian API dibayar berdasarkan penggunaan dan terpisah dari paket ChatGPT.
3. Simpan API key hanya pada environment secret server sebagai `OPENAI_API_KEY`.
4. Jalankan endpoint `GET /health` untuk memeriksa server.
5. Buka Hafiz AI di Android, tekan ikon roda gigi, lalu masukkan URL dasar HTTPS server (tanpa `/chat`).
6. Coba kirim pesan sederhana.

Jangan mengirim API key melalui chat, screenshot, atau kolom pengaturan aplikasi. Pengaturan server hanya untuk URL server.

## Build APK melalui GitHub Actions (tanpa memakai RAM HP)

1. Buat repository baru di GitHub (boleh Private) bernama `Hafiz-AI`.
2. Ekstrak ZIP proyek ini. Unggah **isi folder** `Hafiz_AI_v2` ke repository, termasuk folder tersembunyi `.github/workflows/`.
3. Buka tab **Actions** pada repository dan izinkan Actions jika diminta.
4. Pilih workflow **Build Hafiz AI APK**, tekan **Run workflow**, lalu **Run workflow** sekali lagi.
5. Tunggu sampai proses selesai dengan tanda hijau.
6. Buka hasil run tersebut, cari bagian **Artifacts**, lalu unduh `Hafiz-AI-debug-apk`.
7. Ekstrak ZIP artifact; di dalamnya ada `app-debug.apk`. Pindahkan ke HP dan instal.

Workflow ini mengompilasi APK debug di runner GitHub menggunakan JDK 17 dan Gradle 8.9. Build APK tidak memerlukan API key AI. Agar chat menghasilkan jawaban AI, backend tetap harus di-deploy ke server HTTPS dan dikonfigurasi secara terpisah seperti dijelaskan di atas.
