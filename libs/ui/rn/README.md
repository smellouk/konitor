# react-native-konitor

Performance monitoring for React Native: CPU, FPS, memory, network, crashes, jank, GC, thermal state, and JavaScript heap, with an optional on-screen overlay. It is the React Native bridge of [Konitor](https://github.com/smellouk/konitor).

## Requirements

- React Native 0.73 or later with the New Architecture enabled
- Android: `minSdk` 24
- iOS: 14.0; the simulator needs a Mac with Apple silicon

## Install

```bash
npm install react-native-konitor
cd ios && pod install
```

On Android the Konitor libraries come from Maven Central, which React Native projects already use. On iOS the native framework is part of the package. Nothing needs to be registered by hand.

## Use

```tsx
import { Konitor, useCpu } from 'react-native-konitor';

// Every available module starts, except those set to false.
Konitor.start({ gpu: false });

const subscription = Konitor.on('cpu', info => console.log(info.totalUseRatio));
subscription.remove();

if (__DEV__) Konitor.showOverlay();

Konitor.stop();
```

In a component, the hooks start the engine themselves and return the latest reading:

```tsx
function CpuLabel() {
  const cpu = useCpu();
  return <Text>{cpu ? `${(cpu.totalUseRatio * 100).toFixed(1)}%` : 'Waiting'}</Text>;
}
```

| Events for `Konitor.on` | Hooks | Platforms |
|---|---|---|
| `cpu`, `fps`, `memory`, `network` | `useCpu`, `useFps`, `useMemory`, `useNetwork` | Android, iOS |
| `issue`, `jank`, `gc`, `thermal` | `useIssues`, `useJank`, `useGc`, `useThermal` | Android |
| `gpu`, `jsMemory`, `jsGc` | | Android |
| `userEvent` | | Android, iOS |

`useKonitor` starts the engine and returns several metrics at once.

The overlay is only part of debug builds on Android.

## License

Apache License 2.0
