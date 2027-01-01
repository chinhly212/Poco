import fs from "node:fs";
import path from "node:path";

const root = path.resolve(process.argv[2] || "vendor/caption-studio");
const target = path.join(root, "scripts/configure-react-native-source.js");
const source = fs.readFileSync(target, "utf8");
const allowedStart = source.indexOf("const allowed =");
const allowedEnd = source.indexOf(";", allowedStart);
if (allowedStart < 0 || allowedEnd < 0) throw new Error("Validator declaration not found.");

const allowed = source.slice(allowedStart, allowedEnd);
if (allowed.includes("brownfieldPluginsPath")) {
  console.log("Brownfield includeBuild validator patch already applied.");
} else {
  const pattern = /expoAutolinking[^\r\n|]*reactNativeGradlePlugin\|/;
  const matches = source.match(pattern);
  if (!matches || matches.length !== 1) {
    throw new Error("Could not uniquely locate Expo autolinking validator alternative. No file changed.");
  }
  const updated = source.replace(pattern, value => value + "brownfieldPluginsPath|");
  fs.writeFileSync(target, updated, "utf8");
  const verified = fs.readFileSync(target, "utf8");
  if (!verified.includes(matches[0] + "brownfieldPluginsPath|")) {
    throw new Error("Validator patch verification failed.");
  }
  console.log("Allowed Expo Brownfield's generated brownfieldPluginsPath includeBuild.");
}
