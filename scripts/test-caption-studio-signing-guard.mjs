import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { spawnSync } from "node:child_process";

const repoRoot = path.resolve(".");
const patchScript = path.join(repoRoot, "scripts/patch-caption-studio-signing-guard.mjs");
const fixtureRoot = fs.mkdtempSync(path.join(os.tmpdir(), "luno-signing-guard-"));
const gradleFile = path.join(fixtureRoot, "android/app/build.gradle");
const broad = "if (task.name.toLowerCase().contains('release')) {";
const narrowed = "if (task.name.toLowerCase().contains('release') && (task.name.toLowerCase().startsWith('validatesigning') || task.name.toLowerCase().startsWith('sign'))) {";
const fixture = `
tasks.configureEach { task ->
    ${broad}
        throw new GradleException("Caption Studio release signing credentials are missing")
    }
}
`;

try {
  fs.mkdirSync(path.dirname(gradleFile), { recursive: true });
  fs.writeFileSync(gradleFile, fixture, "utf8");

  const first = spawnSync(process.execPath, [patchScript, fixtureRoot], { encoding: "utf8" });
  if (first.status !== 0) {
    throw new Error("First patch invocation failed: " + first.stderr + first.stdout);
  }
  const patched = fs.readFileSync(gradleFile, "utf8");
  if (!patched.includes(narrowed) || patched.includes(broad)) {
    throw new Error("Patch did not produce the expected narrow signing guard.");
  }

  const second = spawnSync(process.execPath, [patchScript, fixtureRoot], { encoding: "utf8" });
  if (second.status !== 0) {
    throw new Error("Idempotency invocation failed: " + second.stderr + second.stdout);
  }
  const afterSecond = fs.readFileSync(gradleFile, "utf8");
  if (afterSecond !== patched) {
    throw new Error("Second invocation unexpectedly changed the patched fixture.");
  }

  console.log("SIGNING_GUARD_PATCH_TEST_OK: transformation and idempotency verified.");
} finally {
  fs.rmSync(fixtureRoot, { recursive: true, force: true });
}
