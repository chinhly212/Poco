import { readFile, writeFile } from "node:fs/promises";
import { resolve } from "node:path";

const projectRoot = resolve(process.argv[2] ?? "vendor/caption-studio");
const packagePath = resolve(projectRoot, "package.json");
const appConfigPath = resolve(projectRoot, "app.json");

const packageJson = JSON.parse(await readFile(packagePath, "utf8"));
const appConfig = JSON.parse(await readFile(appConfigPath, "utf8"));

packageJson.devDependencies ??= {};
packageJson.devDependencies["expo-brownfield"] = "~57.0.26";

appConfig.expo ??= {};
appConfig.expo.plugins ??= [];
const brownfieldConfig = [
  "expo-brownfield",
  {
    android: {
      group: "com.contentautomation",
      libraryName: "captionstudio",
      package: "com.contentautomation.captionstudio",
      version: "1.0.0"
    }
  }
];
const pluginIndex = appConfig.expo.plugins.findIndex((plugin) =>
  plugin === "expo-brownfield" ||
  (Array.isArray(plugin) && plugin[0] === "expo-brownfield")
);
if (pluginIndex >= 0) appConfig.expo.plugins[pluginIndex] = brownfieldConfig;
else appConfig.expo.plugins.push(brownfieldConfig);

await writeFile(packagePath, JSON.stringify(packageJson, null, 2) + "\n");
await writeFile(appConfigPath, JSON.stringify(appConfig, null, 2) + "\n");

console.log("Caption Studio Brownfield configuration prepared.");
console.log("Dependency: expo-brownfield ~57.0.26");
console.log("Android artifact: com.contentautomation:captionstudio:1.0.0");
