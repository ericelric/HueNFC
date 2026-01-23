
<div align="center" dir="auto">
   <a href="https://github.com/ericelric/HueNFC/" rel="nofollow"><img width="150" alt="logo" src="https://github.com/user-attachments/assets/cf5d6579-2977-4c05-9728-7a9061bcb38e"></a><br>
</div>

# HueNFC

HueNFC is a lightweight Android application designed to bridge the gap between physical NFC tags and your Philips Hue smart home system. With this app, you can trigger specific lights or devices simply by tapping your phone against a configured NFC tag.

## Screenshots
![HueNFC (1)](https://github.com/user-attachments/assets/9b1ac592-f025-490c-966d-53a873baf7d7)

## Features

- **Bridge Configuration**: Easily set up your Philips Hue Bridge IP and API Key.
- **Device Discovery**: Fetch a complete list of available devices directly from your Hue Bridge.
- **NFC Tag Formatting**: Prepare NDEF-compatible tags with a custom MIME type and Android Application Record (AAR), ensuring the app opens automatically when the tag is scanned.
- **Tag Mapping**: Assign specific Hue lights to your physical NFC tags.
- **Instant Triggering**: Once mapped, scanning a tag instantly toggles the associated light.
- **Batch Actions**: Includes a built-in "Power off all" action to quickly shut down all connected devices.
- **Auto-Close**: Optionally configure the app to automatically close after a tag triggers an action.
- **Persistent Storage**: All your mappings and bridge settings are saved locally on your device.

## Prerequisites

- A **Philips Hue Bridge** and at least one Hue-compatible light.
- An **NFC-enabled Android device** running Android 8.0 (Oreo) or higher.
- **NDEF-compatible NFC tags** (e.g., NTAG213, NTAG215, or NTAG216).
- A **Philips Hue API Key**. For instructions on how to obtain one, refer to the [official Philips Hue Get Started guide](https://developers.meethue.com/develop/get-started-2/).

## Getting Started

### 1. Configure the Bridge
- Open the app and navigate to **Bridge Settings**.
- Enter your **Hue Bridge IP Address** and **API Key (Username)**.
- (Optional) Enable **Auto-close app** if you want the app to close itself after triggering an action from a tag.
- Tap **Fetch Devices from Bridge** to verify the connection and see your available lights.

### 2. Format a Tag
- Go back to the main screen and navigate to the **Tags** tab.
- Tap **Start Formatting**.
- Hold your NFC tag against the back of your device. This will write a custom MIME record (`application/com.ericmewes.huenfc`) and an AAR to the tag.

### 3. Create a Mapping
- After formatting (or after scanning an already formatted tag), the **Tags** tab will display the Tag ID.
- Select a device from the list, enter a manual ID, or choose the **Power off all devices** quick action to map it to that tag.
- The mapping will appear under **Saved Mappings**.

### 4. Trigger Your Lights
- With the app closed or in the background, scan your mapped NFC tag.
- The app will automatically launch (if not already open) and toggle the assigned light or trigger the batch action.

## Tech Stack

- **UI**: [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material 3.
- **Networking**: [OkHttp](https://square.github.io/okhttp/) for communication with the Hue REST API.
- **Hardware**: Android NFC Adapter (NDEF messaging).
- **Architecture**: Kotlin Coroutines and Lifecycle-aware components.

## License

This project is licensed under the MIT License - see the LICENSE file for details.
