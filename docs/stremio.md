# Stremio addons

Bitstream can install Stremio addons by manifest URL from **Settings → Stremio addons**.
Installed addons are combined into one virtual provider named **Stremio**, so
Home, Search, Detail and Playback use the same flows as CloudStream extensions.

## Supported manifest resources

- `catalog`: home rows and search, including the `skip`, `search` and required
  basic extras.
- `meta`: movie and series detail, episode lists, cast, genres, poster,
  background, logo and rating.
- `stream`: direct `http(s)` streams, including HLS and DASH manifests, plus
  inline subtitles. Request headers from `headers` and
  `behaviorHints.proxyHeaders.request` are forwarded.
- `subtitles` resource endpoints are not queried yet; inline stream subtitles
  are supported.

Streams are aggregated from every enabled stream addon, matching Stremio's
meta-plus-stream addon model. A catalog/meta addon such as Cinemeta is needed
to browse and open titles; stream-only addons then contribute sources to those
detail pages.

## Current limits

- Torrent entries (`infoHash` / `fileIdx`), YouTube ids and external-only
  streams are skipped for now. They need a torrent/debrid resolver or an
  external-player hand-off and are intentionally outside this first pass.
- Addon-specific configuration pages are not embedded. Paste the configured
  manifest URL as provided by the addon. A base template manifest such as
  `https://aiostreams.elfhosted.com/stremio/manifest.json` has no resources
  until configured; use the generated install link from its configure page
  instead.
- Manifest URLs can contain tokens or debrid keys, so they are stored encrypted
  through `SecureSecrets` and excluded from backups.
- Addon manifest, catalog and stream responses are capped at 1 MB with a 15
  second request timeout.
