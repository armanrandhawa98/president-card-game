# Android Studio Setup Checklist

## ✅ Project Opening Steps

1. **Open Project**: File → Open → Navigate to president-card-game folder
2. **Gradle Sync**: Wait for "Gradle sync" to complete (watch bottom status bar)
3. **SDK Setup**: Accept any SDK download prompts
4. **Build**: Ensure project builds successfully

## 🔧 If You Encounter Issues

### Gradle Sync Problems
- **Solution 1**: File → Invalidate Caches and Restart
- **Solution 2**: Build → Clean Project, then Build → Rebuild Project
- **Solution 3**: Check internet connection for dependency downloads

### SDK Issues
- Go to: File → Project Structure → SDK Location
- Ensure Android SDK path is set correctly
- Install required SDK platforms if prompted

### JDK Issues
- Go to: File → Project Structure → Project
- Set Project SDK to JDK 11 or higher
- Android Studio includes a JDK if you don't have one

## 📱 Device Setup Options

### Option A: Android Emulator (Recommended for First Run)
1. Tools → AVD Manager
2. Click "Create Virtual Device"
3. Choose device: Pixel 6 or Pixel 7
4. Choose system image: API 34 (Android 14) or API 33 (Android 13)
5. Click "Next" → "Finish"
6. Start the emulator by clicking the green play button

### Option B: Physical Device
1. Enable Developer Options on your Android device:
   - Settings → About Phone → Tap "Build Number" 7 times
2. Enable USB Debugging:
   - Settings → Developer Options → USB Debugging (ON)
3. Connect device via USB cable
4. Accept USB debugging prompt on device

## ▶️ Running the App

1. **Select Target**: Choose your emulator or device from dropdown next to green play button
2. **Run**: Click green play button (or press Shift+F10)
3. **Wait**: App will build and install (first build takes longer)
4. **Success**: App should launch showing the President card game home screen

## 🎮 What You Should See

- **Home Screen**: Title "President Card Game" with Create Game, Join Game, Settings buttons
- **Navigation**: Tap "Create Game" to see the game table
- **Game Screen**: Player hand at bottom, center table area, Pass/Play/Hint buttons
- **Settings**: Toggle various game rules (runs, burns, jokers, etc.)

## 🐛 Troubleshooting

### App Won't Build
1. Check Gradle sync completed successfully
2. Ensure all dependencies downloaded
3. Try: Build → Clean Project → Rebuild Project

### App Crashes on Startup
1. Check Logcat for error messages (View → Tool Windows → Logcat)
2. Look for red error messages
3. Common issues: Missing permissions, Hilt setup problems

### Emulator Issues
1. Increase emulator RAM: AVD Manager → Edit → Advanced → RAM: 4GB+
2. Enable hardware acceleration
3. Try different API level if current one doesn't work

## 🔧 VS Code Integration (Optional)

If you want to edit in VS Code while running in Android Studio:
1. Keep Android Studio open for building/running
2. Open same project folder in VS Code for editing
3. Install "Kotlin Language Support" extension in VS Code
4. Save changes in VS Code, then build/run from Android Studio