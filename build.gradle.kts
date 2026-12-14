plugins {
	id("fabric-loom") version "1.9-SNAPSHOT"
	`maven-publish`
}

version = "1.0.0"
group = "com.imba.client"

repositories {
	maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
	mavenCentral()
	maven("https://maven.fabricmc.net/")
}

dependencies {
	minecraft("com.mojang:minecraft:1.21.4")
	mappings("net.fabricmc:yarn:1.21.4+build.8:v2")
	modImplementation("net.fabricmc:fabric-loader:0.20.1")
	modImplementation("net.fabricmc.fabric-api:fabric-api:0.119.4+1.21.4")
}

tasks.processResources {
	val version = version
	inputs.property("version", version)

	filesMatching("fabric.mod.json") {
		expand("version" to version)
	}
}

tasks.withType<JavaCompile>().configureEach {
	options.release = 21
}

java {
	withSourcesJar()
	sourceCompatibility = JavaVersion.VERSION_21
	targetCompatibility = JavaVersion.VERSION_21
}

tasks.jar {
	val projectName = project.name
	inputs.property("projectName", projectName)

	from("LICENSE") {
		rename { "${it}_$projectName" }
	}
}

publishing {
	publications {
		register<MavenPublication>("mavenJava") {
			from(components["java"])
		}
	}
	repositories {
	}
}
