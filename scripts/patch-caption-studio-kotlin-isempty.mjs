import fs from "node:fs";
import path from "node:path";

const root = path.resolve(process.argv[2] || "vendor/caption-studio");
const files = [
  "node_modules/expo-brownfield/gradle-plugins/publish/src/main/kotlin/expo/modules/plugin/prebuilts.kt",
  "node_modules/expo-brownfield/gradle-plugins/publish/src/main/kotlin/expo/modules/plugin/publishing.kt"
];

for (const relative of files) {
  const target = path.join(root, relative);
  const source = fs.readFileSync(target, "utf8");
  const oldToken = "configExtension.publications.isEmpty";
  const newToken = "configExtension.publications.isEmpty()";
  const oldCount = source.split(oldToken).length - 1;
  const newCount = source.split(newToken).length - 1;

  if (oldCount === 0 && newCount === 1) {
    console.log(`Already patched Kotlin isEmpty() call: ${relative}`);
    continue;
  }
  if (oldCount !== 1 || newCount !== 0) {
    throw new Error(`Expected exactly one unpatched publications.isEmpty reference in ${relative}; found old=${oldCount}, new=${newCount}. No file changed.`);
  }

  const updated = source.replace(oldToken, newToken);
  fs.writeFileSync(target, updated, "utf8");
  const verified = fs.readFileSync(target, "utf8");
  if (!verified.includes(newToken) || verified.includes(oldToken + ";")) {
    throw new Error(`Read-after-write verification failed for ${relative}`);
  }
  console.log(`Patched Kotlin isEmpty() call: ${relative}`);
}
