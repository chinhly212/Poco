import fs from "node:fs";
import path from "node:path";

const root = path.resolve(process.argv[2] || "vendor/caption-studio");
const target = path.join(root, "node_modules/expo-brownfield/gradle-plugins/build.gradle.kts");
const source = fs.readFileSync(target, "utf8");
const oldLine = 'kotlin("jvm") version "2.1.20" apply false';
const newLine = 'kotlin("jvm") version "2.3.0" apply false';

if (source.includes(newLine)) {
  console.log("Expo Brownfield Gradle plugin already uses Kotlin 2.3.0.");
} else {
  const count = source.split(oldLine).length - 1;
  if (count !== 1) {
    throw new Error(`Expected exactly one Kotlin 2.1.20 declaration; found ${count}. No file changed.`);
  }
  fs.writeFileSync(target, source.replace(oldLine, newLine), "utf8");
  const verified = fs.readFileSync(target, "utf8");
  if (!verified.includes(newLine) || verified.includes(oldLine)) {
    throw new Error("Kotlin version patch verification failed.");
  }
  console.log("Updated Expo Brownfield Gradle plugin compiler to Kotlin 2.3.0.");
}
