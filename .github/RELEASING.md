# Releasing

The release workflow builds, signs, and publishes an APK to GitHub Releases.
It uses the annotation of an annotated tag as the release notes.

## One-time signing setup

Create a release keystore on your own computer, outside the repository. For
example, using the JDK's `keytool`:

```bash
keytool -genkeypair -v -keystore ~/ksp-price-companion-release.p12 \
  -storetype PKCS12 -alias ksp-price-companion -keyalg RSA -keysize 3072 \
  -validity 10000
```

Follow the prompts locally. Keep the keystore and its passwords private, and
keep a secure backup: future APK updates must use the same signing key.
Do not commit the keystore or share passwords in issues or chat.

In the GitHub repository, open **Settings → Secrets and variables → Actions**
and create these repository secrets:

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded keystore file |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Key alias, e.g. `ksp-price-companion` |
| `ANDROID_KEY_PASSWORD` | Key password (the keystore password for the PKCS12 example) |

On macOS, copy the encoded keystore without printing it to the terminal:

```bash
base64 < ~/ksp-price-companion-release.p12 | tr -d '\n' | pbcopy
```

Paste it into `ANDROID_KEYSTORE_BASE64`. The workflow keeps the keystore in the
runner's temporary directory and removes it after signing.

## Publish a release

Push the commit containing the workflow first. Then create an annotated tag
whose message is the desired changelog, and push the tag:

```bash
git tag -a v1.0.0 -m "## What's new

- Describe the changes here."
git push origin v1.0.0
```

Only final numeric tags such as `v1.0.0` are published; lightweight tags are
rejected. Version components must not have leading zeroes. For Android's
version code, the supported ranges are major 0–2099 and minor/patch 0–999;
the code is `major * 1000000 + minor * 1000 + patch + 1`.

The workflow runs unit tests and lint, builds and signs the release APK,
verifies its signature and alignment, and creates the GitHub Release from the
tag annotation. Check the Actions run and the release page after pushing. The
release is aligned but does not enable code or resource shrinking.

The release key differs from the local debug key. A debug installation must be
uninstalled before installing the release APK, which removes its local settings.
