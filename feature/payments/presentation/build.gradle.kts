plugins {
    alias(libs.plugins.clearspend.android.ui.feature)
}

android {
    namespace = "com.edu.feature.payments.presentation"

    packaging {
        // The TrueLayer SDK's ui and core AARs both ship this licence file.
        resources.pickFirsts += "META-INF/LICENSE-MIT"
    }
}

dependencies {
    implementation(projects.feature.payments.domain)
    implementation(projects.core.domain)

    // TrueLayer Android payments SDK: authorises a v3 payment with id + resource_token (Maven Central).
    implementation(libs.truelayer.payments.ui)
    implementation(libs.timber)
}
