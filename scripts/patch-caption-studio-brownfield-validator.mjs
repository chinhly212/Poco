import fs from "node:fs";
import path from "node:path";

const root = path.resolve(process.argv[2] || "vendor/caption-studio");
const target = path.join(root, "scripts/configure-react-native-source.js");
const source = fs.readFileSync(target, "utf8");
const oldToken = "expoAutolinking\\\\.reactNativeGradlePlugin|";
const newToken = oldToken + "brownfieldPluginsPath|";

if (source.includes(newToken)) {
  console.log("Brownfield includeBuild validator patch already applied.");
} else {
  const count = source.split(oldToken).length - 1;
  if (count !== 1) {
    throw new Error(`Expected exactly one validator token; found ${count}. No file changed.`);
  }
  fs.writeFileSync(target, source.replace(oldToken, newToken), "utf8");
  const verified = fs.readFileSync(target, "utf8");
  if (!verified.includes(newToken)) {
    throw new Error("Validator patch verification failed.");
  }
  console.log("Allowed Expo Brownfield's generated brownfieldPluginsPath includeBuild.");
}
