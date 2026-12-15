plugins {
    id("typetype.android.feature")
}

android {
    namespace = "dev.typetype.android.feature.menu"
}

dependencies {
    testImplementation(libs.kotlinx.coroutines.test)
}
