import {
  DECK_STYLE_OPTIONS,
  DECK_STYLE_STORAGE_KEY,
  DEFAULT_DECK_STYLE_KEY,
} from './deck-style-options';

describe('deck-style-options', () => {
  it('DECK_STYLE_OPTIONS has at least 1 entry', () => {
    expect(DECK_STYLE_OPTIONS.length).toBeGreaterThan(0);
  });

  it('each option has key, name, and imageUrl', () => {
    for (const opt of DECK_STYLE_OPTIONS) {
      expect(typeof opt.key).toBe('string');
      expect(typeof opt.name).toBe('string');
      expect(typeof opt.imageUrl).toBe('string');
    }
  });

  it('DECK_STYLE_STORAGE_KEY is a non-empty string', () => {
    expect(typeof DECK_STYLE_STORAGE_KEY).toBe('string');
    expect(DECK_STYLE_STORAGE_KEY.length).toBeGreaterThan(0);
  });

  it('DEFAULT_DECK_STYLE_KEY is a non-empty string', () => {
    expect(typeof DEFAULT_DECK_STYLE_KEY).toBe('string');
    expect(DEFAULT_DECK_STYLE_KEY.length).toBeGreaterThan(0);
  });

  it('first option key is mazoPredeterminado', () => {
    expect(DECK_STYLE_OPTIONS[0].key).toBe('mazoPredeterminado');
  });
});
