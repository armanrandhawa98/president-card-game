# President Card Game - Android App

A multiplayer card game implementation in Kotlin with Jetpack Compose, featuring the classic "President" (also known as Asshole/Scum) card game with configurable rules.

## Project Structure

```
president-card-game/
├── app/
│   ├── build.gradle.kts          # App-level dependencies and configuration
│   ├── proguard-rules.pro        # ProGuard configuration
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/arman/presidentcardgame/
│       │   │   ├── MainActivity.kt                    # Main activity with Compose setup
│       │   │   ├── PresidentCardGameApplication.kt    # Hilt application class
│       │   │   ├── models/                           # Data models
│       │   │   │   ├── Card.kt                       # Card and Joker models
│       │   │   │   ├── Combo.kt                      # Card combination logic
│       │   │   │   ├── GameConfig.kt                 # Game configuration options
│       │   │   │   ├── GameState.kt                  # Game state management
│       │   │   │   ├── PlayerState.kt                # Player state and titles
│       │   │   │   ├── Rank.kt                       # Card ranks (3-2, 2 highest)
│       │   │   │   └── Suit.kt                       # Card suits and colors
│       │   │   ├── rules/                            # Game rules engine
│       │   │   │   ├── RuleSet.kt                    # Rule interface (Strategy pattern)
│       │   │   │   └── ClassicRuleSet.kt             # Classic President rules
│       │   │   ├── ui/                               # Compose UI components
│       │   │   │   ├── PresidentCardGameApp.kt       # Main navigation
│       │   │   │   ├── screens/                      # Screen composables
│       │   │   │   │   ├── HomeScreen.kt             # Main menu
│       │   │   │   │   ├── GameScreen.kt             # Game table UI
│       │   │   │   │   └── SettingsScreen.kt         # Rule configuration
│       │   │   │   └── theme/                        # Material Design theme
│       │   │   │       ├── Color.kt                  # Color definitions
│       │   │   │       ├── Theme.kt                  # Theme configuration
│       │   │   │       └── Type.kt                   # Typography
│       │   │   ├── viewmodels/                       # Business logic
│       │   │   │   └── GameViewModel.kt              # Game state management
│       │   │   └── di/                               # Dependency injection
│       │   │       └── GameModule.kt                 # Hilt modules
│       │   └── res/                                  # Android resources
│       │       ├── values/
│       │       │   ├── strings.xml                   # String resources
│       │       │   └── themes.xml                    # XML themes
│       │       └── xml/
│       │           ├── backup_rules.xml              # Backup configuration
│       │           └── data_extraction_rules.xml     # Data extraction rules
│       └── test/                                     # Unit tests
│           └── java/com/arman/presidentcardgame/
│               ├── models/
│               │   └── ComboTest.kt                  # Combo validation tests
│               └── rules/
│                   └── ClassicRuleSetTest.kt         # Rule engine tests
├── gradle/
│   └── libs.versions.toml        # Version catalog
├── build.gradle.kts              # Project-level configuration
├── gradle.properties             # Gradle properties
├── settings.gradle.kts           # Project settings
└── README.md                     # This file
```

## Tech Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Architecture**: MVVM with unidirectional data flow
- **Dependency Injection**: Hilt
- **Serialization**: kotlinx.serialization
- **Build System**: Gradle with Kotlin DSL
- **Testing**: JUnit5 + Robolectric

## Features Implemented

### Core Game Models
- ✅ Card models (Rank, Suit, Card, Joker)
- ✅ Combo validation (single, pair, triple, quad, runs)
- ✅ Player state management (hand, titles, scoring)
- ✅ Game state with phases (dealing, trading, playing, round over)
- ✅ Configurable rules (runs, burns, jokers, points mode)

### Game Rules Engine
- ✅ Strategy pattern with RuleSet interface
- ✅ Classic President rules implementation
- ✅ Play validation (combo types, beating logic)
- ✅ Special rules (burns, no-passing)
- ✅ Player title system (President → Scum)

### User Interface
- ✅ Material Design 3 with custom card game theme
- ✅ Navigation between Home, Game, and Settings screens
- ✅ Game table with player hands and center pile
- ✅ Card visualization with suit symbols and colors
- ✅ Settings screen for rule configuration

### Testing
- ✅ Unit tests for game rules validation
- ✅ Combo creation and validation tests
- ✅ JUnit5 setup with parameterized tests

## Getting Started

### Prerequisites

1. **Android Studio** (latest stable version)
   - Download from https://developer.android.com/studio
   - Ensure you have the Android SDK installed

2. **Java Development Kit (JDK) 11 or higher**
   - Android Studio includes a JDK, or install from https://adoptium.net/

### Running in Android Studio

1. **Open the Project**
   ```bash
   # Clone or navigate to the project directory
   cd "C:\Users\arman\OneDrive\Documents\Arman\Z-Projects\Fullstack\president-card-game"
   ```

2. **Launch Android Studio**
   - Open Android Studio
   - Select "Open an Existing Project"
   - Navigate to the `president-card-game` folder
   - Click "OK"

