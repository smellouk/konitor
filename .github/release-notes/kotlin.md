## Installation

### Gradle (Maven Central) — via BOM

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    // Import the BOM — all module versions are managed automatically
    implementation(platform("io.github.smellouk.konitor:bom:{{version}}"))
    implementation("io.github.smellouk.konitor:engine")
    // Optional metric modules (no version needed when using BOM):
    implementation("io.github.smellouk.konitor:cpu-module")
    implementation("io.github.smellouk.konitor:fps-module")
    implementation("io.github.smellouk.konitor:memory-module")
    implementation("io.github.smellouk.konitor:network-module")
}
```

### Gradle (Maven Central) — without BOM

```kotlin
dependencies {
    implementation("io.github.smellouk.konitor:engine:{{version}}")
    implementation("io.github.smellouk.konitor:cpu-module:{{version}}")
    implementation("io.github.smellouk.konitor:fps-module:{{version}}")
    implementation("io.github.smellouk.konitor:memory-module:{{version}}")
    implementation("io.github.smellouk.konitor:network-module:{{version}}")
}
```

### Swift Package Manager (iOS 14 or later)

In Xcode, choose File > Add Package Dependencies and enter `https://github.com/smellouk/konitor`, or add it to `Package.swift`:

```swift
.package(url: "https://github.com/smellouk/konitor", from: "{{version}}")
```

The package becomes available a few minutes after the release, when the framework has been built.

### Direct XCFramework download

[Konitor.xcframework.zip](https://github.com/smellouk/konitor/releases/download/konitor-v{{version}}/Konitor.xcframework.zip)
