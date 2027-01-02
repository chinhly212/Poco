import fs from "node:fs";
import path from "node:path";

const root = path.resolve(process.argv[2] || "vendor/caption-studio");
const mediaPath = path.join(root, "src/services/media-import.ts");
const workflowsPath = path.join(root, "src/services/project-workflows.ts");
const layoutPath = path.join(root, "src/app/_layout.tsx");
const routePath = path.join(root, "src/app/import.tsx");

function replaceExactly(source, before, after, label) {
  const count = source.split(before).length - 1;
  if (count !== 1) {
    if (count === 0 && source.includes(after)) return source;
    throw new Error(`${label}: expected one source anchor, found ${count}. No write performed.`);
  }
  return source.replace(before, after);
}

let media = fs.readFileSync(mediaPath, "utf8");
const start = media.indexOf("export async function pickLinkedVideos(");
const end = media.indexOf("\nexport async function pickAndStoreImage(", start);
if (start < 0 || end < 0) throw new Error("Could not locate the complete pickLinkedVideos function.");
const oldFunction = media.slice(start, end);
const newFunction = `export type LinkedVideoAssetInput = {
  uri: string;
  name: string;
  mimeType?: string | null;
  size?: number | null;
};

export async function pickLinkedVideos(
  projectId: string,
  onProgress?: (progress: MediaImportProgress) => void,
  providedAssets?: readonly LinkedVideoAssetInput[],
): Promise<ProjectVideoSource[] | null> {
  await requireFreeSpace(MIN_IMPORT_HEADROOM_BYTES, 'import a video');
  const result = providedAssets ? null : await CaptionMedia.pickVideoDocuments(true);
  if (!providedAssets && result?.canceled) return null;
  const assets = providedAssets ?? result?.assets ?? [];
  if (assets.length === 0) throw new Error('No videos were provided for import.');

  onProgress?.({
    stage: 'loading',
    completed: 0,
    total: assets.length,
    detail: `Preparing ${assets.length === 1 ? 'your video' : `${assets.length} videos`}`,
  });
  const sources: ProjectVideoSource[] = [];
  const persistedUris = assets.map((asset) => asset.uri);
  try {
    for (let index = 0; index < assets.length; index += 1) {
      const asset = assets[index];
      const sourceId = `source-${Date.now()}-${Math.random().toString(36).slice(2, 10)}-${index}`;
      onProgress?.({
        stage: 'loading',
        completed: index,
        total: assets.length,
        detail: `Loading video ${index + 1} of ${assets.length}`,
      });
      const info = await probeVideoForImport(asset.uri, asset.name);
      if (info.durationMs < MINIMUM_CLIP_TIMELINE_MS) {
        throw new Error(`${asset.name} is shorter than ${MINIMUM_CLIP_TIMELINE_MS / 1000} seconds and cannot be edited reliably.`);
      }
      const thumbnailUri = await generateProjectThumbnail(projectId, sourceId, asset.uri);
      const previewUri = await ensureProjectVideoPreview({
        projectId,
        source: { id: sourceId, uri: asset.uri, durationMs: info.durationMs, width: info.width, height: info.height },
        onPreparing: () => onProgress?.({
          stage: 'loading',
          completed: index,
          total: assets.length,
          detail: `Optimizing video ${index + 1} of ${assets.length} for smooth editing`,
        }),
      });
      sources.push({
        id: sourceId,
        uri: asset.uri,
        previewUri,
        storageMode: 'linked',
        thumbnailUri,
        displayName: asset.name,
        mimeType: asset.mimeType ?? undefined,
        sizeBytes: asset.size ?? undefined,
        durationMs: info.durationMs,
        width: info.width,
        height: info.height,
        rotation: info.rotation,
        frameRate: info.frameRate,
      });
      onProgress?.({
        stage: 'loading',
        completed: index + 1,
        total: assets.length,
        detail: `Loaded video ${index + 1} of ${assets.length}`,
      });
    }
  } catch (error) {
    await Promise.allSettled([
      deleteProjectOwnedFiles(
        projectId,
        sources.flatMap((source) => [source.thumbnailUri, source.previewUri]).filter((uri): uri is string => Boolean(uri)),
      ),
      releaseReadPermissions(persistedUris),
    ]);
    throw error;
  }
  return sources;
}`;

if (oldFunction !== newFunction) {
  media = media.slice(0, start) + newFunction + media.slice(end);
  fs.writeFileSync(mediaPath, media, "utf8");
}
const verifiedMedia = fs.readFileSync(mediaPath, "utf8");
if (!verifiedMedia.includes("providedAssets?: readonly LinkedVideoAssetInput[]") ||
    !verifiedMedia.includes("const assets = providedAssets ?? result?.assets ?? [];")) {
  throw new Error("Direct video asset import verification failed.");
}

