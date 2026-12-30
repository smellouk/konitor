# Changelog

## 1.0.0 (2026-12-30)


### Features

* **build:** publish as io.github.smellouk.konitor and ship ios through swiftpm ([96e18ce](https://github.com/smellouk/konitor/commit/96e18ced46f70bfc38fb8e781ac6b000a52f21fe))
* **phase27:** run the metrics notification independently of the service ([a54951d](https://github.com/smellouk/konitor/commit/a54951dda91b965bde8dcfcf86aeabd5abfad27a))
* **ui:** add appleMain KonitorNotificationManager with UNUserNotificationCenter wiring ([c6d963c](https://github.com/smellouk/konitor/commit/c6d963cce1fd93302b366638c93d119f8ae12dd9))
* **ui:** add debug overlay for tvos ([0982a63](https://github.com/smellouk/konitor/commit/0982a63fafd786db084e954d982b6f444fe77930))
* **ui:** add NotificationContentBuilder with all three tab content builders ([8b2f2ef](https://github.com/smellouk/konitor/commit/8b2f2ef056e247c9d14c1ccf1a5df4c295ac8b0a))
* **ui:** add NotificationsSection composable to SettingsTab ([2e3bcc9](https://github.com/smellouk/konitor/commit/2e3bcc90c57bd621a09bd8b332449254d8b5bcc0))
* **ui:** add NotificationTab enum and extend KonitorUiSettings ([1c7add4](https://github.com/smellouk/konitor/commit/1c7add4413baa09d25be73880596421df4ffa1b0))
* **ui:** declare POST_NOTIFICATIONS permission in AndroidManifest.xml ([8c0cc13](https://github.com/smellouk/konitor/commit/8c0cc1307c412e445e3d90dd8e5390e61945ef2b))
* **ui:** implement KonitorNotificationManager for Android ([8e4e3c3](https://github.com/smellouk/konitor/commit/8e4e3c3f36af473cfbebf524456733baf4d437b1))
* **ui:** make the flutter plugin installable from pub.dev ([cea6ea9](https://github.com/smellouk/konitor/commit/cea6ea9d04c2934889da044c41d4be609e3e0fed))
* **ui:** make the react native package installable from npm ([16486c6](https://github.com/smellouk/konitor/commit/16486c6acd7ab076d4347e7a26ebcc6e44babbfa))
* **ui:** persist notificationEnabled and notificationTab in SettingsRepository ([e8fd901](https://github.com/smellouk/konitor/commit/e8fd901f85a83d8d104b271310fd8eec23638d09))
* **ui:** wire KonitorNotificationManager into AndroidOverlayManager show/hide (D-11/D-23) ([7b090de](https://github.com/smellouk/konitor/commit/7b090de7b419057fefdb3f72449f51cbe24c14d5))
* **ui:** wire KonitorNotificationManager into appleMain KonitorUi attach/detach ([492bcec](https://github.com/smellouk/konitor/commit/492bcecc845ccd4b7ea8d9ace6e9f16d88233772))


### Bug Fixes

* **api:** reset performance state on re-initialize and add EventDriven marker ([f5fb1eb](https://github.com/smellouk/konitor/commit/f5fb1eb60bf0fa5edfe57d043ba52c81b0a8cc64))
* **api:** send correct values from the sentry and opentelemetry integrations ([9717364](https://github.com/smellouk/konitor/commit/97173643b76f80f586609c6848ad1a6031a21e2b))
* **build:** compile the react native bridge for wasm ([fe00a78](https://github.com/smellouk/konitor/commit/fe00a78631691aa0304205e5b9b95f8d9cebdf77))
* **build:** log task times with the configuration cache on ([49d3192](https://github.com/smellouk/konitor/commit/49d3192ed7f5b8372583fc6e951cbcc0076a3a04))
* **build:** publish every module under its own maven coordinates ([46b819d](https://github.com/smellouk/konitor/commit/46b819db396b453f83751a766bfcbf1436284d97))
* **cpu:** log read failures and skip invalid delta baselines ([7e399c4](https://github.com/smellouk/konitor/commit/7e399c443c446ec81be228defd4d41d2174ea8c8))
* **engine:** drop stale listeners and stop modules on uninstall and clear ([bce6267](https://github.com/smellouk/konitor/commit/bce6267f57aa0072bb2434e9846b43c3bbf85493))
* **fps:** keep one frame counter per source so listeners are not stolen ([8c00ea9](https://github.com/smellouk/konitor/commit/8c00ea9b46c5c3470473d8c922f62edd0a1073a6))
* **issues:** call Crashlytics by its Objective-C name on ios ([bffed08](https://github.com/smellouk/konitor/commit/bffed0895a8f369a26a58be31832d6d6279ba690))
* **issues:** exclude background time from slow start reports ([1efaf59](https://github.com/smellouk/konitor/commit/1efaf5939afa778cebd494b5d29fa84b7eedea5a))
* **issues:** make detectors idempotent and stop the anr busy loop ([27517bb](https://github.com/smellouk/konitor/commit/27517bb2d5ada194a92a16d9cdf4fd652ce62000))
* **issues:** share the apple fps timer and crash handler between engines ([b605944](https://github.com/smellouk/konitor/commit/b60594446c26bb8bd4b6aa3aa2b80baabf767f73))
* **jank:** track windows once and release them on clean ([18e7197](https://github.com/smellouk/konitor/commit/18e7197aab2f3327dc0aea703541482c578548e7))
* **thermal:** bind only the thermal functions in cinterop ([cdcd59c](https://github.com/smellouk/konitor/commit/cdcd59c01a32653da15da606fd2b9f1bc4bdcc72))
* **ui:** do not crash the app when saving overlay settings fails ([d185501](https://github.com/smellouk/konitor/commit/d185501e2d42def0fd4fe26b7ebe27768fdc6089))
* **ui:** make react native error handling idempotent ([99e7bcb](https://github.com/smellouk/konitor/commit/99e7bcb94d76d8774dcae3e3985b82a4659849e7))
* **ui:** make the overlay tvos targets opt-in ([6572282](https://github.com/smellouk/konitor/commit/6572282426fecf428e0e0a232ae645a93ed4b658))
* **ui:** show metrics in collapsed notification and remove it when the app is closed ([e693a58](https://github.com/smellouk/konitor/commit/e693a58293f82992f1eec19a1ee30274557ff527))
