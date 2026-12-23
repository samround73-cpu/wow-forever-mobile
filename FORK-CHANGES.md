# Changes in this fork

Based on bthginfo/wow-forever-mobile at tag `v2.4.4-mobile.43` (21 Dec 2026). Modified December 2026.

- **Hide all on-screen controls**: hides the whole overlay, including the top toolbar and the "Check connection"
  pill, not only the stick and buttons that the original's "Hide touch controls" covers. Touches then go straight to
  the game. Turn it on or off with the "On-screen controls: Shown/Hidden" button on the launcher, the "Hide all
  on-screen controls" item in the toolbar's ⋮ menu, or the switch on the Controller tab of the quick menu (Android
  back gesture). The choice is remembered between launches.
- **Minimise the toolbar in every mode**: the minimise arrow also shows in touch-screen/login mode. When minimised,
  the "Check connection" pill is hidden too.
- **Separate app**: building with `-PforeverFork=true` adds the app ID suffix `.fork` and the name
  "WoW Forever (My Build)", so it installs beside the official apps.
- **Build workflow**: `.github/workflows/build-my-apk.yml` builds the APK from the Actions tab, with optional signing,
  and publishes it as a release.
- **Graphics mode (Pixel builds)**: a "Graphics" option on the launcher.
  - *Quality*: the original Pixel settings.
  - *Balanced* (default): textures the GPU can't read are converted to ASTC 8x8 instead of 4x4 (a quarter of the
    texture memory traffic, softer textures), DXVK logs only warnings, and the game is kept off the slowest CPU
    cluster (picked from each core's maximum clock).
  - *Fast (experimental)*: Balanced plus BCn texture decoding on the GPU (compute) instead of the CPU.
- **Lower resolutions**: 480p and 540p join 720p, 900p and 1080p.
- **Performance overlay**: a launcher switch that turns on DXVK's HUD (fps, frame times, GPU load, CS thread,
  submissions, draw calls) to show whether the GPU or the CPU side limits the frame rate.
- **DXVK 2.7.1 (experimental, Pixel builds)**: a "DXVK" option on the launcher. 2.7.1 has DXVK's tiler
  optimisations (fewer render pass splits, cheaper store ops), which 2.4.1 lacks; they target tile-based GPUs such as
  Mali and PowerVR. It is built from source in the workflow with the Pixel BGRA8 storage-view fix ported
  (`tools/dxvk-powervr-2.7/`), and `dxvk.tilerMode = True` is set explicitly. 2.7 needs VK_KHR_maintenance5 (core in
  Vulkan 1.4), so 2.4.1 stays the default.
