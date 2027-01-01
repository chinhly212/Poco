import fs from "node:fs";
import path from "node:path";

const root = path.resolve(process.argv[2] || "vendor/caption-studio");
const files = [
  "node_modules/expo-brownfield/gradle-plugins/brownfield/build.gradle.kts",
  "node_modules/expo-brownfield/gradle-plugins/publish/build.gradle.kts"
];

const oldImport = "import org.jetbrains.kotlin.gradle.tasks.KotlinCompile";
const newImports = "import org.jetbrains.kotlin.gradle.dsl.JvmTarget\nimport org.jetbrains.kotlin.gradle.tasks.KotlinCompile";
const oldConfig = "tasks.withType<KotlinCompile> { kotlinOptions { jvmTarget = JavaVersion.VERSION_11.toString() } }";
const newConfig = "tasks.withType<KotlinCompile>().configureEach { compilerOptions { jvmTarget.set(JvmTarget.JVM_11) } }";

for (const relative of files) {
  const target = path.join(root, relative);
  const source = fs.readFileSync(target, "utf8");
  if (source.includes(newConfig) && source.includes("import org.jetbrains.kotlin.gradle.dsl.JvmTarget")) {
    console.log(`Already migrated: ${relative}`);
    continue;
  }
  if (!source.includes(oldImport) || !source.includes(oldConfig)) {
    throw new Error(`Expected KotlinCompile import/config not found in ${relative}. No changes made to this file.`);
  }
  const updated = source.replace(oldImport, newImports).replace(oldConfig, newConfig);
  fs.writeFileSync(target, updated, "utf8");
  const verified = fs.readFileSync(target, "utf8");
  if (!verified.includes(newConfig) || !verified.includes("import org.jetbrains.kotlin.gradle.dsl.JvmTarget") || verified.includes(oldConfig)) {
    throw new Error(`Verification failed for ${relative}`);
  }
  console.log(`Migrated Kotlin compilerOptions DSL: ${relative}`);
}
