dependencies {
    api(project(":novusui-api"))
    api(project(":novusui-layout"))
    compileOnly("io.papermc.paper:paper-api:${property("paperApiVersion")}")
}
