# ByteConverter

ByteConverter is a high-performance, offline-first image format conversion utility for Android. Built using modern Android development practices, Jetpack Compose, and Kotlin, it enables developers and users to process, resize, and compress images entirely on-device, ensuring complete privacy and fast processing times.

## Overview

ByteConverter provides a sophisticated local image processing engine wrapped in an elegant, dark-mode user interface. Unlike web-based conversion tools, ByteConverter performs all image processing locally within the application sandbox. No images or metadata are ever transmitted to external servers.

## Key Features

### Local Image Processing
* **Multi-Format Support**: Seamlessly convert images between JPEG, PNG, and WEBP formats.
* **Granular Quality Control**: Precise compression parameters (0-100%) to balance file size and visual fidelity.
* **Resolution Control**: Keep the original resolution or perform custom height/width scaling.

### Advanced Privacy Controls
* **Privacy Shield**: Automatically strip sensitive EXIF metadata, including GPS location coordinates, camera models, capture times, and device hardware specifications before saving files.
* **Local Sandbox Storage**: Saved files are registered directly to local system media stores or application cache paths under user authorization.

### Automated Presets and Profiles
* **Web Optimizer**: Configured for ultra compression (75% quality, WEBP) to optimize web loading times.
* **Lossless Archival**: Maximum quality (100% quality, PNG) preserving complete source detail and metadata.
* **Social Media Pro**: High quality (95% quality, JPEG) with automatic width and height optimization to 1200px.
* **Ultra Compact**: High-efficiency space saver (50% quality, WEBP) optimized to 800px.

### On-Device Database and Analytics
* **Persistent History**: Track completed, failed, and pending conversion tasks using an on-device SQLite database powered by Room.
* **Real-Time Analytics**: View dynamic compression metrics, including total storage space saved, total processed jobs, success rate, and active job logs.

### Camera Integration
* **Instant Capture**: Capture images directly inside the app using the Android Camera Intent API and automatically enqueue them into the conversion interface without manual file-browser imports.

### Premium Design System
* **Cosmic Slate Theme**: A custom dark visual palette featuring subtle dark-grey gradients, clean color accents, and a fluid layout designed to minimize eye strain.
* **Modern Navigation**: An immersive tabbed navigation system utilizing custom elevated navigation docks paired with a responsive off-canvas side drawer (Modal Navigation Drawer) for statistics and profile switching.
* **Interactive Animations**: Fully-realized touch states, smooth list transition effects, and a custom logo animation on the splash screen.

## Technical Architecture

* **UI Framework**: Jetpack Compose with Material Design 3 (M3).
* **Architecture Pattern**: MVVM (Model-View-ViewModel) paired with the Repository Pattern.
* **Concurrency Engine**: Kotlin Coroutines and Flow for non-blocking asynchronous database operations and disk writes.
* **Data Persistence**: Room Database for history log caching and fast local state queries.
* **Image Scaling**: High-quality downsampling using native Bitmap scaling algorithms.

## Getting Started

### Development Requirements
* Android Studio Jellyfish (or newer)
* Android SDK 34 (Target SDK)
* Minimum SDK 26 (Android 8.0)
* Gradle 8.2+

### Project Structure
* `/app/src/main/java/com/example/data`: Storage models, Room database configurations, and repository definitions.
* `/app/src/main/java/com/example/ui`: Jetpack Compose UI screens, composable widgets, and theme configurations.
* `/app/src/main/java/com/example/util`: Bitmap utility and image scaling/compression implementations.

### Building from Source
To build the debug APK directly, use the Gradle wrapper command:
```bash
gradle assembleDebug
```

To run unit and local JVM integration tests:
```bash
gradle :app:testDebugUnitTest
```
