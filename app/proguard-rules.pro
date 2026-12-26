# このプロジェクト固有の ProGuard / R8 ルール。

# kotlinx-datetime 0.9.0 の JvmTimeZone.toString() が
# java.time.zone.ZoneRulesProvider.getVersions(String) を参照する。
# Android の公開 SDK（android.jar）にはこのクラスが含まれないため R8 が Missing class で止まる。
# 本アプリは TimeZone.toString() を呼ばないため、このクラスに限定して警告を抑止する（#51）。
-dontwarn java.time.zone.ZoneRulesProvider
