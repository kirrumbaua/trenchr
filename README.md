# Trenchr

Native Android Solana mobile trading companion built for **Solana Seeker** with Kotlin, Jetpack Compose, **CoinGecko Pro Onchain API**, **Seeker Connect / Mobile Wallet Adapter**, and **Jupiter v1**.

Point your camera, or share any chart screenshot, QR code, or contract address, to open live haptic OHLCV charts, check top-trader retention, contract safety, and thin-volume risks at a glance, then swap or set background price alerts in one tap.

## Download Signed APK (v1.2.0)

- **GitHub Release:** https://github.com/kirrumbaua/trenchr/releases/tag/v1.2.0
- **Direct Signed APK Download:** https://github.com/kirrumbaua/trenchr/releases/download/v1.2.0/trenchr-v1.2.0-release.apk
- **Live Edge API Proxy & Verified Digital Asset Links:** https://trenchr-gamma.vercel.app (`/.well-known/assetlinks.json`)
- **Demo Video (X):** https://x.com/0xkakarotsh/status/2130392991005368699

## Screenshots

| Live Solana Markets & Camera Scan | Clean Charts & Token Checks | Seeker Connect & `.skr` Watch Mode | Protected 1-Tap Jupiter Swaps |
|---|---|---|---|
| ![Trenchr Markets](dapp-store/media/screenshot-1-markets.png) | ![Trenchr Token Detail](dapp-store/media/screenshot-2-token-detail.png) | ![Trenchr Seeker Connect and Watch Mode](dapp-store/media/screenshot-3-wallet.png) | ![Trenchr Swap Sheet](dapp-store/media/screenshot-4-swap-sheet.png) |

## Core Features

- **Clean Interactive OHLCV Charts:** Touch-scrubbable native Canvas price history (`1H`, `24H`, `7D`, `30D`) with subtle Android haptic ticks across timestamps, pure price scaling, and tabular Geist typography.
- **On-Chain Token Safety & Top-Trader Checks:** Combines CoinGecko Pro top-10 profitable trader retention (`holding` vs `exited`), contract mint and freeze authority checks, liquidity lock percentage, top-10 wallet concentration, pool age, and thin-volume anomaly detection into one scannable monochrome list.
- **Live CameraX QR & OCR Scanner + Share Sheet:** Tap the camera scan icon inside the Markets search bar to point your phone camera at any Solana Pay QR code, contract address, chart ticker, or `.skr` handle via CameraX and on-device ML Kit Barcode & Text Recognition, or share any screenshot directly from X, Telegram, or Photos via Android `ACTION_SEND`.
- **Protected 1-Tap Jupiter v1 Swaps:** Evaluates contract authorities, thin volume, creator supply, pool lock %, top-trader exits, and Jupiter v1 price impact directly inside the Buy/Sell swap sheet with a tactile warning haptic whenever risk is detected.
- **Background Price & Liquidity Alerts + Glance Widget:** `WorkManager` monitors Take-Profit, Stop-Loss, and Pool Liquidity Drop triggers against CoinGecko Pro batch prices and launches straight into Swap on tap, paired with a pure-black Android Glance home-screen widget.
- **Zero-Wallet-Wall `.skr` & Whale Watch Mode:** Preview live CoinGecko balances, realized/unrealized PnL, and per-token average entry prices for any `.skr` domain or Solana address immediately with no wallet connection required.

## How Coingecko API is used

All market discovery, token intelligence, security checks, top-trader tracking, wallet PnL, and background alert polling are powered by the **CoinGecko Pro & Onchain API** through our server-side Next.js edge proxy (`proxy/src/lib/coingecko.ts`, keeping `COINGECKO_API_KEY` strictly off-device):

| CoinGecko Endpoint | Purpose in Trenchr |
|---|---|
| `GET /onchain/networks/solana/trending_pools` | Live Solana trending runners, logos, 24h sparkline reconstruction, TVL, and buy/sell pressure |
| `GET /onchain/pools/megafilter` | High-volume Solana pools (`Volume`) and liquid momentum leaders (`Gainers`) |
| `GET /onchain/networks/solana/tokens/{mint}?include=top_pools` & `/onchain/search/pools` | Instant CA, ticker, QR, OCR, and clipboard token resolution |
| `GET /onchain/networks/solana/pools/{pool}/ohlcv/{timeframe}` | Interactive haptic OHLCV charts across `1H`, `24H`, `7D`, and `30D` |
| `GET /onchain/networks/solana/tokens/{mint}/top_traders?traders=10` | Top-10 profitable trader retention (`holding` vs `exited`), realized PnL, average buy prices, and clickable wallet inspection |
| `GET /onchain/networks/solana/tokens/{mint}/info` | Contract mint authority, freeze authority, creator holding %, and launchpad graduation details |
| `GET /onchain/networks/solana/pools/{pool}` | Pool creation age (`poolAgeHours`) and locked liquidity percentage (`locked_liquidity_percentage`) |
| `GET /onchain/networks/solana/tokens/{mint}/top_holders` & `/holders_chart?days=7` | Top-10 wallet concentration and 7-day holder count growth delta |
| `GET /onchain/networks/solana/pools/{pool}/trades` | Live large whale buys/sells stream when top traders are sparse |
| `GET /onchain/wallets/{address}/balances` & `/onchain/wallets/{address}/pnl` | Connected wallet and Watch Mode portfolio balance, realized/unrealized PnL, and per-token `average_buy_price_usd` |
| `GET /onchain/networks/solana/tokens/multi/{addresses}` & `GET /insights` | Batched `WorkManager` background alert polling and Solana market briefs |

