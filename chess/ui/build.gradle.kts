plugins {
    alias(libs.plugins.puzzles.android.library)
    alias(libs.plugins.puzzles.android.compose)
}

dependencies {
    api(projects.core.ui)
    api(projects.chess.engine)
    implementation(projects.chess.data)
}
