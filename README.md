# KOT & Billing Android App

Android tablet application that loads the web-based POS system in a WebView and provides JavaScript interface for printing to Wi-Fi thermal printers.

## Features

- **WebView Integration**: Loads the web app from the configured URL
- **JavaScript Printing Bridge**: Allows the website to print directly to Wi-Fi thermal printers
- **Tablet Optimized**: Configured for landscape orientation (tablet use)
- **ESC/POS Support**: Supports raw TCP/IP printing to thermal printers on port 9100

## Setup

1. **Open in Android Studio**
   - Open Android Studio
   - Select "Open an Existing Project"
   - Navigate to this folder and open it

2. **Sync Gradle**
   - Android Studio should automatically sync
   - If not, click "File → Sync Project with Gradle Files"

3. **Configure Web URL** (if needed)
   - Edit `app/src/main/res/values/strings.xml`
   - Update `web_app_url` to your web app URL

4. **Run the App**
   - Connect an Android tablet/emulator
   - Click the Run button (green play icon)
   - Or use: `./gradlew installDebug`

## Printing from Web App

The Android app exposes a JavaScript interface that your web app can use to print:

```javascript
// Print to thermal printer
if (window.AndroidPrinter) {
    const success = window.AndroidPrinter.print(
        '192.168.1.100',  // Printer IP address
        9100,              // Port (default: 9100)
        'hex:1B401B61011B4501Hello World'  // ESC/POS commands (hex encoded)
    );
}

// Or use the injected helper function
if (window.androidPrint) {
    window.androidPrint('192.168.1.100', 9100, 'hex:...');
}
```

### Data Format

The print function accepts data in two formats:

1. **Hex String**: Prefix with `hex:` followed by hex-encoded bytes
   ```
   'hex:1B401B61011B4501Hello World'
   ```

2. **Plain Text**: UTF-8 encoded text
   ```
   'Hello World'
   ```

## Requirements

- Android SDK 24+ (Android 7.0+)
- Tablet device or emulator
- Wi-Fi thermal printer on the same network
- Printer IP address configured in web app settings

## Project Structure

```
app/
├── src/main/
│   ├── java/com/ivy/kotbilling/
│   │   └── MainActivity.java          # Main activity with WebView and printing
│   ├── res/
│   │   ├── layout/
│   │   │   └── activity_main.xml      # WebView layout
│   │   ├── values/
│   │   │   ├── strings.xml            # App strings and web URL
│   │   │   ├── colors.xml             # App colors
│   │   │   └── themes.xml             # App theme
│   │   └── mipmap-*/                  # Launcher icons
│   └── AndroidManifest.xml            # App manifest
└── build.gradle                       # Build configuration
```

## Troubleshooting

**App doesn't load web page:**
- Check internet connection
- Verify URL in `strings.xml` is correct
- Check Logcat for errors

**Printing doesn't work:**
- Ensure printer IP is correct
- Verify printer is on the same Wi-Fi network
- Check printer port (default: 9100)
- Look for errors in Logcat

**Build errors:**
- Sync Gradle: File → Sync Project with Gradle Files
- Clean project: Build → Clean Project
- Rebuild: Build → Rebuild Project
