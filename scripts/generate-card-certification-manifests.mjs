import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const scriptDirectory = dirname(fileURLToPath(import.meta.url));
const repositoryRoot = resolve(scriptDirectory, '..');
const outputDirectory = resolve(
  repositoryRoot,
  'BE/src/main/resources/card-certification',
);
const overridesPath = resolve(
  scriptDirectory,
  'card-certification-overrides.json',
);

const checkedAt =
  process.env.CARD_CERTIFICATION_CHECKED_AT ?? '2026-06-07';
const apiKey = process.env.POKEMON_TCG_API_KEY;
const expectedCounts = new Map([
  ['xy1', 149],
  ['bw10', 105],
  ['sv3pt5', 207],
]);

async function requestJson(url) {
  const headers = apiKey ? { 'X-Api-Key': apiKey } : {};
  const response = await fetch(url, { headers });
  if (!response.ok) {
    throw new Error(
      `Pokemon TCG API request failed (${response.status}): ${url}`,
    );
  }
  return response.json();
}

async function fetchSet(setId) {
  const cards = [];
  let page = 1;
  let totalCount = Number.POSITIVE_INFINITY;

  while (cards.length < totalCount) {
    const url = new URL('https://api.pokemontcg.io/v2/cards');
    url.searchParams.set('q', `set.id:${setId}`);
    url.searchParams.set('page', String(page));
    url.searchParams.set('pageSize', '250');

    const payload = await requestJson(url);
    cards.push(...payload.data);
    totalCount = payload.totalCount;
    page += 1;
  }

  return cards;
}

function asLine(label, value) {
  if (value == null || value === '') {
    return null;
  }
  const normalized = Array.isArray(value) ? value.join(', ') : String(value);
  return `${label}: ${normalized}`;
}

function buildPrintedText(card) {
  const lines = [
    asLine('Name', card.name),
    asLine('Supertype', card.supertype),
    asLine('Subtypes', card.subtypes),
    asLine('HP', card.hp),
    asLine('Evolves from', card.evolvesFrom),
  ];

  for (const rule of card.rules ?? []) {
    lines.push(`Rule: ${rule}`);
  }
  for (const ability of card.abilities ?? []) {
    lines.push(
      `Ability - ${ability.name} (${ability.type ?? 'Ability'}): ${ability.text ?? ''}`,
    );
  }
  for (const attack of card.attacks ?? []) {
    const cost = (attack.cost ?? []).join(', ');
    const damage = attack.damage ? ` ${attack.damage}` : '';
    const text = attack.text ? `: ${attack.text}` : '';
    lines.push(`Attack - ${attack.name} [${cost}]${damage}${text}`);
  }
  for (const weakness of card.weaknesses ?? []) {
    lines.push(`Weakness: ${weakness.type} ${weakness.value}`);
  }
  for (const resistance of card.resistances ?? []) {
    lines.push(`Resistance: ${resistance.type} ${resistance.value}`);
  }

  lines.push(asLine('Retreat cost', card.retreatCost));

  return lines.filter(Boolean).join('\n');
}

function cardNumber(cardId) {
  const suffix = cardId.slice(cardId.lastIndexOf('-') + 1);
  const numeric = Number.parseInt(suffix, 10);
  return Number.isNaN(numeric) ? Number.MAX_SAFE_INTEGER : numeric;
}

function compareEntries(left, right) {
  return (
    cardNumber(left.cardId) - cardNumber(right.cardId) ||
    left.cardId.localeCompare(right.cardId)
  );
}

function toCertificationEntry(projectCardId, setId, sourceCard, expectedName) {
  if (expectedName && sourceCard.name !== expectedName) {
    throw new Error(
      `Override ${projectCardId} expected ${expectedName}, received ${sourceCard.name}`,
    );
  }

  return {
    cardId: projectCardId,
    setId,
    name: sourceCard.name,
    status: 'BLOCKED',
    source: {
      sourcePrintingId: sourceCard.id,
      apiUrl: `https://api.pokemontcg.io/v2/cards/${sourceCard.id}`,
      imageUrl: sourceCard.images?.large ?? sourceCard.images?.small,
      checkedAt,
      printedText: buildPrintedText(sourceCard),
      authorityUrls: [],
    },
    mechanics: [],
    evidence: {
      textVerified: false,
      rulingVerified: false,
      currentRulesVerified: false,
      contractTests: [],
      integrationTests: [],
      interactionTests: [],
    },
  };
}

async function loadOverrides() {
  return JSON.parse(await readFile(overridesPath, 'utf8'));
}

async function buildManifest(setId, overrides) {
  const officialCards = await fetchSet(setId);
  const entries = officialCards.map((card) =>
    toCertificationEntry(card.id, setId, card),
  );

  for (const override of overrides[setId] ?? []) {
    const sourceSetId = override.sourcePrintingId.slice(
      0,
      override.sourcePrintingId.lastIndexOf('-'),
    );
    const sourceSetCards = await fetchSet(sourceSetId);
    const sourceCard = sourceSetCards.find(
      (card) => card.id === override.sourcePrintingId,
    );
    if (!sourceCard) {
      const candidates = sourceSetCards
        .filter((card) => card.name === override.name)
        .map((card) => card.id);
      throw new Error(
        `Source printing ${override.sourcePrintingId} was not found; `
          + `${override.name} candidates in ${sourceSetId}: `
          + `${candidates.join(', ') || 'none'}`,
      );
    }
    entries.push(
      toCertificationEntry(
        override.cardId,
        setId,
        sourceCard,
        override.name,
      ),
    );
  }

  entries.sort(compareEntries);
  const expectedCount = expectedCounts.get(setId);
  if (entries.length !== expectedCount) {
    throw new Error(
      `${setId} expected ${expectedCount} cards, received ${entries.length}`,
    );
  }
  if (new Set(entries.map((entry) => entry.cardId)).size !== entries.length) {
    throw new Error(`${setId} contains duplicate project card IDs`);
  }
  for (const entry of entries) {
    if (!entry.source.imageUrl || !entry.source.printedText) {
      throw new Error(`Incomplete source data for ${entry.cardId}`);
    }
  }

  return {
    schemaVersion: '1.0',
    setId,
    cards: entries,
  };
}

async function main() {
  const overrides = await loadOverrides();
  await mkdir(outputDirectory, { recursive: true });

  let total = 0;
  for (const setId of expectedCounts.keys()) {
    const manifest = await buildManifest(setId, overrides);
    const outputPath = resolve(outputDirectory, `${setId}.json`);
    await writeFile(
      outputPath,
      `${JSON.stringify(manifest, null, 2)}\n`,
      'utf8',
    );
    total += manifest.cards.length;
    console.log(`${setId}: ${manifest.cards.length} BLOCKED cards`);
  }

  if (total !== 461) {
    throw new Error(`Expected 461 total cards, received ${total}`);
  }
  console.log(`total: ${total} BLOCKED cards`);
}

await main();
