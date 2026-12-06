# VOIDKIN

Android app for Solana Seeker. Scan a token and see its risk before you buy, then pay or request
payments by QR or NFC, settled in USDC. Website: [voidkin.world](https://voidkin.world)

## Features
- **Scan & Buy:** scan a token QR or paste a mint address. Shows price, liquidity, mint and freeze
  authority, top-holder concentration and a Low / Medium / High rating. Buy through your wallet.
- **Pay & Request:** Solana Pay QR and NFC, with live USDC settlement amounts.
- **Wallet:** Mobile Wallet Adapter, with Seeker Seed Vault support.
- **Local data:** profile, watchlist and scan history are stored on the device (Room + DataStore).

## Stack
Kotlin, Jetpack Compose (Material 3), Room, DataStore, Retrofit + Moshi, CameraX, ZXing,
Solana Mobile Wallet Adapter. Data from CoinGecko, GeckoTerminal, Jupiter and Solana RPC.

## Build
Requires Android Studio and JDK 11+.

1. `cp .env.example .env` and add your own API keys.
2. Open the project in Android Studio and run the `app` configuration, or use `./gradlew assembleDebug`.

## Release signing
Set `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` (and optionally `KEY_ALIAS`) in your environment,
then run `./gradlew assembleRelease`. The keystore is never stored in the repo.

## Structure
```
app/src/main/java/world/voidkin/app/
  data/      repository, Room database, remote APIs, wallet manager, models
  ui/        screens, shared components, theme, view model
  util/      Solana Pay parser, risk analyzer, QR and NFC helpers, formatters
```
