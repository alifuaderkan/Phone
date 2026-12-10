# Fossify Phone — iOS-style edition
<img alt="Logo" src="graphics/icon.webp" width="120" />

An unofficial redesign of [Fossify Phone](https://github.com/FossifyOrg/Phone) that looks and feels like the iOS Phone app,
while keeping **Material You**: every color still comes from your theme or wallpaper. Only the shapes, spacing, typography
and icons follow iOS.

> [!NOTE]
> This is a personal fork. It is not affiliated with or endorsed by Fossify.
> For the original app, see the [Fossify Phone repository](https://github.com/FossifyOrg/Phone).

## Download

Get the latest APK from **[Releases](https://github.com/alifuaderkan/Phone/releases/latest)**.

The APK is signed with this fork's own key but uses the same package name as Fossify Phone, so it cannot be installed
over the official app: uninstall Fossify Phone first. After installing, set it as the default phone app when asked.

## What's different

- **Main screen:** a large title that collapses into the navigation bar, an iOS search field with Cancel and a bottom
  tab bar with Favorites, Recents, Contacts and Keypad.
- **Lists:** plain rows with inset hairlines, sticky letter sections and an accent-colored section index. Favorites show
  monogram avatars and info buttons, recents show an info button and the date on every row.
- **Keypad:** round keys with letters, a large number with "Add number to contact", matching contacts with the typed
  digits highlighted and a green call button.
- **Call screen:** always dark with a gradient tinted by your theme color, a monogram avatar, round labeled controls that
  turn white when active, a red end button and Decline / Accept buttons.
- **Settings:** grouped inset sections with gray headers, values on the right with a chevron and iOS-like switches.
- **Icons:** original iOS-style glyphs replace the Material icons in menus, call controls, the audio route picker and
  notifications.

<div align="center">
<img alt="Favorites" src="graphics/ios-style/favorites.webp" width="30%">
<img alt="Recents" src="graphics/ios-style/recents.webp" width="30%">
<img alt="Keypad" src="graphics/ios-style/keypad.webp" width="30%">
<img alt="Call" src="graphics/ios-style/call.webp" width="30%">
<img alt="Incoming call" src="graphics/ios-style/incoming_call.webp" width="30%">
<img alt="Settings" src="graphics/ios-style/settings.webp" width="30%">
</div>

## Türkçe

Fossify Phone'un iOS Telefon uygulamasına benzeyen, resmi olmayan bir sürümü. Material You korunuyor: bütün renkler
temadan ya da duvar kâğıdından geliyor; şekiller, boşluklar, yazılar ve ikonlar iOS'u takip ediyor.

- En son APK'yı **[Releases](https://github.com/alifuaderkan/Phone/releases/latest)** sayfasından indirin.
- Resmi Fossify Phone ile aynı paket adını ama farklı bir imzayı kullandığı için önce resmi uygulamayı kaldırın,
  sonra istendiğinde varsayılan telefon uygulaması olarak seçin.
- Yenilikler: büyük başlıklar ve alt sekme çubuğu (Favoriler, Son Aramalar, Kişiler, Tuş Takımı), yuvarlak tuşlu tuş
  takımı, koyu ve tema renginde arama ekranı, gruplu ayarlar ve iOS tarzı ikonlar.

## Building

```bash
./gradlew assembleFossRelease
```

Release builds are signed with `keystore.properties` or the `SIGNING_*` environment variables,
see [keystore.properties_sample](keystore.properties_sample).

Every push to the `claude/ponytail-hvgojg` branch is built and published under Releases by the
[iOS-style release](.github/workflows/ios-release.yml) workflow. It needs these repository secrets
(Settings → Secrets and variables → Actions): `SIGNING_KEYSTORE_BASE64` (the keystore, base64 encoded),
`SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD`.

## About Fossify Phone

Fossify Phone is a privacy-friendly, open-source phone app without ads or unnecessary permissions.
Explore the other Fossify apps at https://www.fossify.org and their code at https://www.github.com/FossifyOrg.

## License

Fossify Phone is licensed under the [GNU General Public License v3.0](LICENSE), and so is this fork.
