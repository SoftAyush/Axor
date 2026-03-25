plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    id("com.android.kotlin.multiplatform.library")
    id("maven-publish")
    id("signing")
}

kotlin {
    android {
        namespace = "com.axor"
        compileSdk = 35
        minSdk = 24
    }

    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "AxorCore"
            isStatic = true
        }
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            }
        }
        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
            }
        }
    }
}

publishing {
    publications {
        withType<MavenPublication> {
            pom {
                name.set("Axor Core")
                description.set("The Elegant, Local-First Embedded Database for Kotlin Multiplatform.")
                url.set("https://github.com/axor-db/axor")
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
                developers {
                    developer {
                        id.set("axor-db")
                        name.set("Axor DB Team")
                        email.set("support@axor.io")
                    }
                }
                scm {
                    connection.set("scm:git:git://github.com/axor-db/axor.git")
                    developerConnection.set("scm:git:ssh://github.com/axor-db/axor.git")
                    url.set("https://github.com/axor-db/axor")
                }
            }
        }
    }
    repositories {
        maven {
            name = "OSSRH"
            url = uri("https://s01.oss.sonatype.org/service/local/staging/deploy/maven2/")
            credentials {
                username = project.findProperty("ossrhUsername")?.toString()
                password = project.findProperty("ossrhPassword")?.toString()
            }
        }
    }
}

signing {
    val signingKey = project.findProperty("signing.key")?.toString()
    val signingPassword = project.findProperty("signing.password")?.toString()
    if (signingKey != null && signingPassword != null && !signingKey.contains("YOUR_")) {
        useInMemoryPgpKeys(signingKey, signingPassword)
        sign(publishing.publications)
    }
}
