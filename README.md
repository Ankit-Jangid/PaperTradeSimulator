# Live-Data Paper Trading Simulator (BTC/USD)

A modern Android application for simulated paper trading on the BTC/USD spot market. The app pairs live market feeds from Binance public APIs (REST K-Lines and WebSocket streams) with a local offline trading engine powered by Room DB.

---

## App Screenshots

<p align="center">
  <img src="screenshots/Screenshot_1.png" width="45%" alt="Live Market Header & Candlestick Chart" />
  &nbsp;&nbsp;
  <img src="screenshots/Screenshot_2.png" width="45%" alt="Portfolio Dashboard & Order Execution Panel" />
</p>

---

## Architecture Overview

The project adheres to **Clean Architecture** principles layered with the **MVVM (Model-View-ViewModel)** pattern, enforcing clear separation of concerns, single source of truth (SSOT), and unidirectional data flow (UDF).

```
┌────────────────────────────────────────────────────────────────────────┐
│                        PRESENTATION LAYER                              │
│                                                                        │
│   ┌─────────────────────┐                 ┌───────────────────────┐    │
│   │   MainActivity.kt   │ ──(Observes)──> │  TradingViewModel.kt  │    │
│   └─────────────────────┘                 └───────────────────────┘    │
│              │                                        │                │
│              ▼                                        ▼                │
│   ┌─────────────────────┐                 ┌───────────────────────┐    │
│   │  TradingScreen.kt   │                 │    TradingUiState     │    │
│   └─────────────────────┘                 └───────────────────────┘    │
└────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌────────────────────────────────────────────────────────────────────────┐
│                          DOMAIN LAYER                                  │
│                                                                        │
│   Interfaces: MarketRepository, TradingRepository                      │
│   Models: LiveTicker, CandleStick, TradeOrder, ConnectionStatus        │
└────────────────────────────────────────────────────────────────────────┘
                                    ▲
                                    │
┌────────────────────────────────────────────────────────────────────────┐
│                           DATA LAYER                                   │
│                                                                        │
│   ┌───────────────────────────┐       ┌────────────────────────────┐   │
│   │    MarketRepositoryImpl   │       │    TradingRepositoryImpl   │   │
│   └───────────────────────────┘       └────────────────────────────┘   │
│                 │                                   │                  │
│        ┌────────┴────────┐                          │                  │
│        ▼                 ▼                          ▼                  │
│  BinanceApiService  BinanceWebSocketClient     AppDatabase / TradingDao│
│   (Retrofit REST)     (OkHttp WS Flow)            (Room SQLite DB)     │
└────────────────────────────────────────────────────────────────────────┘
```

### Layer Responsibilities

1. **Presentation Layer (`com.example.papertradingsimulator.ui`)**:
   - **`MainActivity.kt`**: Activity entry point hosting `PaperTradingSimulatorTheme` and initializing `TradingViewModel` with `collectAsStateWithLifecycle()`.
   - **`TradingViewModel.kt`**: Exposes a single immutable `TradingUiState` via `StateFlow`. Handles user actions (selecting timeframe interval, placing orders, toggling units, resetting account) and observes domain repositories.
   - **UI Components (`ui/components`)**:
     - `MarketHeader.kt`: Displays live BTC spot price, 24h metrics (High, Low, Vol), and network connection status badge (`LIVE`, `CONNECTING`, `RECONNECTING`, `OFFLINE`).
     - `CandlestickChart.kt`: Custom Compose `Canvas` renderer drawing candle wicks and bodies, price grid lines, and interactive tap/drag crosshair tooltips.
     - `PortfolioDashboard.kt`: Displays total portfolio balance, real-time PnL ($ and %), USD/BTC asset breakdown, and account reset dialog.
     - `OrderPanel.kt`: Interactive buy/sell order placement panel with unit toggling (BTC/USD) and quick percentage balance buttons (25%, 50%, 75%, 100%).
     - `TradeHistoryLedger.kt`: Chronological trade ledger list displaying executed orders.

2. **Domain Layer (`com.example.papertradingsimulator.domain`)**:
   - Holds pure Kotlin data models (`LiveTicker`, `CandleStick`, `TradeOrder`, `ConnectionStatus`, `TradeType`).
   - Declares repository contract interfaces (`MarketRepository`, `TradingRepository`).

