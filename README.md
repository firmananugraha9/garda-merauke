URL dan publishable key GARDA sudah terpasang. Variabel GitHub hanya diperlukan untuk mengganti konfigurasi Android.

# GARDA · Gardu Merauke
Prototipe Android native Java dan dashboard web statis. Jalankan schema.sql satu kali pada proyek Supabase baru. Buat pengguna lewat Auth dan beri profil dari SQL Editor, contoh:
```sql
insert into profiles(id,role,unit) values ('UUID_DARI_AUTH','inspektor','KURIK');
```
Inspektor dapat menginput dan membaca unitnya. Team leader membaca seluruh gardu unitnya. Super admin membaca lintas unit dan dapat memperbarui master via API. Administrasi akun masih melalui Supabase. Gunakan hanya publishable key pada klien.

Untuk histori, jalankan private/import.sql pada database setelah schema. Untuk regenerasi dari root: pip install openpyxl lalu python tools/import_history.py "Histori GARDA.xlsx" "Daftar Gardu.xlsx". Preview privat dan SQL berisi data operasional, keluarkan dari Git dan deployment. Foto, tanggal asli, data jurusan dan cos phi dipertahankan di nilai JSON. Waktu urut histori memakai TIMESTAMP dengan asumsi WIT. Nomor gardu dibedakan per unit. Periksa hasil pemetaan aset dan pencilan sebelum produksi. Beban/timpang historis mengikuti format persen Excel, kosong jika arus utama tidak lengkap. Label R-T dan T-R dipertahankan apa adanya. Aplikasi baru memakai R-S, S-T, T-R. Kapasitas master dari baris terbaru. Merek dan koordinat dapat dilengkapi di tabel gardu. Belum mendukung histori penggantian trafo dalam satu gardu.

Untuk dashboard, Di Vercel pilih root web, preset Other, tanpa build. Preview privat dapat dibuka langsung di browser. Peta interaktif membutuhkan internet.

Untuk APK uji, unggah source ke repo privat, jalankan workflow GARDA APK, unduh artifact lalu ekstrak APK. Build lokal dengan Android SDK 35, JDK 17, Gradle 8.9 dan environment variables yang sama: gradle :android:assembleDebug. Distribusi produksi memerlukan signing key rilis yang dipertahankan untuk pembaruan. APK debug CI berbeda run dapat memakai kunci berbeda.

Login dan sinkronkan pertama kali saat online. Data disimpan privat per akun pada perangkat. Input disimpan sebelum dicoba kirim. Jika pengiriman gagal, buka aplikasi dan tekan Sinkronkan setelah sinyal kembali. Jika sesi kedaluwarsa, masuk kembali dengan akun sama. Belum ada worker sinkronisasi latar belakang. Beban baru adalah estimasi jumlah V fase-netral × I fase dibagi kVA nameplate × 100/1000. Ketidakseimbangan arus memakai rata-rata simpangan absolut dari arus rata-rata, dibagi arus rata-rata × 100. Nol arus rata-rata menghasilkan nilai tidak terdefinisi. Deviasi tegangan memakai penyimpangan absolut terbesar dari 220 V pada tiga fase. Indikator ini menggambarkan sampel saat ukur.
