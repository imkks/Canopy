# Canopy — offline app, no reflection-heavy libraries.
# Keep entry points referenced from the manifest (widget / tile / receivers)
# so R8 never renames or strips them.
-keep class com.krish.canopy.MainActivity { *; }
-keep class com.krish.canopy.widget.** { *; }
-keep class com.krish.canopy.tile.** { *; }
-keep class com.krish.canopy.notify.** { *; }
# Room generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**
