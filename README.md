# MIDI Phone - Palm Distance Controller

An Android app that detects palm distance from the screen using the front camera and outputs values from 0-127 in real-time.

## How It Works

The app uses computer vision to estimate how far your palm is from the phone's screen:

1. **Hand Detection**: MediaPipe's hand landmark model identifies 21 key points on your hand
2. **Distance Estimation**: The app measures the "spread" between palm landmarks (wrist, index base, pinky base)
3. **Mapping**: Larger spread = hand closer to camera = higher value. The spread is linearly mapped to 0-127
4. **Calibration**: Manual calibration lets you set the min/max range for your specific setup

The 0-127 range matches MIDI CC (Control Change) values, making this suitable for controlling music software/hardware in future versions.

## How to Build and Run

### Prerequisites

- Android Studio Hedgehog (2023.1.1) or newer
- Android SDK 34
- JDK 17

### Build Steps

1. Open the project in Android Studio:
   ```bash
   cd midi_phone
   # Open Android Studio and select "Open Project"
   # Navigate to this directory
   ```

2. Wait for Gradle sync to complete

3. Connect an Android device (API 24+) or start an emulator with camera support

4. Click **Run** (or `Shift+F10`)

### Command Line Build

```bash
cd midi_phone
./gradlew assembleDebug

# APK location: app/build/outputs/apk/debug/app-debug.apk
```

## Usage

1. **Launch** the app and grant camera permission when prompted

2. **Calibrate Far Position**:
   - Hold your palm at the farthest distance you want to use
   - Tap **"Set Far (0)"** button

3. **Calibrate Near Position**:
   - Move your palm close to the screen
   - Tap **"Set Near (127)"** button

4. **Control**: Move your palm toward/away from the screen to see the value change in real-time

The status indicator at the top shows whether a hand is currently detected.

## High Level Design

```
┌─────────────────────────────────────────────────────────────┐
│                        MainActivity                          │
│  - Handles camera permission                                 │
│  - Hosts Compose UI                                          │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                        MainScreen                            │
│  - Camera preview (CameraX + PreviewView)                    │
│  - UI overlay (value display, calibration buttons)          │
│  - Coordinates detection pipeline                            │
└─────────────────────────────────────────────────────────────┘
                              │
              ┌───────────────┴───────────────┐
              ▼                               ▼
┌──────────────────────────┐    ┌──────────────────────────┐
│      HandDetector        │    │   DistanceCalculator     │
│  - MediaPipe integration │    │  - Palm spread calc      │
│  - Landmark extraction   │───▶│  - Calibration storage   │
│  - Frame processing      │    │  - 0-127 mapping         │
└──────────────────────────┘    └──────────────────────────┘
```

### Data Flow

```
Camera Frame → ImageAnalysis → HandDetector → 21 Landmarks
                                                   │
                                                   ▼
                              DistanceCalculator.calculatePalmSpread()
                                                   │
                                                   ▼
                              DistanceCalculator.spreadToMidiValue()
                                                   │
                                                   ▼
                                            UI Update (0-127)
```

## Implementation Details

### Project Structure

```
app/src/main/
├── java/com/example/midiphone/
│   ├── MainActivity.kt              # Entry point, permission handling
│   ├── ui/
│   │   ├── MainScreen.kt            # Compose UI, camera integration
│   │   └── theme/Theme.kt           # Material 3 theming
│   └── detection/
│       ├── HandDetector.kt          # MediaPipe wrapper
│       └── DistanceCalculator.kt    # Distance algorithm
├── assets/
│   └── hand_landmarker.task         # MediaPipe model (7.6MB)
└── res/                             # Resources
```

### Key Components

#### HandDetector.kt
Wraps MediaPipe's HandLandmarker API:
- Loads the `hand_landmarker.task` model from assets
- Processes bitmap frames in `IMAGE` running mode
- Returns `HandLandmarkerResult` containing landmark positions

#### DistanceCalculator.kt
Converts landmarks to MIDI values:
- Uses landmarks 0 (wrist), 5 (index MCP), 17 (pinky MCP)
- Calculates Euclidean distances between these points
- Sums distances to get "palm spread" metric
- Maps spread to 0-127 using calibrated min/max

#### MainScreen.kt
Compose UI with embedded camera:
- `AndroidView` hosts CameraX `PreviewView`
- `ImageAnalysis` use case processes frames on background thread
- State hoisting for reactive UI updates
- Overlay displays value and calibration controls

### Dependencies

| Library | Purpose |
|---------|---------|
| CameraX | Modern camera API, lifecycle-aware |
| MediaPipe Tasks Vision | Hand landmark detection |
| Jetpack Compose | Declarative UI |
| Material 3 | Design system |

### Technical Notes

- **Frame mirroring**: Front camera frames are mirrored for natural interaction
- **Backpressure**: `STRATEGY_KEEP_ONLY_LATEST` drops frames if processing is slow
- **Coordinate system**: MediaPipe returns normalized coordinates (0-1)
- **Min SDK 24**: Supports ~97% of Android devices

## Future Enhancements

- [ ] MIDI output via `android.media.midi`
- [ ] Audio synthesis with Oboe
- [ ] Persist calibration to DataStore
- [ ] iOS version (Swift + AVFoundation + MediaPipe)
- [ ] Multi-hand support
- [ ] Gesture recognition for mode switching
