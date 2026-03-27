# HR Display App

A native Android app for displaying real-time heart rate data from Bluetooth Low Energy (BLE) heart rate monitors.

**Project Date:** February - March 2026

## How It Works

1. **Bluetooth Discovery**: Scans for nearby BLE heart rate devices
2. **Connection**: Pairs with your heart rate monitor (chest strap, watch, etc.)
3. **Real-time Display**: Shows your current heart rate with a clean, easy-to-read interface

The app handles:
- Runtime Bluetooth permissions (Android 12+)
- BLE device scanning and filtering for heart rate services
- Continuous heart rate data streaming
- Connection state management

## Installation

### Prerequisites
- Android Studio (latest stable version)
- Android device or emulator with Bluetooth support
- A BLE-compatible heart rate monitor

### Build & Run

```bash
# Clone the repository
git clone https://github.com/JaydenSchofield/hrDisplayApp.git

# Open in Android Studio
# File -> Open -> select the hrDisplayApp folder

# Build and run on your device
# Run -> Run 'app'
```

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose with Material 3
- **Minimum SDK**: 26 (Android 8.0)
- **Target SDK**: 35
- **BLE**: Android Bluetooth Low Energy API

## Project Structure

```
app/src/main/java/com/example/hrdisplayapp/
├── MainActivity.kt          # Main entry point
├── ble/
│   └── HrBleManager.kt      # Bluetooth LE connection management
└── ui/
    └── HrScreen.kt          # Heart rate display UI
```

## Permissions Required

- `BLUETOOTH_SCAN` - Scan for BLE devices
- `BLUETOOTH_CONNECT` - Connect to BLE devices
- `ACCESS_FINE_LOCATION` - Required for BLE scanning on older Android versions

## License

MIT
