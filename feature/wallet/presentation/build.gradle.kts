plugins {
    alias(libs.plugins.clearspend.android.ui.feature)
}

android {
    namespace = "com.edu.feature.wallet.presentation"


}

dependencies {
    implementation(projects.feature.wallet.domain)
    implementation(projects.core.domain)
}