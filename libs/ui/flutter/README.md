# konitor_flutter

Performance monitoring for Flutter on Android and iOS: CPU, FPS, memory, network, crashes, jank, GC, thermal state, and GPU, with an optional on-screen overlay. It is the Flutter bridge of [Konitor](https://github.com/smellouk/konitor).

## Requirements

- Flutter 3.16 or later
- Android: `minSdk` 21
- iOS: 14.0

## Install

```bash
flutter pub add konitor_flutter
```

On Android the Konitor libraries come from Maven Central, which Flutter projects already use. On iOS, `pod install` downloads the native framework.

## Use

```dart
import 'package:flutter/foundation.dart';
import 'package:konitor_flutter/konitor_flutter.dart';

// Every available module starts, except those set to false.
await Konitor.start(const KonitorConfig(gpu: false));

final subscription = Konitor.cpuStream.listen(
  (info) => debugPrint('CPU: ${info.totalUseRatio}'),
);
await subscription.cancel();

if (kDebugMode) await Konitor.showOverlay();

await Konitor.stop();
```

| Streams | Platforms |
|---|---|
| `cpuStream`, `fpsStream`, `memoryStream`, `networkStream`, `issuesStream`, `userEventStream` | Android, iOS |
| `jankStream`, `gcStream`, `thermalStream`, `gpuStream` | Android |

On iOS the Android streams can be listened to, but they stay silent.

The overlay is only part of debug builds on Android.

## License

Apache License 2.0
