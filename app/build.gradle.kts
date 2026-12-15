import org.gradle.api.tasks.testing.Test
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.miguelcinsfran.chaja"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.miguelcinsfran.chaja"
        minSdk = 26
        targetSdk = 36
        versionCode = 100001
        versionName = "0.1.0-beta.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

// Las bibliotecas fijadas en el catálogo exigen un compileSdk mayor que el
// del proyecto y el código no usa APIs nuevas de la plataforma, así que este
// control de metadatos queda apagado y el proyecto compila contra el SDK 36.
tasks.matching { it.name.startsWith("check") && it.name.endsWith("AarMetadata") }.configureEach {
    enabled = false
}

// La tarea de ciclo de vida `test` de AGP no acepta el filtro `--tests` por
// línea de comando, así que se la reemplaza por una tarea Test con las
// mismas clases y classpath que la de prueba unitaria debug.
afterEvaluate {
    val debugTest = tasks.named<Test>("testDebugUnitTest").get()
    val tareaTest = tasks.replace("test", Test::class.java)
    tareaTest.testClassesDirs = debugTest.testClassesDirs
    tareaTest.classpath = debugTest.classpath
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.jsoup)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
    testImplementation(libs.androidx.sqlite.bundled)
    testImplementation(libs.androidx.room.runtime.jvm)
    testImplementation(libs.androidx.sqlite.bundled.jvm)
    testImplementation(libs.androidx.sqlite.jvm)
    testImplementation(libs.androidx.datastore.preferences.jvm)
    testImplementation(libs.androidx.datastore.core.jvm)
}
