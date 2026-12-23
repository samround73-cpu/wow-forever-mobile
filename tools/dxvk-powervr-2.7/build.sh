#!/usr/bin/env bash
set -euo pipefail

# Fork option: DXVK 2.7.1 for the Pixel edition. 2.6 and later turn on DXVK's tiler optimisations (fewer render pass
# splits and cheaper store ops) for ARM Mali and Imagination PowerVR drivers. 2.7 needs VK_KHR_maintenance5 (core in
# Vulkan 1.4), so it is offered as an experimental choice beside the 2.4.1 build.
#
# Build with Meson, Ninja, glslang and LLVM-MinGW (UCRT).
# Use a DXVK v2.7.1 checkout with its submodules initialized.
if [[ $# -ne 2 ]]; then
    echo "Usage: bash $0 DXVK_SOURCE LLVM_MINGW_BIN" >&2
    exit 2
fi

script_dir="$(cd "$(dirname "$0")" && pwd)"
dxvk_source="$(cd "$1" && pwd)"
mingw_bin="$(cd "$2" && pwd)"
base_revision=c3dd74be6baec53786d4e064a572185b70347a17
if [[ "$(git -C "$dxvk_source" rev-parse HEAD)" != "$base_revision" ]]; then
    echo "Use DXVK revision $base_revision (v2.7.1)." >&2
    exit 2
fi

build_root="$(mktemp -d)"
trap 'rm -rf "$build_root"' EXIT
mkdir -p "$build_root/source" "$build_root/package/system32"
git -C "$dxvk_source" archive HEAD | tar -xf - -C "$build_root/source"
for dependency in include/vulkan include/spirv subprojects/libdisplay-info; do
    mkdir -p "$build_root/source/$dependency"
    cp -RL "$dxvk_source/$dependency/." "$build_root/source/$dependency/"
done
git -C "$build_root/source" apply "$script_dir/2.7.1-powervr.patch"

cat > "$build_root/arm64.ini" <<INI
[binaries]
c = '$mingw_bin/aarch64-w64-mingw32-clang'
cpp = '$mingw_bin/aarch64-w64-mingw32-clang++'
ar = '$mingw_bin/llvm-ar'
strip = '$mingw_bin/llvm-strip'
windres = '$mingw_bin/aarch64-w64-mingw32-windres'

[properties]
needs_exe_wrapper = true

[host_machine]
system = 'windows'
cpu_family = 'aarch64'
cpu = 'aarch64'
endian = 'little'
INI

meson setup --cross-file "$build_root/arm64.ini" --buildtype=release --wrap-mode=nodownload \
    -Denable_d3d8=false -Denable_d3d9=false -Denable_d3d10=false "$build_root/build" "$build_root/source"
ninja -C "$build_root/build" src/d3d11/d3d11.dll src/dxgi/dxgi.dll

package="$build_root/package"
for dll in d3d11 dxgi; do
    "$mingw_bin/llvm-strip" --strip-unneeded "$build_root/build/src/$dll/$dll.dll" -o "$package/system32/$dll.dll"
done
cp "$build_root/source/LICENSE" "$package/LICENSE.dxvk"
cp "$build_root/source/subprojects/libdisplay-info/LICENSE" "$package/LICENSE.libdisplay-info"
cat > "$package/profile.json" <<'JSON'
{
  "type": "DXVK",
  "versionName": "2.7.1-wow-powervr",
  "versionCode": 1,
  "description": "Windows ARM64 DXVK 2.7.1 with the BGRA8 storage-view workaround, for tiler optimisations on Pixel GPUs.",
  "files": [
    { "source": "system32/dxgi.dll", "target": "${system32}/dxgi.dll" },
    { "source": "system32/d3d11.dll", "target": "${system32}/d3d11.dll" }
  ]
}
JSON

destination="$script_dir/../../app/src/pixelTest/assets/bundled_components"
mkdir -p "$destination"
archive="$build_root/dxvk-2.7.1-wow-powervr.wcp"
tar --zstd -cf "$archive" -C "$package" \
    profile.json LICENSE.dxvk LICENSE.libdisplay-info system32
mv "$archive" "$destination/"
