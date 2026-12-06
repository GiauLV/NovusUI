dependencies {
    api(project(":novusui-render-api"))
    api(project(":novusui-input"))
    compileOnly("io.papermc.paper:paper-api:${property("paperApiVersion")}")
    testImplementation("io.papermc.paper:paper-api:${property("paperApiVersion")}")
}
