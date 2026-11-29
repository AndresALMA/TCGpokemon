// Fusiona los clips Walking/Big_Wave_Hello/Boom_Dance del export de Meshy AI
// (mismo mesh+skin, una animación por archivo) en un único GLB con 3 tracks
// nombrados: idle, greet, victory. Ver docs/MASCOTAS_3D_PLAN.md (Fase 1, paso 2).
import { NodeIO } from '@gltf-transform/core';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const SRC_DIR = path.join(
  __dirname,
  '..',
  'assets-source',
  'pets',
  'mewtwo',
);
const OUT_PATH = path.join(
  __dirname,
  '..',
  'public',
  'assets',
  'ptcgl',
  'pets',
  'mewtwo.glb',
);

const CLIPS = [
  { file: 'Meshy_AI_Emerald_Serpent_biped_Animation_Walking_withSkin.glb', name: 'idle' },
  { file: 'Meshy_AI_Emerald_Serpent_biped_Animation_Big_Wave_Hello_withSkin.glb', name: 'greet' },
  { file: 'Meshy_AI_Emerald_Serpent_biped_Animation_Boom_Dance_withSkin.glb', name: 'victory' },
];

const io = new NodeIO();

const baseDoc = await io.read(path.join(SRC_DIR, CLIPS[0].file));
const baseRoot = baseDoc.getRoot();

// Mapa nombre de nodo -> Node en el documento base (mismo esqueleto en todos los exports).
const baseNodesByName = new Map();
for (const node of baseRoot.listNodes()) {
  baseNodesByName.set(node.getName(), node);
}

// Renombra el clip de Walking (ya presente en el doc base) a "idle".
baseRoot.listAnimations()[0]?.setName(CLIPS[0].name);

for (const clip of CLIPS.slice(1)) {
  const doc = await io.read(path.join(SRC_DIR, clip.file));
  const srcAnimation = doc.getRoot().listAnimations()[0];
  if (!srcAnimation) {
    throw new Error(`No animation found in ${clip.file}`);
  }

  const dstAnimation = baseDoc.createAnimation(clip.name);

  for (const srcChannel of srcAnimation.listChannels()) {
    const srcSampler = srcChannel.getSampler();
    const srcTargetNode = srcChannel.getTargetNode();
    if (!srcSampler || !srcTargetNode) continue;

    const dstTargetNode = baseNodesByName.get(srcTargetNode.getName());
    if (!dstTargetNode) {
      throw new Error(
        `Node "${srcTargetNode.getName()}" from ${clip.file} not found in base skeleton`,
      );
    }

    const inputAccessor = srcSampler.getInput();
    const outputAccessor = srcSampler.getOutput();
    if (!inputAccessor || !outputAccessor) continue;

    const dstInput = baseDoc
      .createAccessor()
      .setType(inputAccessor.getType())
      .setArray(inputAccessor.getArray());
    const dstOutput = baseDoc
      .createAccessor()
      .setType(outputAccessor.getType())
      .setArray(outputAccessor.getArray());

    const dstSampler = baseDoc
      .createAnimationSampler()
      .setInput(dstInput)
      .setOutput(dstOutput)
      .setInterpolation(srcSampler.getInterpolation());

    dstAnimation.addSampler(dstSampler);

    const dstChannel = baseDoc
      .createAnimationChannel()
      .setTargetNode(dstTargetNode)
      .setTargetPath(srcChannel.getTargetPath())
      .setSampler(dstSampler);

    dstAnimation.addChannel(dstChannel);
  }
}

await io.write(OUT_PATH, baseDoc);
console.log(`Merged ${CLIPS.length} clips -> ${OUT_PATH}`);
