# Bayun extension for Mihon

A [Mihon](https://mihon.app) extension for reading comics from a [Bayun](https://github.com/getbayun/bayun) server.

> **Status: early.** The extension works, but the server has no release yet, so for now you have to build it yourself.

You can browse, search and read comics from your own server. You need Mihon 0.20.1 or later.

## Install

[![Add to Mihon](store/add-to-mihon.svg)](https://getbayun.com/mihon/)

1. Open the page above on your device and tap **Add to Mihon**. You can also add `https://getbayun.com/mihon/index.json` by hand, in the settings of Mihon under extension stores.
2. Install Bayun from the list of extensions.

Mihon then also finds new versions.

## Connect

1. In the Bayun app, open **Settings**, then **Connect a device**, and create a link. If it asks who will use the device, choose one person, not everyone. You can also run `bayun admin pair <login> <address>` on the server, with the address that your phone uses. The link works once, within 10 minutes.
2. Open the settings of the Bayun extension in Mihon, choose **Connect to a server** and paste the link.
3. Open Bayun in the list of sources.

The extension never asks for your password. One extension connects to one server. Removing the extension doesn't disconnect the device, because Mihon keeps the connection. To disconnect it, delete the device on the server.

## What to know

Mihon doesn't tell extensions what you have read, so reading in Mihon doesn't change the progress and history on the server. The [Bayun app](https://github.com/getbayun/bayun#the-app) saves both. The decisions are in [ADR-0012](https://github.com/getbayun/adr/blob/main/decisions/0012-device-tokens.md), [ADR-0014](https://github.com/getbayun/adr/blob/main/decisions/0014-mihon-first-client.md), [ADR-0078](https://github.com/getbayun/adr/blob/main/decisions/0078-mihon-extension.md) and [ADR-0079](https://github.com/getbayun/adr/blob/main/decisions/0079-publishing-the-mihon-extension.md).

## Build

You need JDK 21 and the Android SDK, with its folder in `ANDROID_HOME`.

```sh
./gradlew assembleDebug    # build/outputs/apk/debug
./gradlew check            # tests, formatting, detekt and Android Lint
./gradlew spotlessApply    # fixes the formatting
```

CI treats warnings as errors. The repository uses the SHA-256 object format, so you need Git 2.29 or later.

## Release

1. Raise `versionCode` and `versionName` in `build.gradle.kts` in a PR.
2. After the merge, push a tag with the same version: `git tag v0.1.0 && git push origin v0.1.0`.
3. Approve the `Sign` job. It signs the package and prepares a draft of the release.
4. Check the draft and publish it. From then on, Mihon finds the new version.

A published release can't be changed. The list that Mihon reads comes from [store/extensions.py](store/extensions.py).

## Contributing

The [contributing guide](https://github.com/getbayun/bayun/blob/main/CONTRIBUTING.md) of the main repository applies here, including the clean room rules. Please don't use code from other extensions for library servers.

## License

[MPL-2.0](LICENSE). The name Bayun and the icon in `src/main/res` aren't covered by it.
