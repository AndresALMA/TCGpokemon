import { execFileSync } from 'node:child_process';
import { readdir, readFile, writeFile } from 'node:fs/promises';
import { dirname, relative, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';

const scriptDirectory = dirname(fileURLToPath(import.meta.url));
const repositoryRoot = resolve(scriptDirectory, '..');
const manifestDirectory = resolve(
  repositoryRoot,
  'BE/src/main/resources/card-certification',
);
const registryPath = resolve(
  repositoryRoot,
  'BE/src/main/java/ar/edu/utn/frc/tup/piii/engine/effects/registry/EffectRegistryFactory.java',
);
const testRoot = resolve(repositoryRoot, 'BE/src/test/java');
const outputPath = resolve(
  repositoryRoot,
  'docs/card-certification/2026-06-07-implementation-baseline.json',
);
const sourceCommits = ['b2c0220', 'c4d3f53', 'f1ccc9f'];
const manifestNames = ['xy1.json', 'bw10.json', 'sv3pt5.json'];
const cardIdPattern = /\b(?:xy1|bw10|sv3pt5)-[A-Za-z0-9]+\b/g;

function normalizePath(path) {
  return relative(repositoryRoot, path).split(sep).join('/');
}

async function listFiles(directory, suffix) {
  const entries = await readdir(directory, { withFileTypes: true });
  const files = [];
  for (const entry of entries) {
    const entryPath = resolve(directory, entry.name);
    if (entry.isDirectory()) {
      files.push(...await listFiles(entryPath, suffix));
    } else if (entry.name.endsWith(suffix)) {
      files.push(entryPath);
    }
  }
  return files.sort();
}

async function loadManifestCards() {
  const cards = [];
  for (const manifestName of manifestNames) {
    const manifest = JSON.parse(
      await readFile(resolve(manifestDirectory, manifestName), 'utf8'),
    );
    cards.push(...manifest.cards);
  }

  if (cards.length !== 462) {
    throw new Error(`Expected 462 manifest cards, received ${cards.length}`);
  }
  const ids = cards.map((card) => card.cardId);
  if (new Set(ids).size !== ids.length) {
    throw new Error('Duplicate card IDs found across certification manifests');
  }
  return cards;
}

function parseRegistry(source) {
  const registrations = [];
  const patterns = [
    {
      type: 'ATTACK',
      regex: /\.registerAttack\(\s*"([^"]+)"\s*,\s*"([^"]+)"/g,
      key: (cardId, detail) => `ATTACK:${cardId}:${detail}`,
    },
    {
      type: 'TRAINER',
      regex: /\.registerTrainer\(\s*"([^"]+)"/g,
      key: (cardId) => `TRAINER:${cardId}`,
    },
    {
      type: 'ABILITY',
      regex: /\.registerAbility\(\s*"([^"]+)"/g,
      key: (cardId) => `ABILITY:${cardId}`,
    },
    {
      type: 'PASSIVE',
      regex: /\.registerPassive\(\s*"([^"]+)"/g,
      key: (cardId) => `PASSIVE:${cardId}`,
    },
  ];

  for (const pattern of patterns) {
    for (const match of source.matchAll(pattern.regex)) {
      registrations.push({
        type: pattern.type,
        cardId: match[1],
        detail: match[2] ?? null,
        key: pattern.key(match[1], match[2]),
      });
    }
  }

  const seen = new Set();
  const duplicates = [];
  for (const registration of registrations) {
    if (seen.has(registration.key)) {
      duplicates.push(registration.key);
    }
    seen.add(registration.key);
  }
  if (duplicates.length > 0) {
    throw new Error(`Duplicate effect registrations: ${duplicates.join(', ')}`);
  }
  return registrations;
}

async function discoverTestEvidence() {
  const evidence = new Map();
  for (const filePath of await listFiles(testRoot, '.java')) {
    const source = await readFile(filePath, 'utf8');
    const cardIds = new Set(source.match(cardIdPattern) ?? []);
    if (cardIds.size === 0) continue;

    const normalized = normalizePath(filePath);
    const integration = normalized.includes('/integration/')
      || normalized.endsWith('IntegrationTest.java');
    for (const cardId of cardIds) {
      const current = evidence.get(cardId) ?? {
        contractTestFiles: [],
        integrationTestFiles: [],
      };
      const target = integration
        ? current.integrationTestFiles
        : current.contractTestFiles;
      target.push(normalized);
      evidence.set(cardId, current);
    }
  }
  return evidence;
}

function discoverCommitEvidence() {
  const evidence = new Map();
  for (const commit of sourceCommits) {
    execFileSync('git', ['show', '--name-only', '--format=', commit], {
      cwd: repositoryRoot,
      encoding: 'utf8',
    });
    const patch = execFileSync('git', ['show', '--format=', commit], {
      cwd: repositoryRoot,
      encoding: 'utf8',
      maxBuffer: 20 * 1024 * 1024,
    });
    for (const cardId of new Set(patch.match(cardIdPattern) ?? [])) {
      const commits = evidence.get(cardId) ?? [];
      commits.push(commit);
      evidence.set(cardId, commits);
    }
  }
  return evidence;
}

