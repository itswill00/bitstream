# Bitstream

**Bitstream** adalah media center Android yang **langsung siap dipakai** — tanpa
setup repo manual. Install APK, buka, langsung tonton.

<p align="left"><img src="https://img.shields.io/badge/status-first%20release-22D3EE" /> <img src="https://img.shields.io/badge/license-GPL--3.0-5B8CFF" /></p>

## Fitur

- **Zero setup** — repo komunitas (**megarepo**) sudah terpasang bawaan dan tidak bisa dihapus.
- **Provider langsung aktif** — engine otomatis memasang `MegaProvider` lalu `StreamPlay`.
- **Kompatibel extension CloudStream** — memakai `library` resmi CloudStream, jadi extension `.cs3` yang ada tetap jalan.
- **UI/UX dari nol** — Kotlin + Jetpack Compose, Material 3, dark-first.
- **Pemutar modern** — ExoPlayer (Media3) + HLS/DASH.
- **Detail provider nyata** — cari lintas provider, buka detail, pilih episode, putar.

## Build

Semua build lewat satu script pintar. **Dirty / incremental build adalah default**
(memakai Gradle daemon + build cache, jadi cepat).

```bash
# Debug incremental
scripts/build.sh

# Release incremental + auto-sign (kalau keystore tersedia)
scripts/build.sh -t release

# Versi tertentu (format tanggal lengkap + jam: YYYY.MM.DD-HHMM)
scripts/build.sh -t release -v 2026.12.10-2152 -s

# Build lalu install ke device
scripts/build.sh -i

# Opsi lain
scripts/build.sh --config-cache    # aktifkan Gradle configuration cache
scripts/build.sh --clean           # clean build (lebih lambat, opt-in)
```

Output ditaruh di `dist/bitstream-<versi>-<tipe>.apk`.

### Versioning

Format default: **`YYYY.MM.DD-HHMM`** (tanggal lengkap + jam), dihitung otomatis
saat build. Bisa di-override dengan `-v`.

## Struktur

```
app/src/main/java/com/bitstream/app/
  BitstreamApp.kt        # Application: menyalakan engine
  MainActivity.kt        # navigasi & root Compose
  data/                  # model & konten contoh
  engine/                # orkestrasi engine, live search, resolusi link
  ui/theme/              # warna, tipografi, shape, tema
  ui/components/         # logo, tombol, kartu poster, bottom bar
  ui/screens/            # onboarding, home, search, detail, player, settings
  ui/navigation/         # navigator back-stack

app/src/main/java/com/lagradost/cloudstream3/
  plugins/               # layer kompatibilitas host extension
  ui/settings/extensions/# RepositoryData (kompat)

library/                 # CloudStream extension API (vendor)
scripts/build.sh         # build script pintar
```

## Keamanan & legal

- Bitstream **tidak menyediakan sumber media**. Provider adalah extension pihak ketiga.
- Distribusi lewat sideload / APK, bukan Play Store.
- `library/` berasal dari CloudStream (GPL-3.0) — lihat `LICENSE` dan `NOTICE.md`.