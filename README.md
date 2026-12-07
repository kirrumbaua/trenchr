# Trenchr

Native Android mobile trading companion built for **Solana Seeker** using Kotlin, Jetpack Compose, hardened Mobile Wallet Adapter (`TrenchrMwaLink` + `seeker-connect`), Jupiter v1 Swap routing, and live CoinGecko Pro on-chain market data.

## Download Signed APK (Latest: v1.1.5)

- **GitHub Release:** https://github.com/kirrumbaua/trenchr/releases/tag/v1.1.5
- **Direct APK Download (`41.7 MB`, signed):** https://github.com/kirrumbaua/trenchr/releases/download/v1.1.5/trenchr-v1.1.5-release.apk
- **Live Edge API Proxy & Verified Digital Asset Links:** https://trenchr-gamma.vercel.app

## Screenshots

| Live Solana Markets | Interactive Token Detail & OHLCV | One-Tap Jupiter Swap | Native MWA / Seeker Swap Sheet |
|---|---|---|---|
| ![Trenchr Markets](dapp-store/media/screenshot-1-markets.png) | ![Trenchr Token Detail](dapp-store/media/screenshot-2-token-detail.png) | ![Trenchr Swap](dapp-store/media/screenshot-3-swap.png) | ![Trenchr Swap Sheet](dapp-store/media/screenshot-4-swap-sheet.png) |

## What Trenchr Does

- **Markets (Live Solana Runners):** Live Solana trending pools, 24h volume leaders, and liquid gainers sourced from CoinGecko Pro (`/onchain/networks/solana/trending_pools` and `/onchain/pools/megafilter`) with real circular token logos, intraday sparklines, exact micro-price formatting, pool TVL, and buy/sell pressure bars.
- **Interactive Token Trade View:** Touch-scrubbable Canvas `/ohlcv` charts (`1H`, `24H`, `7D`, `30D`) with Android haptic ticks across candles, DEX pool depth, Top-10 holder concentration (`/top_holders`), 7-day holder trend (`/holders_chart`), smart-money top traders (`/top_traders`), recent large pool trades (`/trades`), and CoinGecko `/insights`.
- **Android Share Sheet to Trade:** Registers as a native Android `ACTION_SEND` target (`image/*` and `text/plain`) with silent on-device ML Kit text recognition. Share any token chart screenshot, tweet, or contract address from X, Telegram, Discord, or Photos to jump directly onto its live Chart and Swap screen.
- **One-Tap Solana Swaps:** Live Jupiter v1 quotes (`/swap/v1/quote` and `/swap/v1/swap`) with slippage control and native Mobile Wallet Adapter / Seeker Connect signing.
- **Background Push Alerts + Glance Home-Screen Widget:** `WorkManager` monitors active Take-Profit, Stop-Loss, and Pool Liquidity Drop triggers against CoinGecko Pro batch endpoints (`/onchain/networks/solana/tokens/multi/{addresses}`), firing Android notifications that open directly to Swap alongside a pure-black Glance home-screen widget.
- **Wallet PnL, `.skr` Domains & Seeker Genesis Token (`SGT`):** Live Solana portfolio balances and realized/unrealized PnL (`/onchain/wallets/{address}/balances` and `/pnl`), `.skr` domain lookup (`@solana-mobile/skr-domain`), and server-side SIWS verification of Seeker Genesis Token ownership (`@solana-mobile/skr-genesis-token`).

## Architecture & Security

- **`android/`** - Native Kotlin + Jetpack Compose Android app (`sh.kakarot.trenchr`, `minSdk 26`, `targetSdk 37`). Zero API keys are bundled in the APK.
- **`proxy/`** - Lightweight Next.js server-side proxy deployed on Vercel (`https://trenchr-gamma.vercel.app`) that holds `COINGECKO_API_KEY` strictly in server environment variables, serves edge-cached CoinGecko Pro responses, builds Jupiter v1 swap transactions, resolves `.skr` domains, verifies SIWS/SGT challenges, and hosts Digital Asset Links (`/.well-known/assetlinks.json`), `/privacy`, and `/terms`.
- **`dapp-store/`** - Complete Solana dApp Store submission package (`config.yaml`, `512x512` icon, `1200x600` banner, `1200x1200` feature graphic, four `1080x1920` screenshots, and `@solana-mobile/dapp-store-cli` >= 1.0.1 publish runbook).

## Local Development

### 1. Start the API Proxy
```bash
cd proxy
cp .env.example .env.local
# Add your COINGECKO_API_KEY to .env.local
npm install
npm test
npm run dev
```

### 2. Build the Android APK
```bash
cd android
./gradlew testDebugUnitTest assembleDebug
```

## Attribution

Market, pool, OHLCV, holder, top trader, wallet PnL, and insight data powered by **CoinGecko API**. Swap quotes and routing powered by **Jupiter**. Built by **kakarot.sh** (`@0xkakarotsh`).
