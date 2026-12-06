dependencies {
    api(project(":novusui-api"))
    api(project(":novusui-pack"))
    api(project(":novusui-assets"))
    api(project(":novusui-input"))
    compileOnly("io.papermc.paper:paper-api:${property("paperApiVersion")}")
    compileOnly("me.clip:placeholderapi:2.11.6")
    testImplementation("io.papermc.paper:paper-api:${property("paperApiVersion")}")
    testImplementation("me.clip:placeholderapi:2.11.6")
}