3. **Data Layer (`com.example.papertradingsimulator.data`)**:
   - **`BinanceWebSocketClient.kt`**: Thread-safe OkHttp WebSocket client streaming live ticker prices and real-time active candles. Manages single `reconnectJob` exponential backoff (1s to 30s) and WebSocket callback instance isolation to eliminate reconnect loops.
   - **`BinanceApiService.kt`**: Retrofit interface fetching historical K-Line candlestick data from Binance public REST endpoint.
   - **`TradingDao.kt` & `AppDatabase.kt`**: Room database DAOs providing persistent reactive `Flow` observations and atomic `@Transaction` executions.
   - **Repositories (`MarketRepositoryImpl`, `TradingRepositoryImpl`)**: Implement domain interfaces, offload heavy transformations to `Dispatchers.IO`, and orchestrate local DB vs remote network operations.

---

## Data Flow & Reactive Pipeline

```
[Binance WebSocket Stream] ──> BinanceWebSocketClient ──> SharedFlow (tryEmit) ──┐
                                                                                 ├──> MarketRepositoryImpl ──> ViewModel ──> UI State ──> Compose UI
[Binance REST API (Klines)] ──> BinanceApiService ──────> suspend Result ───────┘
                                                                                 
[Room SQLite DB] ─────────────> TradingDao ─────────────> Flow (Wallet/Trades) ───> TradingRepositoryImpl ─┘
```

1. **Live Market Streaming**:
   - `BinanceWebSocketClient` opens `wss://stream.binance.com:9443/stream?streams=btcusdt@ticker/btcusdt@kline_<interval>`.
   - Incoming JSON messages parse into `LiveTicker` and `CandleStick` data objects and push to non-blocking `MutableSharedFlow` instances (`extraBufferCapacity = 64`, `DROP_OLDEST`).
   - `TradingViewModel` collects these flows in `viewModelScope` and updates `TradingUiState`.

2. **Order Execution Flow**:
   - User inputs trade quantity and clicks **BUY** or **SELL**.
   - `TradingViewModel.executeOrder()` validates inputs against `ticker.lastPrice` and dispatches to `TradingRepository.executeMarketOrder(...)`.
   - `TradingRepositoryImpl` verifies balance sufficiency and delegates to `TradingDao.executeTrade()` within a single atomic Room `@Transaction`.
   - Room updates the `user_wallet` and `trades` tables, automatically triggering updated `Flow` emissions back to the ViewModel and UI.

---

## Dependency Injection (Hilt)

Hilt manages application-wide dependency injection across three modules in `di/`:

- **`DatabaseModule.kt`**: Provides `@Singleton` instance of Room `AppDatabase` (`paper_trading_db`) and `TradingDao`.
- **`NetworkModule.kt`**: Provides `@Singleton` instances of `Gson`, `OkHttpClient` (with 15s timeouts and logging interceptor), and Retrofit `BinanceApiService`.
- **`RepositoryModule.kt`**: Uses `@Binds` to bind `MarketRepositoryImpl` -> `MarketRepository` and `TradingRepositoryImpl` -> `TradingRepository`.

---

## Network Resilience & Reconnection Strategy

When network connectivity drops:
1. `BinanceWebSocketClient` detects failure in `onFailure`/`onClosed` and transitions status to `OFFLINE`.
2. Schedules exponential backoff reconnection (`delayMillis = 1000 * 2^attempt`, capped at 30 seconds).
3. Status badge updates to `RECONNECTING`.
4. Previous WebSocket instance callbacks (`onOpen`, `onClosed`, `onFailure`) verify `webSocket == thisWebSocket` before taking action, eliminating stale callback races and state flickering.
5. Upon successful connection (`onOpen`), `reconnectAttempt` resets to 0 and status transitions to `LIVE` (`CONNECTED`).
6. `TradingViewModel` automatically re-fetches historical chart candles if chart data was missing/failed during startup.

---

## Tech Stack & Dependencies

| Category | Library / Tool | Version |
| :--- | :--- | :--- |
| **Language** | Kotlin | 2.2.10 |
| **Build Tool** | Android Gradle Plugin (AGP) | 9.5.3 |
| **UI Framework** | Jetpack Compose (BOM) | 2026.02.01 |
| **Design System** | Material 3 | Integrated |
| **Architecture** | ViewModel & Lifecycle Runtime KTX | 2.11.1 |
| **Dependency Injection** | Hilt | 2.61 |
| **Local Database** | Room DB | 2.8.5 |
| **HTTP & WebSockets** | OkHttp | 4.12.0 |
| **REST API** | Retrofit 2 + Gson Converter | 2.11.0 |
| **Annotation Processing**| KSP | 2.1.0-1.0.29 |

---

## Building and Running

### Prerequisites
- Android Studio Ladybug / Meerkat (or newer)
- JDK 17
- Android SDK 35+

### Build Debug APK
```bash
./gradlew assembleDebug
```
The output APK will be placed at `dist/app-debug.apk`.

### Run Unit Tests
```bash
./gradlew testDebugUnitTest
```
