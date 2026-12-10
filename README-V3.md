# Baby Tasting Trading Coin — V3

## Included
- Existing TON wallet, Jetton launch, chart, portfolio, referral, profile, liquidity and trading screens are retained.
- Community-launched coins are no longer injected into the Explore / market pool list. External TON DEX pools remain searchable. The user's launch history remains available from Home / My Launches and coin deep links.
- Mint / Mint More / Revoke controls are shown only after a fresh on-chain status check and only to the current Jetton admin wallet.
- Minting re-checks `mintable` on TON immediately before building the transaction. If mint has been revoked, the app hides all mint controls and refuses mint requests.
- Revoke Mint sends the Jetton admin-change-to-null transaction. The UI marks supply fixed only after TON API reports `mintable: false`; while confirmation is pending, mint controls remain hidden until status is refreshed.
- Launches are posted to the configured Telegram channel after the launch transaction flow completes.
- A Vercel Cron endpoint posts a daily coin spotlight at 09:00 UTC (14:30 India time).
- Launch fee is 0.30 TON to the fee wallet configured in the app.
- Trading uses STON.fi referral-enabled routes only, with a 1% referral fee configured to the app fee wallet. Fee-free fallback routes are intentionally disabled. If STON.fi cannot build a referral-fee route for a token, the swap will fail rather than silently trade without your referral commission.

## Deploy
1. Deploy the contents of this `baby/` folder as the Vercel project root.
2. Add these Vercel Environment Variables:
   - `TG_BOT_TOKEN` — secret token from BotFather.
   - `TG_CHANNEL_USERNAME` — channel username (for example `@YourChannel`).
   - `CRON_SECRET` — a long random secret used by the daily cron endpoint.
   - `FIREBASE_DATABASE_URL` — the Realtime Database URL, without a trailing slash.
   - `GITHUB_TOKEN`, `GITHUB_OWNER`, `GITHUB_REPO` — required only for GitHub image uploads; `GITHUB_BRANCH` is optional (defaults to `main`).
3. Add the Telegram bot as a channel administrator with permission to post messages.
4. Redeploy after adding environment variables.
5. Test a coin launch, confirm the transaction on Tonviewer, and check Vercel Function Logs for Telegram API errors.

## Daily Telegram post
Vercel Cron calls `/api/daily-post` every day at 09:00 UTC. The route requires `Authorization: Bearer <CRON_SECRET>` (provided by Vercel Cron when configured with the secret header; if your Vercel setup does not add it automatically, configure the cron request header or invoke it manually with that header). It reads `launchedCoins` from Firebase and selects a daily spotlight.

For the daily route to read coin metadata, Firebase Realtime Database must allow the server-side read used by this endpoint. Keep writes protected; do not make the entire database publicly writable. For production, migrate client writes to authenticated Firebase users and enforce owner-based Realtime Database Security Rules.

## Commission and chain behavior
- The 0.30 TON launch fee is included in the launch transaction and sent to the fee wallet constant in `index.html`.
- The 1% trading referral is passed to STON.fi. It is not a universal fee on every TON DEX: routes that do not support this referral flow are not used by the in-app Swap button. Actual referral proceeds depend on STON.fi route support and successful on-chain execution.
- TON Connect wallet confirmation is required for launch, swap, mint and revoke operations. Never share a wallet seed phrase or private key with this app.
- A wallet confirmation/submitted transaction is not finality. Check the transaction on TON before relying on it.
- Revoke Mint is irreversible for the standard Jetton admin flow: the admin address is set to null. Verify the deployed Jetton contract and test with a small testnet coin before mainnet use.

## Firebase security warning
The existing client app writes to Realtime Database directly. This package does not silently replace your existing database schema or pretend those client writes are secure. Configure Firebase Authentication and restrictive Realtime Database Rules before handling valuable user or referral data. Never use public write access in production.
