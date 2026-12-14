-dontobfuscate
-dontoptimize
-keepattributes *
-keep class app.morphe.** {
  *;
}
# Extension classes of this repo are only referenced from patched smali,
# so shrinking would otherwise remove them and the app would crash at runtime.
-keep class app.riiced.** {
  *;
}
