# Baby Tasting Trading Coin (Android)

Native Kotlin & Jetpack Compose rewrite of the **Baby Tasting Trading Coin (BTC)** TON Jetton launchpad, DEX market explorer, and portfolio tracker.

## Features
- **Dot-Matrix Intro Splash**: Custom Compose `Canvas` pixel-matrix animation spelling `BABY TASTING TRADING COIN` with drifting particles and skip control.
- **Home & Community Launches**: Displays TON balance, unrealized/realized coin profit, and launched coins synced with Firebase Realtime Database and cached locally in Room.
- **Markets Explorer**: Live TON DEX pools (`Trending`, `New`, `Top Liq`), featured `#1` King of the Hill pool card, and search by coin name or `EQ...` address via GeckoTerminal & DexScreener.
- **Coin Detail & Interactive OHLCV Chart**: Custom Compose `Canvas` Candlestick / Area-Line + Volume histogram chart with `1m` / `5m` / `15m` / `1H` / `1D` timeframes, theme switching (`Green/Red` & `Blue/Gold`), target price line, and touch scrubbing.
- **STON.fi Referral Swap & Creator Controls**: Live swap quotes with configurable slippage (`DataStore`), STON.fi referral-enabled route handoff (`1%` fee), and on-chain Jetton admin controls (`Mint Full Supply`, `Mint More`, `Add Liquidity Pool`, `Revoke Mint`) gated by live TonAPI `mintable` & `admin` checks.
- **Launch Coin**: Jetton launch & registration form with zero-permission Android Photo Picker (`PickVisualMedia`), optional GitHub image upload, initial supply/liquidity cost calculation, and Telegram channel announcement posting.
- **Profile, Stock, Referrals & Privacy**: TON wallet address & deep-link connection (`Tonkeeper`, `MyTonWallet`, `TG Wallet`), live Jetton stock valuations, referral link sharing, and privacy policy.

## Notes & Limitations
- **TON Connect Signing**: In-app transaction preparation constructs real STON.fi swap routes, TonAPI checks, and `ton://` / DEX deep links for external TON wallet confirmation (`Tonkeeper`, `MyTonWallet`, `Telegram Wallet`) rather than embedding a native JS TonConnect WebSocket bridge/TL-B Cell signer.
- **Backend Endpoints**: Image uploads (`/api/upload-image`) and Telegram channel posts (`/api/tg-post`) target the hosted `babytastingtradingcoin.vercel.app` API origin.
