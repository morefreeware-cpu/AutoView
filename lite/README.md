# AutoView Lite — experimental Fermata build

This is a build configuration for [Fermata](https://github.com/AndreyPavlenko/Fermata), not an independent video player. It uses the pinned upstream revision aaf0ac563810233a7535be36166bda049bd7756f (Fermata 3.0.0), licensed GPL-3.0-or-later. The workflow preserves upstream source, notices and license and packages the exact source snapshot alongside the APKs.

## Changes
- Build for ARM64 only.
- Disable upstream optional Piper, Parakeet, SMB and Vulkan modules using the documented Gradle flag. These remove optional speech, network-share and GPU AI components; they do not change video resolution, decoding or Android Auto access.
- Build the main app and its upstream companion only, without mirror apps.
- Keep upstream package names and Android Auto behavior unchanged.
- Use an ephemeral test signing key shared by both APKs; this is not a production release and cannot update an existing installation signed with another key. Do not uninstall a working app or erase its data just to install this build.
- Preserve Android Auto driving restrictions. Use video only while safely parked.

## Limitations
This is a reduced-feature experimental build, not a proven performance fix. The Galaxy A04e must have a 64-bit Android userspace to install an arm64 APK. Fermata 3 is a new application relative to Fermata 2; it does not import older settings. No compatibility claim for Android Auto 18.2 or the Toyota head unit is made. No APK is available until the workflow succeeds.

The first build compiles large native dependencies and can take hours. See the Actions tab for results.
