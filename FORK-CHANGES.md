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
