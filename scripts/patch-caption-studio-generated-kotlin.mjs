import fs from "node:fs";
import path from "node:path";

const root = path.resolve(process.argv[2] || "vendor/caption-studio");
const relative = "android/captionstudio/build.gradle.kts";
const target = path.join(root, relative);
const source = fs.readFileSync(target, "utf8");
const oldConfig = 'kotlinOptions { jvmTarget = "17" }';
const newConfig = 'tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }';
const oldCount = source.split(oldConfig).length - 1;
const newCount = source.split(newConfig).length - 1;

if (oldCount === 0 && newCount === 1) {
  console.log("Brownfield Android library already uses compilerOptions JVM_17.");
  process.exit(0);
}
if (oldCount !== 1 || newCount !== 0) {
  throw new Error(`Expected one generated Kotlin jvmTarget 17 declaration; found old=${oldCount}, new=${newCount}. No file changed.`);
}

const updated = source.replace(oldConfig, newConfig);
fs.writeFileSync(target, updated, "utf8");
const verified = fs.readFileSync(target, "utf8");
if (!verified.includes(newConfig) || verified.includes(oldConfig)) {
  throw new Error("Generated Brownfield build.gradle.kts verification failed.");
}
console.log("Migrated generated Brownfield Android library to compilerOptions JVM_17.");
