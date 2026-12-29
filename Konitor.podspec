Pod::Spec.new do |s|
  s.name = 'Konitor'
  s.version      = '1.0.0' # x-release-please-version
  s.summary      = 'Kotlin Multiplatform performance monitoring library'
  s.description  = <<-DESC
    Konitor is a small Kotlin Multiplatform library that provides
    performance monitoring (CPU, FPS, memory, network) for your app.
  DESC
  s.homepage     = 'https://github.com/smellouk/konitor'
  s.license      = { :type => 'Apache-2.0', :file => 'LICENSE.txt' }
  s.author       = { 'Sidali Mellouk' => 's.mellouk@live.com' }
  s.platform     = :ios, '14.0'
  s.source       = {
    :http => "https://github.com/smellouk/konitor/releases/download/v#{s.version}/Konitor.xcframework.zip"
  }
  s.vendored_frameworks = 'Konitor.xcframework'

  # The XCFramework ships arm64 slices only.
  s.pod_target_xcconfig  = { 'EXCLUDED_ARCHS[sdk=iphonesimulator*]' => 'x86_64' }
  s.user_target_xcconfig = { 'EXCLUDED_ARCHS[sdk=iphonesimulator*]' => 'x86_64' }
end