function hasNoSpecialEffect(card) {
  const lines = card.source.printedText.split(/\r?\n/);
  const hasRulesOrAbilities = lines.some(
    (line) => line.startsWith('Rule:') || line.startsWith('Ability -'),
  );
  if (hasRulesOrAbilities) return false;

  const attackLines = lines.filter((line) => line.startsWith('Attack -'));
  return attackLines.every((line) => {
    const afterCost = line.slice(line.lastIndexOf(']') + 1).trim();
    return afterCost === '' || /^\d+$/.test(afterCost);
  });
}

function assess(card, registrationCount, tests) {
  if (card.status === 'CERTIFIED') {
    return 'CERTIFIED';
  }
  const contractCount = tests.contractTestFiles.length;
  const integrationCount = tests.integrationTestFiles.length;
  if (registrationCount > 0 && contractCount > 0) {
    return 'IMPLEMENTED_NOT_CERTIFIED';
  }
  if (registrationCount > 0 || contractCount > 0 || integrationCount > 0) {
    return 'PARTIALLY_IMPLEMENTED';
  }
  if (hasNoSpecialEffect(card)) {
    return 'NO_SPECIAL_EFFECT_EXPECTED';
  }
  return 'NO_IMPLEMENTATION_EVIDENCE';
}

function countByAssessment(cards) {
  const counts = {};
  for (const card of cards) {
    counts[card.assessment] = (counts[card.assessment] ?? 0) + 1;
  }
  return counts;
}

async function buildReport() {
  const manifestCards = await loadManifestCards();
  const manifestIds = new Set(manifestCards.map((card) => card.cardId));
  const registrations = parseRegistry(await readFile(registryPath, 'utf8'));
  const unknownRegistrations = registrations
    .filter((registration) => !manifestIds.has(registration.cardId))
    .filter((registration) => registration.cardId !== 'xy1-11-ex')
    .map((registration) => registration.key);
  if (unknownRegistrations.length > 0) {
    throw new Error(
      `Registered card IDs missing from manifests: ${unknownRegistrations.join(', ')}`,
    );
  }

  const registrationsByCard = new Map();
  for (const registration of registrations) {
    const current = registrationsByCard.get(registration.cardId) ?? [];
    current.push(registration);
    registrationsByCard.set(registration.cardId, current);
  }

  const testEvidence = await discoverTestEvidence();
  const commitEvidence = discoverCommitEvidence();
  const cards = manifestCards
    .map((card) => {
      const tests = testEvidence.get(card.cardId) ?? {
        contractTestFiles: [],
        integrationTestFiles: [],
      };
      const cardRegistrations = registrationsByCard.get(card.cardId) ?? [];
      return {
        cardId: card.cardId,
        setId: card.setId,
        name: card.name,
        status: card.status,
        hasRegistryEntry: cardRegistrations.length > 0,
        registryEntries: cardRegistrations.map(({ type, detail }) => ({
          type,
          detail,
        })),
        contractTestFiles: [...new Set(tests.contractTestFiles)].sort(),
        integrationTestFiles: [...new Set(tests.integrationTestFiles)].sort(),
        sourceCommits: [...new Set(commitEvidence.get(card.cardId) ?? [])],
        assessment: assess(card, cardRegistrations.length, tests),
      };
    })
    .sort((left, right) => left.cardId.localeCompare(right.cardId, undefined, {
      numeric: true,
    }));

  if (cards.length !== 462 || new Set(cards.map((card) => card.cardId)).size !== 462) {
    throw new Error('Baseline report does not contain every manifest card exactly once');
  }
  return {
    schemaVersion: '1.0',
    generatedAt: '2026-06-07',
    sourceCommits,
    summary: {
      totalCards: cards.length,
      certifiedCards: cards.filter((card) => card.status === 'CERTIFIED').length,
      registeredCards: cards.filter((card) => card.hasRegistryEntry).length,
      cardsWithContractTests: cards.filter(
        (card) => card.contractTestFiles.length > 0,
      ).length,
      cardsWithIntegrationTests: cards.filter(
        (card) => card.integrationTestFiles.length > 0,
      ).length,
      assessments: countByAssessment(cards),
    },
    cards,
  };
}

async function main() {
  const serialized = `${JSON.stringify(await buildReport(), null, 2)}\n`;
  if (process.argv.includes('--check')) {
    const committed = await readFile(outputPath, 'utf8');
    if (committed !== serialized) {
      throw new Error(
        'Card certification baseline is stale. Run the auditor without --check.',
      );
    }
    const certified = JSON.parse(serialized).summary.certifiedCards;
    console.log(`Card certification baseline is current: 462 cards, ${certified} CERTIFIED`);
    return;
  }

  await writeFile(outputPath, serialized, 'utf8');
  const certified = JSON.parse(serialized).summary.certifiedCards;
  console.log(`Wrote card certification baseline: 462 cards, ${certified} CERTIFIED`);
}

await main();
