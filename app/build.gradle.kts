plugins {
    id("com.android.application")
}

android {
    namespace = "dev.dsh.wxmod"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.dsh.wxmod"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // 关掉资源压缩，避免 META-INF/xposed/* 被裁掉
            isShrinkResources = false
            // 没签名 Android 装不上（会产出 app-release-unsigned.apk），
            // CI 里用 AGP 自动生成的 debug keystore 签，够装够测
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            // AGP 默认会剔除部分 META-INF 内容，这里把 xposed 元数据目录保下来
            excludes += setOf(
                "META-INF/*.kotlin_module",
                "META-INF/*.version",
                "META-INF/AL2.0",
                "META-INF/LGPL2.1"
            )
        }
    }

    lint { abortOnError = false }
}

dependencies {
    // libxposed API 102（Maven Central，2026-06 起有正式发布版 102.0.0）
    compileOnly("io.github.libxposed:api:102.0.0")
    // DexKit：dex 里按字符串反查方法用
    implementation("org.luckypray:dexkit:2.0.4")
    // DexKit 的 pom 把 kotlin-stdlib 标成 runtime，导致 Java 侧看不到 Function1/Unit，必须显式补上
    implementation("org.jetbrains.kotlin:kotlin-stdlib:1.9.24")
}
