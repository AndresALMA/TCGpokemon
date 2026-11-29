import { API } from './api';

describe('API constants', () => {
  it('ping is a non-empty string', () => {
    expect(typeof API.ping).toBe('string');
    expect(API.ping.length).toBeGreaterThan(0);
  });

  describe('auth', () => {
    it('checkEmail is a string', () => expect(typeof API.auth.checkEmail).toBe('string'));
    it('requestOtp is a string', () => expect(typeof API.auth.requestOtp).toBe('string'));
    it('verifyOtp is a string', () => expect(typeof API.auth.verifyOtp).toBe('string'));
    it('me is a string', () => expect(typeof API.auth.me).toBe('string'));
    it('logout is a string', () => expect(typeof API.auth.logout).toBe('string'));
  });

  describe('players', () => {
    it('base is a string', () => expect(typeof API.players.base).toBe('string'));
    it('byId(1) contains "1"', () => expect(API.players.byId(1)).toContain('1'));
    it('cosmetics(2) contains "2"', () => expect(API.players.cosmetics(2)).toContain('2'));
    it('unlockCosmetic(3) contains "3"', () => expect(API.players.unlockCosmetic(3)).toContain('3'));
  });

  describe('decks', () => {
    it('base is a string', () => expect(typeof API.decks.base).toBe('string'));
    it('byId(5) contains "5"', () => expect(API.decks.byId(5)).toContain('5'));
    it('byPlayer(7) contains "7"', () => expect(API.decks.byPlayer(7)).toContain('7'));
    it('visibility(8) contains "8"', () => expect(API.decks.visibility(8)).toContain('8'));
    it('customization(9) contains "9"', () => expect(API.decks.customization(9)).toContain('9'));
  });

  describe('games', () => {
    it('base is a string', () => expect(typeof API.games.base).toBe('string'));
    it('byId("g1") contains "g1"', () => expect(API.games.byId('g1')).toContain('g1'));
    it('join("g2") contains "g2"', () => expect(API.games.join('g2')).toContain('g2'));
    it('actions("g3") contains "g3"', () => expect(API.games.actions('g3')).toContain('g3'));
    it('log("g4") contains "g4"', () => expect(API.games.log('g4')).toContain('g4'));
    it('reconnect("g5") contains "g5"', () => expect(API.games.reconnect('g5')).toContain('g5'));
    it('matchmaking is a string', () => expect(typeof API.games.matchmaking).toBe('string'));
    it('joinByCode is a string', () => expect(typeof API.games.joinByCode).toBe('string'));
    it('history is a string', () => expect(typeof API.games.history).toBe('string'));
  });

  describe('cards', () => {
    it('base is a string', () => expect(typeof API.cards.base).toBe('string'));
    it('byId("abc") contains "abc"', () => expect(API.cards.byId('abc')).toContain('abc'));
  });

  describe('dictionaries', () => {
    it('types is a string', () => expect(typeof API.dictionaries.types).toBe('string'));
    it('subtypes is a string', () => expect(typeof API.dictionaries.subtypes).toBe('string'));
    it('rarities is a string', () => expect(typeof API.dictionaries.rarities).toBe('string'));
  });

  describe('pets', () => {
    it('catalog is a string', () => expect(typeof API.pets.catalog).toBe('string'));
    it('byPlayer(1) contains "1"', () => expect(API.pets.byPlayer(1)).toContain('1'));
    it('active(2) contains "2"', () => expect(API.pets.active(2)).toContain('2'));
    it('setActive(3) contains "3"', () => expect(API.pets.setActive(3)).toContain('3'));
    it('purchase(4) contains "4"', () => expect(API.pets.purchase(4)).toContain('4'));
    it('redeem(5) contains "5"', () => expect(API.pets.redeem(5)).toContain('5'));
    it('credits(6) contains "6"', () => expect(API.pets.credits(6)).toContain('6'));
    it('achievements(7) contains "7"', () => expect(API.pets.achievements(7)).toContain('7'));
  });

  describe('battlePass', () => {
    it('state(10) contains playerId', () => expect(API.battlePass.state(10)).toContain('10'));
    it('claim(2, 10) contains level and playerId', () => {
      const url = API.battlePass.claim(2, 10);
      expect(url).toContain('2');
      expect(url).toContain('10');
    });
  });
});
