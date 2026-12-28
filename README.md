# KSP Price Companion

An independent Android companion that opens a KSP product's PriceDrop page in
an overlay. It is not affiliated with KSP or PriceDrop.
Price history is provided by [PriceDrop](https://pricedrop.co.il/).

## Features

- Open a product's PriceDrop history over the KSP app.
- Automatically show a floating button on detected KSP product pages.
- Minimize the button by swiping it toward the screen edge or touching and
  holding it; tap the small icon or swipe it away from the edge to expand it.
  A first-use hint explains the swipe gesture.
- Open a product by pasting, copying, or sharing a supported KSP link when
  automatic detection is unavailable.

## Screenshots

| Floating button | Price history |
|:---:|:---:|
| <img src="docs/screenshots/floating-button.png" alt="Floating price history button in KSP" width="300"> | <img src="docs/screenshots/price-history.png" alt="PriceDrop price history over a KSP product" width="300"> |

## Installation

The app requires Android 9 or newer. Automatic detection also requires the KSP
app. Download the APK from this repository's Releases page and open it on your
phone. Android may ask you to allow your browser or file manager to install
apps before you can finish installation.

### Permissions and setup

The companion shows a checklist with the current permission statuses and
shortcuts to Android settings. Return to the app after changing each setting.

1. Open KSP Price Companion and tap **Allow display over other apps**. Enable
   the permission in Android settings, then return to the companion.
2. To show the floating button automatically, tap **Open accessibility
   settings**. Find **KSP Price Companion detection** (Hebrew:
   **זיהוי מוצרים של KSP**), possibly under **Installed apps** or **Downloaded
   apps**, and enable it. Review and confirm Android's permission warning.
   Settings names and locations vary by device.
3. If Android says the accessibility setting is restricted, return to the
   companion and tap **Open app info**, then choose **⋮ → Allow restricted
   settings**. Return to accessibility settings and enable the service. Only
   allow restricted settings for apps you trust; see
   [Android's guidance](https://support.google.com/android/answer/12623953).
4. Open a product in KSP and tap **Open price history**. The app uses KSP's
   share controls to copy its link, replacing the clipboard. It checks that the
   clipboard was updated before opening PriceDrop and shows progress while
   opening. This may break when KSP changes.

Accessibility is optional but recommended for the floating button. As a
fallback, paste a product link into the companion and tap **Open link**, or
copy one and tap **Use copied link**. You can also share supported links from
another app. Supported links have the form
`https://ksp.co.il/web/item/503737` or
`https://ksp.co.il/mob/item/503737`.

Automatic detection is best-effort: it depends on what the installed KSP app
exposes to accessibility services. A catalog number is not necessarily the
product URL ID, so the app does not use it as one. Copying is the fallback.

To receive update notifications, enable them in the setup screen. With
automatic detection and notifications enabled, the app checks GitHub for a
new release at most once every three days while KSP is in use. Turning off
notifications in Android settings also stops these checks.

### Build from source

Building requires JDK 17 or newer and Android SDK Platform 35. Set
`ANDROID_HOME` or create an untracked `local.properties` with the SDK path,
then run `./gradlew :app:assembleDebug`. Transfer
`app/build/outputs/apk/debug/app-debug.apk` to your phone and open it to
install, allowing installation from that source if Android asks.

## Privacy

The accessibility service inspects content only from the KSP app to detect
product pages and operate its share controls; it does not transmit that
content. Opening the PriceDrop page sends the product ID to PriceDrop, and the
page may load its own network resources. Android's accessibility permission is
sensitive; enable it only if you want automatic detection.

Update checks contact GitHub without sending product information. GitHub
receives the normal network information needed to serve the request, such as
your IP address.

PriceDrop's [terms](https://pricedrop.co.il/terms-of-use) permit personal use
and prohibit automated scraping and bulk requests. This app opens its normal
product page only after a user action, without background PriceDrop polling.

## Support

KSP Price Companion is free and open source. If you find it useful and want to
support its development, you can leave a tip on Ko-fi — entirely optional.

[![Support me on Ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/acamol)

## License

[MIT](LICENSE)
