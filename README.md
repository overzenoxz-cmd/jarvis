# Jarvis Assistant (Android, Kotlin)

Asisten suara untuk Android. Sistem hanya aktif setelah kata kunci **"Jarvis"** terdengar.

## Fitur

- Wake word "Jarvis" offline (Picovoice Porcupine) lewat foreground service.
- UI melayang (overlay) muncul saat dipanggil.
- Perintah suara: `Jarvis buka <nama app>` dan `Jarvis tutup <nama app>`. Daftar app ditambahkan manual lewat UI.
- Suara AI: Text-to-Speech Android (bahasa Indonesia, nada berat).
- Keamanan lapis kedua: password (hash PBKDF2) + sidik jari / wajah lewat BiometricPrompt sistem.
  - Layar utama Jarvis bisa dikunci.
  - Tiap app di daftar bisa ditandai "kunci": membukanya lewat Jarvis butuh verifikasi dulu.

## Batasan Android (jujur)

- **Tutup app**: Android tidak mengizinkan app biasa mematikan app lain. Perintah "tutup" memakai Accessibility Service untuk kembali ke layar beranda.
- **Bukan pengganti layar kunci sistem**: verifikasi hanya berlaku untuk Jarvis dan app yang dibuka lewat Jarvis.
- Wajah memakai biometrik sistem; tersedia hanya jika perangkat mendukung dan sudah didaftarkan.
- Proyek ini belum pernah dikompilasi di lingkungan pembuatnya, jadi kemungkinan ada galat kecil saat build pertama.

## Cara pakai di Codespace

1. Upload ZIP ke Codespace, lalu: `unzip jarvis-assistant.zip && cd jarvis-assistant`
2. Push ke GitHub:
   ```
   git init && git add . && git commit -m "Jarvis"
   git branch -M main
   git remote add origin https://github.com/<user>/<repo>.git
   git push -u origin main
   ```
3. Buka tab **Actions** di GitHub, tunggu workflow "Build APK" selesai, unduh artifact `jarvis-debug-apk`, pasang di HP.

Alternatif: buka folder ini di Android Studio dan klik Run.

## Setelah terpasang

1. Daftar gratis di https://console.picovoice.ai dan salin **AccessKey**.
2. Buka Jarvis > **Pengaturan**: tempel AccessKey, atur password, aktifkan sakelar yang diinginkan.
3. Beri izin "tampil di atas aplikasi lain" dan aktifkan layanan aksesibilitas Jarvis.
4. Kembali ke layar utama, **Tambah Aplikasi**, lalu **Aktifkan Jarvis**.
5. Coba ucapkan: "Jarvis" ... "buka WhatsApp".

## Struktur kode

| File | Fungsi |
| --- | --- |
| `JarvisService.kt` | Wake word, dengar perintah, balas suara |
| `CommandProcessor.kt` | Parsing perintah buka/tutup dan balasan |
| `TtsManager.kt` | Suara AI (Text-to-Speech) |
| `OverlayView.kt` | UI melayang saat Jarvis dipanggil |
| `LockActivity.kt` | Verifikasi sidik jari / wajah / password |
| `SecurityManager.kt` | Hash password dan sesi verifikasi |
| `SettingsActivity.kt` | Menu pengaturan |
| `JarvisAccessibilityService.kt` | Aksi "kembali ke beranda" untuk perintah tutup |

## Ide pengembangan berikutnya

- Suara AI lebih natural lewat layanan TTS cloud.
- Jawaban percakapan lewat API model bahasa.
- Kunci otomatis app tertentu setiap kali dibuka (butuh Usage Access, tidak hanya lewat Jarvis).
