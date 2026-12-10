# Changelog

Semua perubahan penting didokumentasikan di sini.
Format versi: `YYYY.MM.DD-HHMM` (tanggal lengkap + jam).

## 2026.12.10-2152 — First release

### Added
- Project Bitstream (Kotlin + Jetpack Compose, Material 3, dark-first).
- Design system: warna, tipografi, shape, logo Canvas, komponen bersama.
- Layar: Onboarding, Home, Search, Detail, Live Detail, Player, Settings.
- Navigasi back-stack saveable + back handler.
- Engine extension: layer kompatibilitas host CloudStream
  (`RepositoryManager`, `Repository`, `Plugin`, `PluginManager`, `RepositoryData`).
- Repo bawaan **megarepo** (prebuilt, non-removable).
- Auto-install `MegaProvider` + `StreamPlay` saat startup (dengan fallback repo).
- Pencarian live lintas provider + detail provider nyata + resolusi link.
- Pemutar ExoPlayer (Media3) untuk `ExtractorLink`.
- Build script pintar `scripts/build.sh` (dirty/incremental default, versioning tanggal-jam).