# ScanTimer

Android app for measuring precise barcode/QR code scanning times on industrial scanner devices.

## Supported Devices

- **Zebra TC58** (DataWedge integration)
- **Honeywell CW45** (Data Intent support)
- **Any scanner** (Keyboard Wedge fallback)

## Features

- ✅ Precise scan timing (start → finish timestamps)
- ✅ Scan history with duration tracking
- ✅ Statistics (total, average, fastest, slowest)
- ✅ Persistent storage (Room database)
- ✅ Multiple scanner modes (Broadcast Intent + Keyboard Wedge)

## Architecture

- **MVVM** pattern
- **Jetpack Compose** UI
- **Room** database
- **Kotlin Coroutines** & Flow

## Project Structure

```
app/src/main/java/com/example/scantimer/
├── data/
│   ├── model/           # ScanEvent, ScanStatistics
│   ├── database/        # Room DAO & Database
│   └── repository/      # Data access layer
├── scanner/             # Scanner integration
│   ├── ScannerManager.kt       # Zebra/Honeywell broadcasts
│   └── KeyboardWedgeHandler.kt # Keyboard mode
├── viewmodel/           # Business logic
├── ui/
│   ├── screen/          # Composable screens
│   └── theme/           # Material 3 theme
└── MainActivity.kt
```

## Requirements

- Android 7.0+ (API 24+)
- Zebra/Honeywell scanner device (or any keyboard wedge scanner)

## Setup

### For Zebra TC58 (DataWedge)

1. Open **DataWedge** app
2. Create profile for `com.example.scantimer`
3. Enable **Intent Output** → **Broadcast Intent**
4. Action: `com.symbol.datawedge.api.ACTION`

### For Honeywell CW45

1. Open **Honeywell Settings** → **Scanning**
2. Set **Wedge Method**: **Data Intent** (not Keyboard Wedge)
3. Configure:
   - Action: `com.honeywell.decode.intent.action.SCAN`
   - Extra Key: `com.honeywell.decode.data`
   - Wedge Result: **ON**

### For Keyboard Wedge Mode

If scanner operates as keyboard:
1. Configure scanner to send **Enter/CR** after scan (suffix)
2. Or manually press Enter after each scan
3. App automatically captures via text field

## Usage

1. Tap **"Start Scanner"**
2. For keyboard mode: Tap the text field
3. Scan barcodes
4. View history with precise timing

## Building

```bash
./gradlew assembleDebug
./gradlew installDebug
```

## Scan Timing

Each scan records:
- **Start timestamp** - When scan trigger pressed
- **Finish timestamp** - When data received
- **Duration** - Calculated difference

## Statistics

- Total scans count
- Average scan duration
- Fastest scan time
- Slowest scan time

## Database

Room database stores all scans persistently:
- Table: `scan_events`
- Fields: id, scannedValue, scanStartTimestamp, scanFinishTimestamp, scanDuration

## License

MIT

## Version

2.0.0 - Complete rewrite with proper architecture
