# retro

A small Android test app to sideload onto the Commodore Callback 8020, which runs
Sailfish OS and runs Android apps through its AppSupport layer.

It reports what could not be confirmed from public sources:

- Android API level, CPU type, screen size and density
- what each hardware key sends (key code and scan code)
- whether a Play Services or Play Store package is present (microG uses the same name)
- whether an app can make an HTTPS request and open a web page
- how T9 text entry behaves

No third-party libraries and no Google Play dependencies.

## Get the APK

GitHub Actions builds it on every push. To download the latest build of `main`:

```sh
gh run download "$(gh run list -R jstanbri/retro -w build -b main -s success -L 1 --json databaseId -q '.[0].databaseId')" -R jstanbri/retro -n retro-apk
```

## Sideload

1. On the phone, turn on **Settings → System → Untrusted software → Allow
   untrusted software**. Without it the install is refused.
2. Copy `retro.apk` to the phone (USB or SD card) and open it in the file manager.
3. Open **Retro**, press every key, run both tests, then choose **Share report**
   or **Copy report**. Use Back twice to exit.

## Measured on a Callback 8020

From Retro 0.1.0 on a real handset, 21 December 2026:

| | |
|---|---|
| Android (AppSupport) | 15, API 35 |
| ABI | arm64-v8a only |
| Screen | 480x640 px, 240 dpi (320x427 dp) |
| Reported input | qwerty keyboard, d-pad, touchscreen |
| microG | Play Services package 0.3.17.252432, Play Store package 0.3.17.40226 |
| HTTPS request | HTTP 200 |

| Key | Key code | Scan code |
|---|---|---|
| Up | `DPAD_UP` (19) | 103 |
| Down | `DPAD_DOWN` (20) | 108 |
| Centre | `DPAD_CENTER` (23) | 353 |

**Open web page** showed `https://example.com/` with no issues (0.1.0). From
0.1.1 the app uses `https://purposebridge.zapto.org/`.

Not yet tested: left, right, number and soft keys, and T9 entry.

## Signing

CI signs with the key held in the repository secrets `RETRO_KEYSTORE_BASE64` and
`RETRO_KEYSTORE_PASSWORD`, so a newer build installs over an older one. It is a
test key, not a release key.

## Licence

[MIT](LICENSE)
