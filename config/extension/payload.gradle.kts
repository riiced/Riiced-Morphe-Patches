val moduleName = checkNotNull(parent).name

extension {
    name = "extensions/$moduleName-${project.name}.mpe"
}

android {
    namespace = "app.riiced.extension.${moduleName.replace("-", "")}.${project.name.replace("-", "")}payload"
}

val payloadOptions = file("payload-options.gradle.kts")
if (payloadOptions.isFile) apply(from = payloadOptions)
