# Third-party notices

This build adapts ConnRaus/MCUpscaler at defa601f4f482f338e467dd87aed6499957fb828 under the included MIT license.
The build fetches SDK dependencies from their publishers.

## NVIDIA SDK

The Windows bridge links NVIDIA NGX SDK 310.9.1 statically. This port disables NGX initialization
and omits the DLSS feature DLLs. See licenses/NVIDIA-RTX-SDKs-LICENSE.txt.
Copyright (c) NVIDIA Corporation. All rights reserved.

The DLSS libraries contain third-party code (curl, an SGI bitmap font, d3dx12 / DirectX-Graphics-Samples, pugixml,
libnpy, stb and Vulkan-Headers). Their notices, which NVIDIA requires products shipping DLSS to include, are in
`licenses/NVIDIA-DLSS-third-party-notices.txt`, with the Apache 2.0 text in `licenses/Apache-2.0.txt`.

NVIDIA, RTX and DLSS are trademarks and/or registered trademarks of NVIDIA Corporation in the U.S. and other
countries. This mod is not sponsored or endorsed by NVIDIA.

## AMD FidelityFX SDK (FSR 3.1)

On Windows, `natives/windows-x64/amd_fidelityfx_vk.dll` is AMD's signed FidelityFX library (FSR 3.1 upscaling and
frame generation) from the FidelityFX SDK 1.1.4.
These are under AMD's MIT license (`licenses/AMD-FidelityFX-SDK-LICENSE.txt`), Copyright (C) 2024 Advanced Micro
Devices, Inc. — https://github.com/GPUOpen-LibrariesAndSDKs/FidelityFX-SDK

## Vulkan-Headers

`dlss_bridge.dll` is compiled against the Khronos Vulkan-Headers from the installed SDK, Copyright 2015-2026 The Khronos Group Inc.,
under the Apache License 2.0 (`licenses/Apache-2.0.txt`) — https://github.com/KhronosGroup/Vulkan-Headers

