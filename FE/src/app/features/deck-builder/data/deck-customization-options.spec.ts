import {
  DECK_CUSTOMIZATION_CATEGORIES,
  DEFAULT_DECK_CUSTOMIZATION_SELECTION,
  DECK_CUSTOMIZATION_STORAGE_KEY,
  DRAFT_DECK_CUSTOMIZATION_KEY,
  getCustomizationCategory,
  getCustomizationOption,
  loadDeckCustomizationOverrides,
  saveDeckCustomizationOverrides,
} from './deck-customization-options';

describe('deck-customization-options', () => {
  describe('DECK_CUSTOMIZATION_CATEGORIES', () => {
    it('has exactly 3 categories', () => {
      expect(DECK_CUSTOMIZATION_CATEGORIES.length).toBe(3);
    });

    it('first category is deckBox', () => {
      expect(DECK_CUSTOMIZATION_CATEGORIES[0].key).toBe('deckBox');
    });

    it('second category is sleeve', () => {
      expect(DECK_CUSTOMIZATION_CATEGORIES[1].key).toBe('sleeve');
    });

    it('third category is coin', () => {
      expect(DECK_CUSTOMIZATION_CATEGORIES[2].key).toBe('coin');
    });

    it('each category has options with key, name and imageUrl', () => {
      for (const cat of DECK_CUSTOMIZATION_CATEGORIES) {
        expect(cat.options.length).toBeGreaterThan(0);
        const first = cat.options[0];
        expect(typeof first.key).toBe('string');
        expect(typeof first.name).toBe('string');
        expect(typeof first.imageUrl).toBe('string');
      }
    });

    it('coin options do not include invalid coin files', () => {
      const coinCat = DECK_CUSTOMIZATION_CATEGORIES.find((c) => c.key === 'coin')!;
      const keys = coinCat.options.map((o) => o.key);
      expect(keys).not.toContain('CN_Mew');
      expect(keys).not.toContain('CN_Energy');
    });
  });

  describe('DEFAULT_DECK_CUSTOMIZATION_SELECTION', () => {
    it('has deckBox, sleeve and coin keys', () => {
      expect(typeof DEFAULT_DECK_CUSTOMIZATION_SELECTION.deckBox).toBe('string');
      expect(typeof DEFAULT_DECK_CUSTOMIZATION_SELECTION.sleeve).toBe('string');
      expect(typeof DEFAULT_DECK_CUSTOMIZATION_SELECTION.coin).toBe('string');
    });
  });

  describe('constants', () => {
    it('DECK_CUSTOMIZATION_STORAGE_KEY is a non-empty string', () => {
      expect(typeof DECK_CUSTOMIZATION_STORAGE_KEY).toBe('string');
      expect(DECK_CUSTOMIZATION_STORAGE_KEY.length).toBeGreaterThan(0);
    });

    it('DRAFT_DECK_CUSTOMIZATION_KEY is a non-empty string', () => {
      expect(typeof DRAFT_DECK_CUSTOMIZATION_KEY).toBe('string');
      expect(DRAFT_DECK_CUSTOMIZATION_KEY.length).toBeGreaterThan(0);
    });
  });

  describe('getCustomizationCategory', () => {
    it('returns deckBox category', () => {
      const cat = getCustomizationCategory('deckBox');
      expect(cat.key).toBe('deckBox');
    });

    it('returns sleeve category', () => {
      expect(getCustomizationCategory('sleeve').key).toBe('sleeve');
    });

    it('returns coin category', () => {
      expect(getCustomizationCategory('coin').key).toBe('coin');
    });
  });

  describe('getCustomizationOption', () => {
    it('returns first deckBox option when key is not found', () => {
      const first = DECK_CUSTOMIZATION_CATEGORIES[0].options[0];
      const opt = getCustomizationOption('deckBox', 'non-existent-key');
      expect(opt).toBe(first);
    });

    it('resolves deckBox alias "mazoPredeterminado"', () => {
      const opt = getCustomizationOption('deckBox', 'mazoPredeterminado');
      expect(opt.key).toBe('DB_TCGL-default_redblue-t');
    });

    it('resolves sleeve alias "default_blank"', () => {
      const opt = getCustomizationOption('sleeve', 'default_blank');
      expect(opt.key).toBe('CS_TCGL-default_blank-t');
    });

    it('resolves coin alias "pokeball"', () => {
      const opt = getCustomizationOption('coin', 'pokeball');
      expect(opt.key).toBe('CN_PokeBall_TCGL-default');
    });

    it('returns first option when optionKey is null', () => {
      const first = DECK_CUSTOMIZATION_CATEGORIES[0].options[0];
      const opt = getCustomizationOption('deckBox', null);
      expect(opt).toBe(first);
    });

    it('returns option by exact key when no alias matches', () => {
      const sleeveCat = DECK_CUSTOMIZATION_CATEGORIES[1];
      const target = sleeveCat.options[0];
      const opt = getCustomizationOption('sleeve', target.key);
      expect(opt.key).toBe(target.key);
    });
  });

  describe('loadDeckCustomizationOverrides / saveDeckCustomizationOverrides', () => {
    afterEach(() => localStorage.removeItem(DECK_CUSTOMIZATION_STORAGE_KEY));

    it('returns empty object when nothing is stored', () => {
      localStorage.removeItem(DECK_CUSTOMIZATION_STORAGE_KEY);
      expect(loadDeckCustomizationOverrides()).toEqual({});
    });

    it('saves and reloads overrides', () => {
      const overrides = { '5': { deckBox: 'a', sleeve: 'b', coin: 'c' } };
      saveDeckCustomizationOverrides(overrides);
      expect(loadDeckCustomizationOverrides()).toEqual(overrides);
    });

    it('returns {} when stored value is invalid JSON', () => {
      localStorage.setItem(DECK_CUSTOMIZATION_STORAGE_KEY, '{bad json}');
      expect(loadDeckCustomizationOverrides()).toEqual({});
    });
  });
});
