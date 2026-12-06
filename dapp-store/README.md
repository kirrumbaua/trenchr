# Solana dApp Store Submission Package (`Trenchr`)

This folder contains the Solana dApp Store listing manifest (`config.yaml`) and store visual assets prepared for `@solana-mobile/dapp-store-cli` (`>= 1.0.1`) and the Publisher Portal (`https://publish.solanamobile.com`).

## Included Assets

| File | Dimensions | Purpose |
| :--- | :--- | :--- |
| `media/icon-512.png` | `512x512` | App & Publisher icon (pure `#000000` / `#FFFFFF` mark) |
| `media/banner-1200x600.png` | `1200x600` | dApp Store listing hero banner |
| `media/feature-1200x1200.png` | `1200x1200` | Square store feature graphic |
| `media/screenshot-1-markets.png` | `1080x1920` | Markets + Copied CA catcher |
| `media/screenshot-2-token-detail.png` | `1080x1920` | Interactive OHLCV chart, 3-Signal Entry Read & Top Traders |
| `media/screenshot-3-swap.png` | `1080x1920` | Wallet PnL, `.skr` identity, Seeker SGT & quick Sell |
| `media/screenshot-4-swap-sheet.png` | `1080x1920` | Full Buy / Sell Jupiter v1 swap sheet |

## Hosted Compliance Endpoints (Live on Vercel)

- **Privacy Policy:** https://trenchr-gamma.vercel.app/privacy
- **Terms & License:** https://trenchr-gamma.vercel.app/terms
- **Digital Asset Links:** https://trenchr-gamma.vercel.app/.well-known/assetlinks.json
- **App Icon URI:** https://trenchr-gamma.vercel.app/icon.png

## Release Build & Publish Commands (dApp Store CLI `>= 1.0.1`)

1. Build signed APK (`.apk` only, never `.aab`; keystore kept outside the repo):
   ```bash
   (cd android && ./gradlew :app:assembleRelease)
   ```
2. Verify signing certificate DN & SHA-256 fingerprint before upload:
   ```bash
   "$ANDROID_HOME/build-tools/37.0.0/apksigner" verify --print-certs android/app/build/outputs/apk/release/app-release.apk
   # Expected SHA-256: 80:DC:8A:56:7D:C5:AC:D4:D9:32:B3:46:A5:05:47:F6:FC:9D:EF:E1:1C:89:4C:A5:E4:E2:AA:9E:0B:D3:59:56
   # Expected DN: CN=Trenchr, OU=Mobile, O=kakarot.sh, L=Global, ST=NA, C=US
   ```
3. Publish release version with `@solana-mobile/dapp-store-cli` (after one-time App NFT mint on `https://publish.solanamobile.com`):
   ```bash
   printf '%s' "$DAPP_STORE_API_KEY" | npx @solana-mobile/dapp-store-cli@latest \
     --api-key-stdin \
     --apk-file android/app/build/outputs/apk/release/app-release.apk \
     --keypair ~/.config/solana/publisher.json \
     --whats-new "v1.1.0: Wallet X-Ray, Clipboard CA catcher, Buy/Sell Jupiter swaps, 1-Tap Exit Guard" \
     --verbose
   ```
