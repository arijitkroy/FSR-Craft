# FSRCraft

**AMD FidelityFX Super Resolution 3.1.4 and experimental 2× frame generation for Minecraft Java Edition 26.4.** FSRCraft runs on the Fabric client. Servers and other players do not need to install it.

[Releases](https://github.com/arijitkroy/FSR-Craft/releases) · [Report an issue](https://github.com/arijitkroy/FSR-Craft/issues) · [Build from source](#build-from-source) · [Contributing](#contributing)

> **0.2.6-alpha** targets Windows x64. Start with Quality and frame generation off. Check the world image and real FPS before enabling interpolation. Shader compatibility, frame pacing and latency depend on the rendering setup.

## Installation

1. Create a **Minecraft Java 26.4** instance with **Java 25**, **Fabric Loader 0.20.1 or newer** and **Fabric API for 26.4**. The build uses Fabric API 0.169.3+26.4.
2. Download **FSRCraft-26.4.jar** from the [release assets](https://github.com/arijitkroy/FSR-Craft/releases) when published. The automatic source archives are for developers.
3. Close Minecraft. Put the JAR in the instance's `mods` folder and remove older FSRCraft or FSR Ultimate JARs. Use one upscaling mod at a time.
4. Select Minecraft's **Vulkan** renderer for FSR. If you use **Prefer DXGI Present**, leave it enabled. FSRCraft follows the game's presentation setting.
5. Enter a world, press **F6**, turn **Upscaling** on, select **Quality**, and choose **Apply**. Upscaling and frame generation both start disabled.

To change the shortcut, go to **Options → Controls → Key Binds → FSRCraft → Open FSRCraft Menu**. Minecraft saves the binding in `options.txt`.

### Rendering support

| Renderer and presentation | World scaling | Frame generation |
| --- | --- | --- |
| Vulkan with Vulkan swapchain | FSR 3.1.4 | Experimental 2× |
| Vulkan with D3D12/DXGI presentation | FSR 3.1.4 | Experimental 2× |
| OpenGL | Bilinear scaling only | Unavailable |

DXGI presents the finished image. The world and FSR compute passes still run on Vulkan. FSR availability depends on successful native initialization and a compatible graphics device and driver. If the FSR path is unavailable, spatial scaling can use bilinear filtering. A [detected upscaler conflict](#upscaler-conflicts) disables that fallback too.

## Choosing settings

The scale is a percentage of **each axis** of the output image. For example, Performance at 2560 × 1440 renders a 1280 × 720 world, or one quarter of the output pixel count. The HUD remains at output resolution.

| Mode | Render scale | When to use it |
| --- | --- | --- |
| Auto | Based on output height | Pick a starting preset automatically |
| Native AA | 100% | Keep full world resolution and use temporal anti-aliasing on FSR |
| Quality | About 67% | Start here for a balance of detail and GPU cost |
| Balanced | About 59% | Reduce the rendering cost further |
| Performance | 50% | Prioritize lower GPU workload |
| Ultra Performance | About 33% | Try at very high output resolutions and check thin geometry |
| Custom | 35–100% in the menu | Adjust in five percentage point steps |

Auto selects Quality below 1300 pixels tall, Balanced from 1300 to 1899, Performance from 1900 to 2999 and Ultra Performance at 3000 or above. The custom scale control is editable only in Custom mode.

- **Sharpness** adjusts the FSR sharpening pass in 10% steps. Reduce it if edges show bright outlines. Spatial mode disables this control.
- **Texture LOD correction** adjusts texture detail for the lower world resolution. Disable it to compare distant texture shimmer.
- **Frame generation** requests one intermediate image between real frames. Only Off and 2× are implemented. There are no 3×, 4× or 6× modes.
- **FPS indicator** toggles the top-left counter. It starts enabled.
- **Apply** saves the selected settings. **Cancel** discards pending menu changes.

### Reading the FPS indicator

For example, **Real 67 | Generated 67 | 134 FPS** means that during the sampling interval the game delivered about 67 real frames per second to presentation and FSRCraft counted another 67 intermediate presentations per second.

**Real** measures Minecraft frames reaching presentation. **Generated** counts additional Vulkan presents accepted by the queue or DXGI presentation calls that returned normally. The final value adds the two rates. These counters cannot confirm how many images the monitor displayed. Generated frames do not add game ticks or input samples.

To compare settings, use the same scene and camera movement, close the menu and allow several one-second samples to settle. If 2× feels less responsive, compare **Real** with interpolation off and on. You can keep upscaling enabled independently.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| F6 does nothing | Enter a world, close open screens and check the binding for conflicts in Controls. |
| Needs Vulkan | Select Vulkan in Minecraft's video settings and restart if prompted. |
| FSR unavailable or No swapchain | Check the renderer and presentation path in the menu. Look for native loading, device or surface errors in `logs/latest.log`. |
| Generated stays at zero | Confirm 2× was applied and resume gameplay. Loading, menus, resizing, missing camera data and a history reset can skip interpolation. After repeated native failures, inspect the log before switching generation off, applying and re-enabling it. |
| Streaks, missing terrain or black regions | Disable frame generation first. If the problem persists, keep the same camera position and compare with the shader pack off, then with upscaling off. Include both comparisons in a report. |
| Performance falls with 2× | Interpolation consumes GPU time. Compare real FPS and input response, then lower the world render scale or disable interpolation. |

### Shader packs

Packs with their own temporal filters, projection changes or depth buffers can produce artifacts. Compatibility hooks exist for Iris, Sodium, Distant Horizons and Vitrail. Vitrail integration can alter shader anti-aliasing, vignette and texture sampling in memory. Compatibility with every pack or combination is unverified.

Version 0.2.5-alpha targets two potential sources of streaking. It asks Iris 1.12.x to refresh the depth attachment when two different textures share a version number. For detected Eclipse Shader packs it suppresses camera jitter and the associated LOD correction to keep terrain and depth projections aligned. Fine detail may shimmer. These changes apply with frame generation on or off and still need visual confirmation.

### Upscaler conflicts

FSRCraft checks for SIRIS, MCUpscaler, mc-dlss, Super Resolution, FSR Reloaded and legacy FSR Ultimate by Fabric mod ID. When a conflict is detected, FSRCraft skips its rendering hooks, native initialization, shader patches, bilinear fallback and frame generation. It preserves saved settings.

The startup log, first in-world notification and menu identify the conflicting mod by its display name. Remove the conflicting JAR from that instance and restart. The check cannot identify unknown upscalers or options inside shader packs.

### Configuration and removal

All paths below are relative to the Minecraft instance.

| Path | Purpose |
| --- | --- |
| `config/fsrcraft.properties` | Saved settings. Native AA uses the legacy internal value `DLAA`. |
| `config/fsr-ultimate.properties` | Imported only when the new configuration is absent. The original remains intact. |
| `fsrcraft/natives/` | Extracted native libraries |
| `logs/latest.log` | Renderer, compatibility and native diagnostics |

To reset settings, close Minecraft and move both properties files, if present, to a backup location. To uninstall, remove the FSRCraft JAR while the game is closed. The configuration and extracted libraries can then be removed separately.

## Build from source

Use Windows x64 with PowerShell, Git, Python 3 available as `python`, a **JDK 25** with `java`, `javac`, `javap` and `jar` on PATH, Visual Studio C++ x64 build tools with a Windows SDK, and the Vulkan SDK with `VULKAN_SDK` set. The development build used Vulkan SDK 1.4.363.1.

```powershell
git clone https://github.com/arijitkroy/FSR-Craft.git
Set-Location FSR-Craft
.\build.ps1
Get-FileHash .\build\FSRCraft-26.4.jar -Algorithm SHA256
```

The first build needs network access. [build.ps1](build.ps1) caches dependencies under `.deps/`, checks SHA-256 hashes from [dependencies.json](dependencies.json), verifies pinned SDK revisions and checks the AMD runtime's Authenticode signature. If verification fails, inspect the affected dependency and fetch a clean copy. Keep verification enabled.

The script compiles Java and the Windows C++ bridge, runs the offline checks and packages **build/FSRCraft-26.4.jar**. The build directory and dependency cache are excluded from Git. Release JARs belong in GitHub Releases.

## Development notes

| Component | Responsibility |
| --- | --- |
| [Client code](port/main/java/dev/fsrcraft/) | Client initialization, key mapping, settings, HUD, render targets and frame scheduling |
| [Mixins](port/main/java/dev/fsrcraft/mixin/) | Minecraft render and presentation hooks, including optional compatibility hooks |
| [WorldUpscaler](port/main/java/dev/fsrcraft/WorldUpscaler.java) and [Shaders](port/main/java/dev/fsrcraft/Shaders.java) | World target selection, projection jitter, temporal history, depth and motion reconstruction |
| [Windows bridge](port/native/windows/) | Native SDK calls and Vulkan resources |
| [Resources](port/main/resources/) | Fabric metadata, mixin list, English labels, icons and license notices |
| [Tests](tests/) | Java assertions, shader compilation, mixin target checks and package inspection |

### Rendering and presentation

1. FSRCraft selects the world render size before the world pass. At 100% it keeps the original target and copies completed color before dispatch.
2. The temporal path uses color, depth, camera transforms and motion data. A resize or shader-pack change invalidates old history. Keep the camera projection consistent with depth reconstruction when changing jitter.
3. The generator can prepare one intermediate world frame and composite the HUD. The Vulkan swapchain uses a dedicated presentation thread. DXGI uses Minecraft's presentation queue and shared fence. The intermediate image must be submitted before the real frame uses the next buffer.
4. Frame counters update at presentation. Keep skipped frames and failed submissions out of the generated count.

AMD's [upscaling guide](https://gpuopen.com/manuals/fsr_sdk/techniques/super-resolution-upscaler/) and [frame interpolation guide](https://gpuopen.com/manuals/fsr_sdk/techniques/frame-interpolation-api/) explain the rendering inputs and presentation lifecycle. Check API details against the pinned SDK headers before changing the bridge.

### DXGI frame pacing in 0.2.6-alpha

In immediate mode, back-to-back presentation calls can produce uneven motion even when the generated count looks correct. After the generated present, [the DXGI pacer](port/native/windows/dxgi_pacing.cpp) marks the D3D12 queue and schedules a gap before the real frame. A worker estimates half a frame from recent queue timings, targeting at most 8 ms. It skips overlapping waits and resets its estimate after a hitch. This can add latency. The indicator measures submissions and cannot verify smoothness. Synchronized presentation modes and the native Vulkan swapchain retain their own timing.

Look for `DXGI immediate presentation pacing active` in the log. If the pacer fails, the mod reports a warning and continues without spacing until the swapchain is recreated.

To exercise queue timing, teardown and timeout handling without Minecraft, run the following in an x64 Visual Studio Developer Command Prompt after building. The test uses the Windows WARP software adapter and does not measure display timing.

```bat
cl /nologo /EHsc /std:c++17 /O2 /Fo:build\ /Fe:build\pace_test.exe tests\pacing_test.cpp port\native\windows\dxgi_pacing.cpp /link d3d12.lib dxgi.lib
build\pace_test.exe
```

### Verification

Run `.\build.ps1` before submitting a change. The offline suite checks configuration migration, scale selection, conflict detection, depth identity, projection reset, DXGI ordering and cleanup, FPS accounting, five shader compilations, vanilla mixin targets, native exports and archive contents.

A successful build does not launch Minecraft, apply runtime mixins or execute GPU workloads. For rendering changes, record which of these checks you actually ran:

- Compare native resolution, Quality and Custom in the same scene. Check the HUD and world separately.
- Compare 2× with Off on Vulkan and DXGI. Record real and generated rates, frame pacing and input response.
- Resize the window, change worlds, open menus and reload shaders. Watch for stale history or missing depth.
- Repeat with shaders disabled and with the affected pack enabled. Include exact pack and mod versions.
- Check OpenGL's spatial path and confirm a known upscaler conflict disables all FSRCraft rendering.

## Contributing

Bug reports, reproducible performance comparisons, translations, documentation and code changes are welcome.

**Reporting a problem:** Open a [GitHub issue](https://github.com/arijitkroy/FSR-Craft/issues) with the FSRCraft release or commit, Minecraft and Fabric versions, GPU and driver, renderer, presentation mode, resolution, preset, frame generation setting and relevant mods. Include short reproduction steps, expected and actual behavior, and a redacted log excerpt. For visual issues, matching screenshots with one setting changed are especially useful. Remove account details, server addresses and private paths before sharing logs.

**Submitting code:** Fork the repository, create a focused branch from `main`, add a regression check where practical and run the build. Open a pull request describing the change, the reason for it, test results and any untested configurations. Keep generated artifacts, SDK checkouts and game files out of commits. Preserve upstream attribution and include license information for new dependencies.

## Open-source credits and licensing

FSRCraft adapts [MCUpscaler by ConnRaus and contributors](https://github.com/ConnRaus/MCUpscaler/tree/defa601f4f482f338e467dd87aed6499957fb828) under the [MIT license](port/main/resources/LICENSE). The port retains parts of its native bridge, rendering hooks and internal names.

- [AMD FidelityFX SDK 1.1.4](https://github.com/GPUOpen-LibrariesAndSDKs/FidelityFX-SDK/releases/tag/v1.1.4) supplies the signed Vulkan runtime for FSR upscaling and frame generation.
- [Fabric Loader and Fabric API](https://fabricmc.net/) provide the client mod platform, lifecycle events, key mapping and HUD integration. [SpongePowered Mixin](https://github.com/SpongePowered/Mixin) provides the injection framework.
- The inherited Windows bridge still links the NVIDIA NGX SDK 310.9.1 static library and retains the filename `dlss_bridge.dll`. NGX initialization is disabled and DLSS feature DLLs are omitted.

See the [third-party notices](port/main/resources/THIRD_PARTY_NOTICES.md) and [bundled license texts](port/main/resources/licenses/) for component-specific terms. These notices are also included in the release JAR.
