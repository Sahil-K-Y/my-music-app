package com.music.bitchord

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * The home-screen icon choices. Each is an `<activity-alias>` in the manifest
 * carrying the launcher intent filter; exactly one is enabled at a time.
 *
 * The glass icons are adaptive icons whose foreground already holds the finished
 * icon in its own shape (Apple squircle, Samsung squircle or Pixel circle), so
 * [previewRes] — that foreground — shows the variant as designed rather than
 * through the device's launcher mask. The first two keep yesterday's alias
 * names so a choice made before the update stays enabled.
 */
enum class AppIcon(val alias: String, val iconRes: Int, val labelRes: Int, val previewRes: Int? = null) {
    Default("LauncherDefault", R.mipmap.ic_launcher, R.string.app_icon_default),
    Monochrome("LauncherMonochrome", R.mipmap.ic_launcher, R.string.app_icon_monochrome),
    LiquidGlass("LauncherGlassLight", R.mipmap.ic_launcher, R.string.app_icon_liquid_glass, R.mipmap.ic_launcher),
    LiquidGlassDark("LauncherGlassDark", R.mipmap.ic_launcher, R.string.app_icon_liquid_glass_dark, R.mipmap.ic_launcher),
    LiquidGlassClear("LauncherGlassClear", R.mipmap.ic_launcher, R.string.app_icon_liquid_glass_clear, R.mipmap.ic_launcher),
    LiquidGlassClearDark("LauncherGlassClearDark", R.mipmap.ic_launcher, R.string.app_icon_liquid_glass_clear_dark, R.mipmap.ic_launcher),
    SamsungGlass("LauncherSamsungGlass", R.mipmap.ic_launcher, R.string.app_icon_samsung_glass, R.mipmap.ic_launcher),
    SamsungGlassDark("LauncherSamsungGlassDark", R.mipmap.ic_launcher, R.string.app_icon_samsung_glass_dark, R.mipmap.ic_launcher),
    SamsungGlassClear("LauncherSamsungGlassClear", R.mipmap.ic_launcher, R.string.app_icon_samsung_glass_clear, R.mipmap.ic_launcher),
    SamsungGlassClearDark("LauncherSamsungGlassClearDark", R.mipmap.ic_launcher, R.string.app_icon_samsung_glass_clear_dark, R.mipmap.ic_launcher),
    PixelGlass("LauncherPixelGlass", R.mipmap.ic_launcher, R.string.app_icon_pixel_glass, R.mipmap.ic_launcher),
    PixelGlassDark("LauncherPixelGlassDark", R.mipmap.ic_launcher, R.string.app_icon_pixel_glass_dark, R.mipmap.ic_launcher),
    PixelGlassClear("LauncherPixelGlassClear", R.mipmap.ic_launcher, R.string.app_icon_pixel_glass_clear, R.mipmap.ic_launcher),
    PixelGlassClearDark("LauncherPixelGlassClearDark", R.mipmap.ic_launcher, R.string.app_icon_pixel_glass_clear_dark, R.mipmap.ic_launcher),
    NeonSilver("LauncherNeonSilver", R.mipmap.ic_launcher, R.string.app_icon_neon_silver, R.mipmap.ic_launcher),
    NeonCyan("LauncherNeonCyan", R.mipmap.ic_launcher, R.string.app_icon_neon_cyan, R.mipmap.ic_launcher),
    NeonViolet("LauncherNeonViolet", R.mipmap.ic_launcher, R.string.app_icon_neon_violet, R.mipmap.ic_launcher),
    SamsungNeonSilver("LauncherSamsungNeonSilver", R.mipmap.ic_launcher, R.string.app_icon_samsung_neon_silver, R.mipmap.ic_launcher),
    SamsungNeonCyan("LauncherSamsungNeonCyan", R.mipmap.ic_launcher, R.string.app_icon_samsung_neon_cyan, R.mipmap.ic_launcher),
    SamsungNeonViolet("LauncherSamsungNeonViolet", R.mipmap.ic_launcher, R.string.app_icon_samsung_neon_violet, R.mipmap.ic_launcher),
    PixelNeonSilver("LauncherPixelNeonSilver", R.mipmap.ic_launcher, R.string.app_icon_pixel_neon_silver, R.mipmap.ic_launcher),
    PixelNeonCyan("LauncherPixelNeonCyan", R.mipmap.ic_launcher, R.string.app_icon_pixel_neon_cyan, R.mipmap.ic_launcher),
    PixelNeonViolet("LauncherPixelNeonViolet", R.mipmap.ic_launcher, R.string.app_icon_pixel_neon_violet, R.mipmap.ic_launcher);

    private fun component(context: Context) =
        ComponentName(context.packageName, "com.music.bitchord.$alias")

    companion object {
        fun current(context: Context): AppIcon {
            val pm = context.packageManager
            return entries.firstOrNull {
                pm.getComponentEnabledSetting(it.component(context)) ==
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } ?: Default
        }

        /** Enables [icon] before disabling the rest so there is never a moment with no launcher entry. */
        fun apply(context: Context, icon: AppIcon) {
            val pm = context.packageManager
            pm.setComponentEnabledSetting(
                icon.component(context),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            entries.filter { it != icon }.forEach {
                pm.setComponentEnabledSetting(
                    it.component(context),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}
