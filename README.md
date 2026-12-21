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

1. Copy `retro.apk` to the phone (USB, or send it to yourself).
2. Open it in the phone's file manager and allow the install.
3. Open **Retro**, press every key, run both tests, then choose **Share report**
   or **Copy report**. Use Back twice to exit.

These steps have not been tried on a real handset yet.

## Signing

CI signs with the key held in the repository secrets `RETRO_KEYSTORE_BASE64` and
`RETRO_KEYSTORE_PASSWORD`, so a newer build installs over an older one. It is a
test key, not a release key.
