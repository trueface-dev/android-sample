# TrueFace Android SDK Sample App

A complete, production-ready sample Android application demonstrating how to integrate the **TrueFace Liveness & Biometric Verification Android SDK** (`dev.trueface:trueface-liveness`).

## Features Demonstrated
- Launching the native camera liveness session with 3D face detection and passive anti-spoofing
- Hosted liveness verification API integration (`start`, `upload-urls`, `complete`)
- Custom parameters handling (`verificationId`, `publicKey`, `clientSecret`, `backendUrl`)
- Handling activity results and verification outcomes (`approved`, `failed`, `cancelled`)

## Requirements
- Android Studio Jellyfish or newer
- Android SDK 24+ (Android 7.0+)
- Physical Android device with a camera

## Quickstart

Add the Maven dependency to your app's `build.gradle`:

```groovy
dependencies {
    implementation 'dev.trueface:trueface-liveness:0.2.0'
}
```

Launch the `TrueFaceLivenessActivity`:

```kotlin
val intent = Intent(this, TrueFaceLivenessActivity::class.java).apply {
    putExtra(TrueFaceLivenessActivity.EXTRA_BACKEND_URL, "https://api.trueface.dev")
    putExtra(TrueFaceLivenessActivity.EXTRA_PUB_KEY, "pk_live_your_public_key")
    putExtra(TrueFaceLivenessActivity.EXTRA_VERIFICATION_ID, "ver_12345")
    putExtra(TrueFaceLivenessActivity.EXTRA_CLIENT_SECRET, "vs_secret_12345")
    putExtra(TrueFaceLivenessActivity.EXTRA_SHOW_INSTRUCTIONS, true)
}
livenessLauncher.launch(intent)
```

Handle the verification verdict in your activity callback:

```kotlin
private val livenessLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
        val status = result.data?.getStringExtra(TrueFaceLivenessActivity.RESULT_STATUS) ?: "approved"
        val decision = result.data?.getStringExtra(TrueFaceLivenessActivity.RESULT_DECISION) ?: "passed"
        // Handle successful verification...
    } else {
        // Handle failed or cancelled verification...
    }
}
```

## License
MIT License
