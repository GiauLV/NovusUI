plugins {
    id("com.gradleup.shadow") version "9.0.0-beta12"
}

dependencies {
    api(project(":novusui-api"))
    implementation(project(":novusui-document"))
    implementation(project(":novusui-layout"))
    implementation(project(":novusui-animation"))
    implementation(project(":novusui-input"))
    implementation(project(":novusui-render-api"))
    implementation(project(":novusui-render-screen"))
    implementation(project(":novusui-render-world"))
    implementation(project(":novusui-assets"))
    implementation(project(":novusui-pack"))
    implementation(project(":novusui-integrations"))
    compileOnly("io.papermc.paper:paper-api:${property("paperApiVersion")}")
}

tasks.named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar") {
    archiveBaseName.set("NovusUI")
    archiveClassifier.set("")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    exclude("META-INF/LICENSE*", "META-INF/NOTICE*", "META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    mergeServiceFiles()
}

tasks.named("build") {
    dependsOn("shadowJar")
}