let workflows = fs.readFileSync(workflowsPath, "utf8");
workflows = replaceExactly(
  workflows,
  "  type MediaImportProgress,\n} from '@/services/media-import';",
  "  type MediaImportProgress,\n  type LinkedVideoAssetInput,\n} from '@/services/media-import';",
  "project-workflows media import type",
);
const importAnchor = `export type EditorMediaLedger = {
  owned: ProjectOwnedAssetLedger;
  linked: LinkedMediaPermissionLedger;
};`;
const newImportFunction = `export async function importVideoProjectFromAsset(
  asset: LinkedVideoAssetInput,
  onProgress?: (progress: MediaImportProgress) => void,
): Promise<CaptionProject> {
  if (!asset.uri.trim()) throw new Error('The selected video URI is empty.');
  const importedAt = Date.now();
  const projectId = `project-${importedAt}-${nextProjectSequence++}`;
  const sources = await pickLinkedVideos(projectId, onProgress, [asset]);
  if (!sources || sources.length === 0) throw new Error('The selected video could not be imported.');
  const project = createCaptionProject({
    id: projectId,
    name: humanVideoName(sources[0].displayName, importedAt),
    sources,
  });
  onProgress?.({ stage: 'saving', completed: sources.length, total: sources.length, detail: 'Saving your draft' });
  try {
    await saveProject(project);
  } catch (error) {
    await runBestEffortCleanup('failed project import', [
      deleteProjectFiles(project.id),
      releaseReadPermissions(sources.map((source) => source.uri)),
    ]);
    throw error;
  }
  return project;
}

${importAnchor}`;
if (!workflows.includes("export async function importVideoProjectFromAsset(")) {
  workflows = replaceExactly(workflows, importAnchor, newImportFunction, "project import workflow");
}
fs.writeFileSync(workflowsPath, workflows, "utf8");
const verifiedWorkflows = fs.readFileSync(workflowsPath, "utf8");
if (!verifiedWorkflows.includes("export async function importVideoProjectFromAsset(") ||
    !verifiedWorkflows.includes("pickLinkedVideos(projectId, onProgress, [asset])")) {
  throw new Error("Project creation and SQLite persistence entry point verification failed.");
}

let layout = fs.readFileSync(layoutPath, "utf8");
const screenAnchor = "      <Stack.Screen name=\"index\" options={{ title: 'Caption Studio' }} />";
if (!layout.includes('<Stack.Screen name="import"')) {
  layout = replaceExactly(
    layout,
    screenAnchor,
    screenAnchor + "\\n      <Stack.Screen name=\\"import\\" options={{ headerShown: false }} />",
    "Expo Router import route registration",
  );
}
fs.writeFileSync(layoutPath, layout, "utf8");
const verifiedLayout = fs.readFileSync(layoutPath, "utf8");
if (!verifiedLayout.includes('<Stack.Screen name="import" options={{ headerShown: false }} />')) {
  throw new Error("Import route registration verification failed.");
}

const route = `import { useEffect, useRef } from 'react';
import { ActivityIndicator, Alert, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';

import { chrome } from '@/lib/ui-theme';
import { importVideoProjectFromAsset } from '@/services/project-workflows';

export default function ImportRoute() {
  const params = useLocalSearchParams<{
    uri?: string;
    name?: string;
    mimeType?: string;
    size?: string;
  }>();
  const started = useRef(false);

  useEffect(() => {
    if (started.current) return;
    started.current = true;

    const uri = typeof params.uri === 'string' ? params.uri : '';
    if (!uri.trim()) {
      Alert.alert('Cannot import video', 'The selected video URI was not received from LUNO.');
      router.replace('/');
      return;
    }

    const size = typeof params.size === 'string' ? Number(params.size) : undefined;
    void importVideoProjectFromAsset({
      uri,
      name: typeof params.name === 'string' && params.name.trim() ? params.name : 'video.mp4',
      mimeType: typeof params.mimeType === 'string' ? params.mimeType : null,
      size: size !== undefined && Number.isFinite(size) && size > 0 ? size : null,
    })
      .then((project) => router.replace({ pathname: '/editor', params: { projectId: project.id } }))
      .catch((error: unknown) => {
        Alert.alert(
          'Could not import video',
          error instanceof Error ? error.message : 'The selected video could not be imported.',
        );
        router.replace('/');
      });
  }, [params.mimeType, params.name, params.size, params.uri]);

  return (
    <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center', backgroundColor: chrome.background }}>
      <ActivityIndicator color={chrome.accent} size="large" />
    </View>
  );
}
`;

if (!fs.existsSync(routePath)) {
  fs.writeFileSync(routePath, route, "utf8");
} else {
  const existingRoute = fs.readFileSync(routePath, "utf8");
  if (!existingRoute.includes("importVideoProjectFromAsset")) {
    throw new Error("An existing import route is present but does not match the expected implementation.");
  }
}
const verifiedRoute = fs.readFileSync(routePath, "utf8");
if (!verifiedRoute.includes("router.replace({ pathname: '/editor', params: { projectId: project.id } })")) {
  throw new Error("Import route does not navigate to the original Editor with the saved projectId.");
}

console.log("CAPTION_STUDIO_HOST_IMPORT_PATCH_OK");
console.log("Verified: external video URI -> linked media import -> SQLite project save -> original /editor?projectId route.");
