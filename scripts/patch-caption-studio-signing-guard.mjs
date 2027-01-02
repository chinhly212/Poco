import fs from "node:fs";
import path from "node:path";

const root = path.resolve(process.argv[2] || "vendor/caption-studio");
const target = path.join(root, "android/app/build.gradle");
const source = fs.readFileSync(target, "utf8");

const oldCondition = "if (task.name.toLowerCase().contains('release')) {";
const newCondition = "if (task.name.toLowerCase().contains('release') && (task.name.toLowerCase().startsWith('validatesigning') || task.name.toLowerCase().startsWith('sign'))) {";
const oldCount = source.split(oldCondition).length - 1;
const shouldRequireSigning = name => {
  const normalized = name.toLowerCase();
  return normalized.includes("release") &&
    (normalized.startsWith("validatesigning") || normalized.startsWith("sign"));
};
const taskCases = [
  ["createBundleReleaseJsAndAssets", false],
  ["assembleRelease", false],
  ["validateSigningRelease", true],
  ["signReleaseBundle", true],
];
for (const [name, expected] of taskCases) {
  if (shouldRequireSigning(name) !== expected) {
    throw new Error(`Signing guard regression for task ${name}; expected ${expected}. No file changed.`);
  }
}
const newCount = source.split(newCondition).length - 1;

if (oldCount === 0 && newCount === 1) {
  console.log("Release signing guard already restricted to actual signing tasks.");
  process.exit(0);
}
if (oldCount !== 1 || newCount !== 0) {
  throw new Error(`Expected exactly one broad release-task guard; found old=${oldCount}, new=${newCount}. No file changed.`);
}

const updated = source.replace(oldCondition, newCondition);
fs.writeFileSync(target, updated, "utf8");
const verified = fs.readFileSync(target, "utf8");
if (!verified.includes(newCondition) || verified.includes(oldCondition)) {
  throw new Error("Release signing guard narrowing failed read-after-write verification.");
}
if (!verified.includes("Caption Studio release signing credentials are missing")) {
  throw new Error("Expected release-signing credential guard body was not preserved.");
}
console.log("Verified signing-task matching: JS bundle/assemble tasks are exempt; validateSigning/signRelease tasks remain protected.");