**Attribution:** Live market, pool, OHLCV, holder, top trader, wallet PnL, security, and insight data: [Data provided by CoinGecko](https://www.coingecko.com/en/api).

## How Solana Mobile is used

Trenchr is architected from the ground up as a native Solana Mobile Android application (following the `kotlin-compose-minimal` stack, `compileSdk 37`, `minSdk 26`, zero WebView wrappers):

- **Seeker Connect SDK & Hardened MWA Transport:** Integrates `com.solanamobile:seeker-connect` and `com.solanamobile:seeker-connect-compose` (`SeekerConnect`, `SeekerConnectButton`, `SeekerConnectDialogs`, `walletAvailability()`, `SharedPreferencesAuthorizationCache`) backed by `TrenchrMwaLink` for singleTask wallet reliability and post-resume DNS recovery.
- **`.skr` Seeker Domains (`@solana-mobile/skr-domain`):** Forward and reverse `.skr` domain resolution on the Wallet tab, trader holding sheets, and Watch Mode search bar.
- **Seeker Genesis Token (`SGT`) Real Utility (`@solana-mobile/skr-genesis-token`):** Cryptographic Sign-In-With-Solana (`SIWS`) challenge/verification on the backend verifies SGT ownership and unlocks **unlimited background alert slots** (standard non-SGT users receive 3 active slots).
- **Native Android Hardware & Ergonomics:** Live CameraX + ML Kit QR/OCR scanner, Android `ACTION_SEND` Share Sheet intent handling, tactile haptic ticks and warnings, adaptive Material 3 navigation, `>= 48dp` touch targets, TalkBack semantics, reduced-motion support, Glance home-screen widget, verified Digital Asset Links (`/.well-known/assetlinks.json`), and complete Solana dApp Store manifest (`dapp-store/config.yaml`).

## Architecture & Security

- **`android/`**: Native Kotlin + Jetpack Compose Android app (`sh.kakarot.trenchr`, `versionCode 8`, `versionName 1.2.0`, R8 minified). Zero API keys exist in client code or the release APK.
- **`proxy/`**: Next.js edge proxy (`https://trenchr-gamma.vercel.app`) holding `COINGECKO_API_KEY` solely in server environment variables, serving edge-cached CoinGecko Pro payloads, Jupiter v1 swap builders, `.skr` resolution, SIWS/SGT verification, `/.well-known/assetlinks.json`, `/privacy`, and `/terms`.
- **`dapp-store/`**: Complete Solana dApp Store release package (`config.yaml`, `512x512` icon, `1200x600` banner, `1200x1200` feature graphic, and four `1080x1920` screenshots).

## Local Setup

### 1. Run the API Proxy
```bash
cd proxy
cp .env.example .env.local
# Add your COINGECKO_API_KEY inside .env.local
npm install
npm test
npm run dev
```

### 2. Build & Test the Android App
```bash
cd android
./gradlew testDebugUnitTest assembleDebug
```

To build a signed release APK against your keystore (kept outside git):
```bash
./gradlew assembleRelease \
  -PTRENCHR_KEYSTORE_PATH=/path/to/keystore.jks \
  -PTRENCHR_KEYSTORE_PASSWORD=... \
  -PTRENCHR_KEY_ALIAS=trenchr \
  -PTRENCHR_KEY_PASSWORD=...
```

## Built from 1 Dec Onwards

Built end-to-end from **December 2026** specifically for the Solana Mobile x CoinGecko Long-Tail Seeker Mobile Apps track: the Next.js CoinGecko Pro + Jupiter + `.skr` + SGT edge proxy (`proxy/`), full Kotlin + Jetpack Compose Android client (`android/`), token safety and thin-volume swap protection engine, CameraX QR/OCR scanner, Glance widget, `WorkManager` alerts, automated Vitest + JUnit test suites, Compose preview + physical Android hardware verification, and Solana dApp Store release package (`dapp-store/`).

## Attribution

Market, pool, OHLCV, holder, top trader, contract safety, wallet PnL, and insight data: [Data provided by CoinGecko](https://www.coingecko.com/en/api). Swap quotes and routing powered by **Jupiter**. Built by **kakarot.sh** (`@0xkakarotsh`).