3. **Sync Project**
   - Android Studio will automatically sync Gradle dependencies
   - Wait for the sync to complete (watch the progress bar)

4. **Run the App**
   - Connect an Android device via USB (with Developer Options enabled)
   - OR use the Android Emulator:
     - Tools → AVD Manager → Create Virtual Device
     - Choose a device (e.g., Pixel 6) with API level 24+
   - Click the green "Run" button or press Shift+F10
   - Select your device/emulator when prompted

### Editing in VS Code

You can use VS Code for editing Kotlin files while using Android Studio for building and running:

1. **Install VS Code Extensions**
   ```bash
   # Open VS Code and install these extensions:
   # - Kotlin Language Support
   # - Android iOS Emulator
   # - GitLens (for Git integration)
   ```

2. **Open Project in VS Code**
   ```bash
   cd "C:\Users\arman\OneDrive\Documents\Arman\Z-Projects\Fullstack\president-card-game"
   code .
   ```

3. **Configure VS Code Settings**
   - Create `.vscode/settings.json`:
   ```json
   {
     "kotlin.languageServer.enabled": true,
     "files.associations": {
       "*.kt": "kotlin"
     }
   }
   ```

4. **Workflow**
   - Edit Kotlin files in VS Code
   - Build and run in Android Studio
   - Use Android Studio for debugging and device management

### Building from Command Line

1. **Build the Project**
   ```bash
   # Navigate to project root
   cd "C:\Users\arman\OneDrive\Documents\Arman\Z-Projects\Fullstack\president-card-game"
   
   # Build debug APK
   .\gradlew assembleDebug
   
   # Build release APK
   .\gradlew assembleRelease
   ```

2. **Run Tests**
   ```bash
   # Run unit tests
   .\gradlew testDebugUnitTest
   
   # Run with coverage
   .\gradlew testDebugUnitTestCoverage
   ```

3. **Install to Device**
   ```bash
   # Install debug build
   .\gradlew installDebug
   
   # Install and run
   .\gradlew installDebug
   adb shell am start -n com.arman.presidentcardgame/.MainActivity
   ```

## Game Rules

### Classic President Rules
- **Objective**: Be the first to get rid of all your cards
- **Card Order**: 3 (lowest) → 4 → 5 → 6 → 7 → 8 → 9 → 10 → J → Q → K → A → 2 (highest)
- **Combos**: Single cards, pairs, triples, quads
- **Passing**: Players can pass if they can't or don't want to play
- **Titles**: First to finish = President, last = Scum

### Advanced Rules (Configurable)
- **Runs**: Consecutive sequences (5,6,7,8)
- **Burns**: Four of a kind clears the pile
- **Jokers**: Wild cards that can represent any rank
- **Points Mode**: Play multiple rounds, accumulate points

## Development Notes

### Adding New Features

1. **New Game Rules**
   - Extend `RuleSet` interface in `rules/RuleSet.kt`
   - Implement in a new class (e.g., `ModernRuleSet`)
   - Update `GameModule` to provide the new rule set

2. **New Screens**
   - Create new composable in `ui/screens/`
   - Add route to `Screen` sealed class
   - Update navigation in `PresidentCardGameApp.kt`

3. **New Models**
   - Add data classes in `models/` package
   - Ensure serialization annotations for state persistence
   - Update related ViewModels and UI components

### Testing Strategy

- **Unit Tests**: Business logic, game rules, model validation
- **Integration Tests**: ViewModel and repository interactions
- **UI Tests**: Compose UI components and user flows
- **Manual Testing**: Device testing for gestures and performance

## Troubleshooting

### Common Issues

1. **Gradle Sync Failures**
   - Check internet connection
   - Invalidate caches: File → Invalidate Caches and Restart
   - Update Android Gradle Plugin in `build.gradle.kts`

2. **Compilation Errors**
   - Ensure JDK 11+ is configured
   - Check Kotlin version compatibility
   - Clean and rebuild: Build → Clean Project → Rebuild Project

3. **Emulator Issues**
   - Increase emulator RAM in AVD Manager
   - Enable hardware acceleration (Intel HAXM/AMD-V)
   - Try different API levels

4. **VS Code Kotlin Support**
   - Install Kotlin extension
   - Restart VS Code after installation
   - Check that Java is in PATH

### Performance Tips

- Use Android Studio for debugging and profiling
- Test on physical devices for real performance
- Monitor memory usage in game state management
- Optimize Compose recomposition with `remember` and `derivedStateOf`

## Next Steps

### Immediate Enhancements
1. **Card Selection UI**: Allow players to select multiple cards for combos
2. **Bot AI**: Implement simple AI for computer players
3. **Animations**: Add card dealing and playing animations
4. **Sound Effects**: Card sounds and game audio

### Future Features
1. **Online Multiplayer**: Firebase Firestore or WebSocket integration
2. **Tournaments**: Multi-round tournament mode
3. **Statistics**: Game history and player statistics
4. **Themes**: Multiple visual themes and card designs
5. **Accessibility**: Screen reader support and high contrast mode

## License

This project is for educational and demonstration purposes. The President card game rules are in the public domain.