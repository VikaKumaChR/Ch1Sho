// AGP 9 內建 Kotlin 支援（不用再套 org.jetbrains.kotlin.android）；Compose 編譯器和序列化外掛照 Kotlin 版本。
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
