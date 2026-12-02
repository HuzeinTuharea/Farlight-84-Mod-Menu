# Farlight 84 Root ESP (KernelSU)

Aplikasi pihak ketiga **khusus fitur ESP (Visual Only)** untuk **Farlight 84** (`com.miraclegames.farlight84`, Unreal Engine 4 ARM64) berbasis **root KernelSU**, siap build otomatis menjadi APK lewat **GitHub Actions**.

## Fitur ESP (Sesuai Tab VISUAL)
- **Players ESP:**
  - `ESP Line` (Off / Top / Center / Bottom)
  - `ESP Box` (Deactivate / 2D Box / Corner Box)
  - `ESP Distance` (jarak dalam meter)
  - `ESP Name` & `ESP Team ID`
  - `ESP Health` (bar HP dinamis hijau/kuning/merah)
  - `ESP Skeleton` (proyeksi tulang 3D-ke-2D opsional)
  - `ESP 360 Alert` (panah arah musuh di luar layar)
  - `ESP Count HUD` (`Players: X | Bots: Y` di atas tengah layar)
- **Vehicle ESP:** Nama & jarak kendaraan.
- **Colors:** Pilihan warna terpisah untuk Player, Bot, dan Vehicle.
- **In-App Offsets Editor:** Ubah offset `GWorld`, `GNames`, `CameraCache`, `Health`, `TeamID`, dll. langsung dari floating menu tanpa perlu compile ulang APK.
- **Demo Preview Mode:** Uji semua visual overlay di layar HP sebelum masuk match.

## Arsitektur Khusus KernelSU
- **100% External & Read-Only:** Daemon C++ (`libfarlight_esp_daemon.so`) berjalan sebagai proses root terpisah dan membaca memori game melalui syscall `process_vm_readv` (fallback `/proc/<pid>/mem`). Tidak ada injeksi `.so`, tidak ada `ptrace`, dan tidak ada modifikasi memori game.
- **IPC Low-Latency:** Komunikasi daemon ke overlay Android via Unix Abstract Socket (`@farlight84_esp_ipc`) dengan cap 60 FPS agar suhu HP tetap stabil.

## Cara Build APK di GitHub Actions
1. Ekstrak file ZIP ini.
2. Buat repository baru di GitHub (Public/Private).
3. Upload seluruh isi folder (pastikan folder `.github/workflows/build.yml` ikut ter-upload).
4. Buka tab **Actions** -> pilih workflow **Build Farlight84 Root ESP APK (KernelSU)** -> klik **Run workflow** (atau otomatis jalan saat push ke `main`).
5. Tunggu ~2-3 menit hingga selesai, lalu download artifact **Farlight84-RootESP-KSU-APK** (`Farlight84-RootESP-KSU-debug.apk`).

## Cara Menggunakan di HP Root KernelSU
1. Install `Farlight84-RootESP-KSU-debug.apk`.
2. Buka **KernelSU Manager** -> tab **Superuser** -> berikan izin root ke **Farlight84 Root ESP**.
3. Pastikan `com.miraclegames.farlight84` tidak diberi akses root (unmount module bila perlu).
4. Buka aplikasi -> berikan izin **Draw Over Other Apps** -> uji dulu dengan mencentang **Demo Preview Mode** lalu tekan **START ESP OVERLAY**.
5. Untuk pemakaian live di match:
   - Dump offset terbaru `libUE4.so` untuk versi Farlight 84 yang terpasang (via `UE4Dumper` atau `Dumper-7`).
   - Buka floating menu -> tab **OFFSETS** -> isi `GWorld`, `GNames`, dan offset struct terkait -> tekan **APPLY OFFSETS**.
