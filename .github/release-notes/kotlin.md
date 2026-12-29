## Installation

### Gradle (Maven Central) — via BOM

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    // Import the BOM — all module versions are managed automatically
    implementation(platform("com.smellouk.konitor:bom:{{version}}"))
    implementation("com.smellouk.konitor:engine")
    // Optional metric modules (no version needed when using BOM):
    implementation("com.smellouk.konitor:cpu-module")
    implementation("com.smellouk.konitor:fps-module")
    implementation("com.smellouk.konitor:memory-module")
    implementation("com.smellouk.konitor:network-module")
}
```

### Gradle (Maven Central) — without BOM

```kotlin
dependencies {
    implementation("com.smellouk.konitor:engine:{{version}}")
    implementation("com.smellouk.konitor:cpu-module:{{version}}")
    implementation("com.smellouk.konitor:fps-module:{{version}}")
    implementation("com.smellouk.konitor:memory-module:{{version}}")
    implementation("com.smellouk.konitor:network-module:{{version}}")
}
```

### CocoaPods (iOS via XCFramework)

```ruby
pod 'Konitor', '~> {{version}}'
```

Then run `pod install`.

### Direct XCFramework download

[Konitor.xcframework.zip](https://github.com/smellouk/konitor/releases/download/v{{version}}/Konitor.xcframework.zip)
