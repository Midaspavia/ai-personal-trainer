plugins {
    id("java")
    id("application")
    id("org.openjfx.javafxplugin") version "0.1.0"
}

group = "ch.zhaw.it.pm3.aipersonaltrainer"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // --- JavaFX dependencies ---
    implementation("org.openjfx:javafx-controls:21.0.1")
    implementation("org.openjfx:javafx-fxml:21.0.1")

    // --- JUnit for testing ---
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.mockito:mockito-inline:5.2.0")

    // --- JSON parsing (API + Implementation) ---
    implementation("javax.json:javax.json-api:1.1.4")
    implementation("org.glassfish:javax.json:1.1.4")

    implementation("com.google.code.gson:gson:2.9.0")

}

tasks.test {
    useJUnitPlatform()
}

javafx {
    version = "21.0.1"
    modules("javafx.controls", "javafx.fxml")
}

application {
    mainClass.set("ch.zhaw.it.pm3.aipersonaltrainer.model.Main")
}

tasks.named<JavaExec>("run") {
    workingDir = project.rootDir
}

tasks.register("createVenv") {
    doLast {
        val pythonExe = if (System.getProperty("os.name").lowercase().contains("win"))
            "venv\\Scripts\\python.exe" else "venv/bin/python"
        val venvDir = file("venv")
        if (!venvDir.exists()) {
            exec {
                commandLine("python", "-m", "venv", "venv")
            }
        }
        exec {
            commandLine(pythonExe, "-m", "pip", "install", "mediapipe", "opencv-python", "numpy")
        }
    }
}
