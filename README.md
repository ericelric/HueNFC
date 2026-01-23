
<div align="center" dir="auto">
   <a href="https://github.com/ericelric/HueNFC/" rel="nofollow"><img width="150" alt="logo" src="https://github.com/user-attachments/assets/cf5d6579-2977-4c05-9728-7a9061bcb38e"></a><br>
</div>

# HueNFC

HueNFC is a lightweight Android app that lets you control your Philips Hue smart home system using NFC tags.  
Tap your phone on a configured tag to trigger lights, devices, or batch actions—even when the app is closed.

### Screenshots
![HueNFC (1)](https://github.com/user-attachments/assets/9b1ac592-f025-490c-966d-53a873baf7d7)

## Features

- **Hue Bridge Configuration** – Configure your Hue Bridge IP and API key.
- **Device Discovery** – Fetch available lights and devices directly from the Hue Bridge.
- **NFC Tag Formatting** – Write NDEF-compatible tags with a custom MIME type and Android Application Record (AAR) so the app opens automatically.
- **Tag Mapping** – Map NFC tags to specific Hue devices or actions.
- **Instant Triggering** – Scan a tag to toggle a light or trigger the assigned action.
- **Background Triggering** – Actions are triggered even when the app is closed or not running in the foreground.
- **Batch Actions** – Built-in *Power off all* action to shut down all connected devices.
- **Auto-Close Mode** – Optionally close the app automatically after triggering an action.
- **Local Persistence** – Bridge settings and tag mappings are stored locally on the device.

<br/> 

## Prerequisites

- A **Philips Hue Bridge** and at least one Hue-compatible light.
- An **NFC-enabled Android device** running Android 8.0 (Oreo) or higher.
- **NDEF-compatible NFC tags** (e.g., NTAG213, NTAG215, NTAG216).
- A **Philips Hue API key (username)**.  
  See the official guide: https://developers.meethue.com/develop/get-started-2/

<br/> 

## Getting Started

#### 1. Configure the Hue Bridge

1. Open the app and go to **Bridge Settings**.
2. Enter your **Hue Bridge IP address** and **API key (username)**.
3. (Optional) Enable **Auto-close app** to close the app after triggering a tag.
4. Tap **Fetch Devices from Bridge** to verify the connection.

#### 2. Format an NFC Tag

1. Go to the **Tags** tab.
2. Tap **Start Formatting**.
3. Hold an NFC tag to your device.  
   The app writes a custom MIME record (`application/com.ericmewes.huenfc`) and an AAR so the app launches automatically when scanned.


#### 3. Create a Tag Mapping

1. Scan a formatted tag to display its Tag ID.
2. Select a device, enter a manual device ID, or choose **Power off all devices**.
3. Save the mapping. It will appear under **Saved Mappings**.

#### 4. Trigger Your Lights

1. With the app closed or in the background, scan a mapped NFC tag.
2. The app launches automatically and triggers the assigned action.

<br/>

## Technical Details

HueNFC uses Android’s NFC framework and intent system to trigger Philips Hue actions directly from physical NFC tags.

### NFC Tag Format

When formatting a tag, the app writes two records:

- **Custom MIME Record**  
  `application/com.ericmewes.huenfc`  
  Used to identify tags intended for HueNFC.

- **Android Application Record (AAR)**  
  Ensures the HueNFC app is launched automatically when the tag is scanned, even if the app is not running.

### Intent Handling & Background Triggering

HueNFC registers intent filters for NFC discovery:

- `NDEF_DISCOVERED` for custom MIME records
- `TAG_DISCOVERED` as a fallback

When a tag is scanned:

1. Android launches HueNFC via the AAR or intent filter.
2. The app extracts the Tag ID from the NFC intent.
3. The Tag ID is matched against stored mappings.
4. The mapped Hue device or action is triggered via the Hue Bridge REST API.

This works **even when the app is closed or not running in the foreground**, because Android starts the app via the NFC intent.

### Philips Hue Integration

HueNFC communicates directly with the Hue Bridge using the local REST API:

- Device discovery via `/api/<username>/lights`
- State updates via `PUT /api/<username>/lights/{id}/state`

This allows offline, low-latency control without cloud dependencies.

### Data Persistence

Tag mappings and bridge configuration are stored locally using Android persistent storage.  
No cloud services or external servers are required.

### Architecture Overview

- **UI Layer**: Jetpack Compose + Material 3
- **Domain Layer**: Tag-to-device mapping logic
- **Data Layer**: Local storage + Hue REST API client
- **Async**: Kotlin Coroutines for network and I/O operations

<br/>

## Security Notes

- The Hue API key is stored locally on the device.
- Communication happens over the local network to the Hue Bridge.
- No analytics or external telemetry is included.

<br/> 

---

This project is licensed under the MIT License.  
See the [LICENSE](LICENSE) file for details.
