import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { DeckService } from './deck.service';
import { API } from '../constants/api';

describe('DeckService', () => {
  let service: DeckService;
  let http: HttpTestingController;

  const stubDeck = { id: 1, name: 'Mi mazo', playerId: 42, isPublic: false, cards: [] };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), DeckService],
    });
    service = TestBed.inject(DeckService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('getByPlayer() llama a /decks/player/:id con GET', () => {
    service.getByPlayer(42).subscribe();
    const req = http.expectOne(API.decks.byPlayer(42));
    expect(req.request.method).toBe('GET');
    req.flush([stubDeck]);
  });

  it('getById() llama a /decks/:id con GET', () => {
    service.getById(1).subscribe();
    const req = http.expectOne(API.decks.byId(1));
    expect(req.request.method).toBe('GET');
    req.flush(stubDeck);
  });

  it('create() llama a /decks con POST y body correcto', () => {
    const body = { name: 'Nuevo', playerId: 1, cardIds: ['xy1-1', 'xy1-1'] };
    service.create(body).subscribe();
    const req = http.expectOne(API.decks.base);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(body);
    req.flush(stubDeck);
  });

  it('update() llama a /decks/:id con PUT y body correcto', () => {
    const body = { name: 'Actualizado', playerId: 1, cardIds: [] };
    service.update(1, body).subscribe();
    const req = http.expectOne(API.decks.byId(1));
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(body);
    req.flush(stubDeck);
  });

  it('delete() llama a /decks/:id con DELETE', () => {
    service.delete(1).subscribe();
    const req = http.expectOne(API.decks.byId(1));
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });

  it('createRandom() llama a /decks/random con POST y query params', () => {
    service.createRandom({ playerId: 5, name: 'Random' }).subscribe();
    const req = http.expectOne((r) => r.url === API.decks.random);
    expect(req.request.method).toBe('POST');
    expect(req.request.params.get('playerId')).toBe('5');
    expect(req.request.params.get('name')).toBe('Random');
    req.flush(stubDeck);
  });

  it('getByPlayer() conserva nombre, imagen y certificacion de cada carta', () => {
    const card = {
      id: 'xy1-23',
      name: 'Charmander',
      supertype: 'Pokémon',
      rarity: 'Common',
      setName: 'XY',
      setCode: 'xy1',
      artist: '5ban Graphics',
      imageUrl: 'https://images.pokemontcg.io/xy1/23_hires.png',
      certificationStatus: 'CERTIFIED',
      hp: 60,
      types: ['Fire'],
      evolvesFrom: '',
      subtypes: ['Basic'],
      retreatCost: ['Colorless'],
      weaknesses: [{ type: 'Water', value: 'x2' }],
      resistances: [],
      abilities: [],
      attacks: [{ name: 'Scratch', damage: '10', cost: ['Colorless'], text: '' }],
      stage: 'BASIC',
      ex: false,
    };
    let receivedCard: unknown;

    service.getByPlayer(42).subscribe((decks) => {
      receivedCard = decks[0].cards[0];
    });
    const req = http.expectOne(API.decks.byPlayer(42));
    req.flush([{ ...stubDeck, cards: [card] }]);

    expect(receivedCard).toEqual(card);
  });
});
