import java.util.Properties
import groovy.json.JsonSlurper

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("androidx.baselineprofile")
}

// El proyecto de demostración usa Firebase cloud por defecto. El emulador se
// solicita de forma explícita con -PtuempujeBackend=local para no publicar una
// APK sin OAuth de Google por accidente.
val backend = providers.gradleProperty("tuempujeBackend").orElse("cloud").get()
val demoAbi = providers.gradleProperty("tuempujeDemoAbi").orNull?.trim().orEmpty()
require(demoAbi.isEmpty() || demoAbi in setOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")) {
    "tuempujeDemoAbi debe ser una ABI Android válida"
}
val conversationReportsEnabled = providers.gradleProperty("tuempujeConversationReports")
    .map { it.toBooleanStrict() }.orElse(backend != "production").get()
require(backend in setOf("local", "cloud", "production")) {
    "tuempujeBackend debe ser local, cloud o production"
}
val firebaseProperties = Properties().apply {
    val config = rootProject.file(if (backend == "production") "firebase.production.local.properties" else "firebase.local.properties")
    if (backend != "local" && config.isFile) config.inputStream().use { load(it) }
}
val supabaseProperties = Properties().apply {
    val config = rootProject.file(if (backend == "production") "supabase.production.local.properties" else "supabase.local.properties")
    if (config.isFile) config.inputStream().use { load(it) }
}
fun firebaseValue(name: String): String = firebaseProperties.getProperty(name)?.trim().orEmpty()
fun quoted(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
val googleWebClientId = if (backend != "local") runCatching {
    val configFile = if (backend == "production") "app/google-services.production.json" else "app/google-services.json"
    val config = JsonSlurper().parse(rootProject.file(configFile)) as Map<*, *>
    val info = config["project_info"] as Map<*, *>
    require(info["project_id"] == firebaseValue("projectId"))
    val clients = config["client"] as List<*>
    val client = clients.map { it as Map<*, *> }.first {
        val clientInfo = it["client_info"] as Map<*, *>
        val androidInfo = clientInfo["android_client_info"] as Map<*, *>
        androidInfo["package_name"] == "pe.tuempuje.app"
    }
    (client["oauth_client"] as? List<*>)?.map { it as Map<*, *> }
        ?.firstOrNull { (it["client_type"] as? Number)?.toInt() == 3 }
        ?.get("client_id") as? String ?: ""
}.getOrDefault("") else ""
val opportunitiesApiBaseUrl = firebaseProperties.getProperty("opportunitiesApiBaseUrl")?.trim().orEmpty()
fun supabaseValue(name: String): String = supabaseProperties.getProperty(name)?.trim().orEmpty()
if (backend != "local") {
    require(listOf("projectId", "applicationId", "apiKey").all { firebaseValue(it).isNotEmpty() }) {
        "Configura projectId, applicationId y apiKey en el archivo Firebase local del entorno seleccionado"
    }
}
if (backend == "production") {
    require(googleWebClientId.isNotBlank()) {
        "Configura el cliente web de Google del proyecto de producción en android/app/google-services.production.json"
    }
}

android {
    namespace = "pe.tuempuje.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "pe.tuempuje.app"
        manifestPlaceholders["authHost"] = (if (backend == "local") "demo-tuempuje" else firebaseValue("projectId")) + ".firebaseapp.com"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("boolean", "FIREBASE_LOCAL", (backend == "local").toString())
        buildConfigField("boolean", "FIREBASE_PRODUCTION", (backend == "production").toString())
        buildConfigField("boolean", "CONVERSATION_REPORTS_ENABLED", conversationReportsEnabled.toString())
        buildConfigField("String", "FIREBASE_PROJECT_ID", quoted(firebaseValue("projectId")))
        buildConfigField("String", "FIREBASE_APPLICATION_ID", quoted(firebaseValue("applicationId")))
        buildConfigField("String", "FIREBASE_API_KEY", quoted(firebaseValue("apiKey")))
        buildConfigField("String", "FIREBASE_WEB_CLIENT_ID", quoted(googleWebClientId))
        buildConfigField("String", "OPPORTUNITIES_API_BASE_URL", quoted(opportunitiesApiBaseUrl))
        // La publishable key identifica el proyecto, no concede privilegios. Nunca se incluye service_role.
        buildConfigField("String", "SUPABASE_URL", quoted(supabaseValue("url")))
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", quoted(supabaseValue("publishableKey")))
    }

    buildTypes {
        getByName("debug") {
            buildConfigField("boolean", "NON_PRODUCTION_BUILD", "true")
        }
        getByName("release") {
            buildConfigField("boolean", "NON_PRODUCTION_BUILD", "false")
        }
        // Variante optimizada para probar en teléfono con el backend cloud: R8 elimina código
        // no usado y shrinkResources quita recursos sin referencia. Se firma con la clave debug
        // para conservar el inicio de sesión con Google registrado en Firebase.
        create("demo") {
            initWith(getByName("release"))
            if (demoAbi.isNotEmpty()) ndk.abiFilters.add(demoAbi)
            buildConfigField("boolean", "NON_PRODUCTION_BUILD", "true")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    bundle {
        language { enableSplit = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    doFirst {
        check(backend == "production") { "La versión release requiere el entorno production configurado por separado" }
    }
}
tasks.matching { it.name == "preDemoBuild" }.configureEach {
    doFirst {
        check(backend != "production") { "La variante demo es solo para el entorno cloud o local" }
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui")
    implementation("app.rive:rive-android:11.17.0")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.5.0-alpha18")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.navigation:navigation-compose:2.9.8")
    implementation("androidx.room:room-runtime:2.7.2")
    implementation("androidx.room:room-ktx:2.7.2")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    ksp("androidx.room:room-compiler:2.7.2")
    implementation("androidx.credentials:credentials:1.6.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.6.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation(platform("com.google.firebase:firebase-bom:34.10.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.firebase:firebase-ai")
    implementation("com.google.firebase:firebase-appcheck-playintegrity")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    debugImplementation("com.google.firebase:firebase-appcheck-debug")
    "demoImplementation"("com.google.firebase:firebase-appcheck-debug")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
    "baselineProfile"(project(":baselineprofile"))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
