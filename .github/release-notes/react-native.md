## Installation

### npm

```bash
npm install react-native-konitor@{{version}}
```

or with yarn:

```bash
yarn add react-native-konitor@{{version}}
```

### iOS (CocoaPods)

Run `pod install` from your `ios/` directory after installing the package. The native Konitor framework is part of the package.

### Android

The native Android bridge is bundled with the package via the React Native autolinking mechanism — no manual `MainApplication.kt` changes required. The Konitor libraries come from Maven Central.

### React Native New Architecture (TurboModule)

`react-native-konitor` requires React Native >= 0.73 with the New Architecture enabled. See the package README for the imperative API (`Konitor.start/stop/on`) and the hooks API (`useCpu`, `useFps`, `useMemory`, `useNetwork`).
