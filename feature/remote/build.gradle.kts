plugins {
    id("typetype.android.feature")
}

android {
    namespace = "dev.typetype.android.feature.remote"
}

dependencies {
    implementation(project(":core:data"))
    implementation(libs.androidx.navigation.compose)
    testImplementation(libs.kotlinx.coroutines.test)
}
