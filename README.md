# Bayun extension for Mihon

A [Mihon](https://mihon.app) extension for reading comics from a [Bayun](https://github.com/getbayun/bayun) server.

> **Status: being built.** There is nothing to install yet. The steps are in the [roadmap](https://github.com/orgs/getbayun/projects/1).

## Plan

- Browse, search and read comics from your own server, in Mihon 0.20.1 or later.
- Connect by pasting one link. The extension never asks for your password.

Mihon doesn't tell extensions what you have read, so reading in Mihon doesn't change the progress and history on the server. The decisions are in [ADR-0012](https://github.com/getbayun/adr/blob/main/decisions/0012-device-tokens.md), [ADR-0014](https://github.com/getbayun/adr/blob/main/decisions/0014-mihon-first-client.md) and [ADR-0078](https://github.com/getbayun/adr/blob/main/decisions/0078-mihon-extension.md).

## Build

You need JDK 21 and the Android SDK, with its folder in `ANDROID_HOME`.

```sh
./gradlew assembleDebug    # build/outputs/apk/debug
./gradlew check            # tests, formatting, detekt and Android Lint
./gradlew spotlessApply    # fixes the formatting
```

CI treats warnings as errors. The repository uses the SHA-256 object format, so you need Git 2.29 or later.

## Contributing

The [contributing guide](https://github.com/getbayun/bayun/blob/main/CONTRIBUTING.md) of the main repository applies here, including the clean room rules. Please don't use code from other extensions for library servers.

## License

[MPL-2.0](LICENSE). The name Bayun and the icon in `src/main/res` aren't covered by it.
