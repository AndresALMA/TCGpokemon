import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { CardService } from './card.service';
import { API } from '../constants/api';

describe('CardService', () => {
  let service: CardService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), CardService],
    });
    service = TestBed.inject(CardService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('getAll() sin filtro llama a /cards sin query params', () => {
    service.getAll().subscribe();
    const req = http.expectOne(API.cards.base);
    expect(req.request.method).toBe('GET');
    expect(req.request.params.keys()).toEqual([]);
    req.flush([]);
  });

  it('getAll() con filtro name agrega el param correcto', () => {
    service.getAll({ name: 'Pikachu' }).subscribe();
    const req = http.expectOne((r) => r.url === API.cards.base);
    expect(req.request.params.get('name')).toBe('Pikachu');
    req.flush([]);
  });

  it('getAll() con varios filtros agrega todos los params', () => {
    service.getAll({ type: 'Fire', setId: 'xy1', subtype: 'EX' }).subscribe();
    const req = http.expectOne((r) => r.url === API.cards.base);
    expect(req.request.params.get('type')).toBe('Fire');
    expect(req.request.params.get('setId')).toBe('xy1');
    expect(req.request.params.get('subtype')).toBe('EX');
    req.flush([]);
  });

  it('getAll() retorna el array que devuelve el backend', () => {
    const stub = [{ id: 'xy1-1', name: 'Venusaur-EX' }];
    let result: unknown;
    service.getAll().subscribe((r) => (result = r));
    http.expectOne(API.cards.base).flush(stub);
    expect(result).toEqual([jasmine.objectContaining({ id: 'xy1-1', name: 'Venusaur-EX' })]);
  });

  it('getById() llama a /cards/:id', () => {
    service.getById('xy1-1').subscribe();
    const req = http.expectOne(API.cards.byId('xy1-1'));
    expect(req.request.method).toBe('GET');
    req.flush({ id: 'xy1-1', name: 'Venusaur-EX' });
  });

  it('getById() retorna la carta correcta', () => {
    const stub = { id: 'bw10-5', name: 'Black Kyurem-EX' };
    let result: unknown;
    service.getById('bw10-5').subscribe((r) => (result = r));
    http.expectOne(API.cards.byId('bw10-5')).flush(stub);
    expect(result).toEqual(jasmine.objectContaining({ id: 'bw10-5', name: 'Black Kyurem-EX' }));
  });

  it('getAll() recurre al catálogo local cuando /cards falla tras los reintentos', () => {
    let result: unknown;
    service.getAll({ setId: 'xy1' }).subscribe((r) => (result = r));

    // Initial attempt + 2 retries = 3 failed requests to /cards
    for (let i = 0; i < 3; i++) {
      http.expectOne((r) => r.url === API.cards.base).flush('error', { status: 500, statusText: 'Server Error' });
    }

    http.expectOne('/xy1.json').flush({
      data: [
        {
          id: 'xy1-1',
          name: 'Venusaur-EX',
          supertype: 'Pokémon',
          set: { id: 'xy1', name: 'XY' },
          images: { large: 'venusaur.png' },
        },
      ],
    });
    http.expectOne('/bw10.json').flush({
      data: [
        {
          id: 'bw10-1',
          name: 'Surskit',
          supertype: 'Pokémon',
          set: { id: 'bw10', name: 'Plasma Blast' },
          images: { large: 'surskit.png' },
        },
      ],
    });

    expect(service.usingFallback()).toBe(true);
    expect(result).toEqual([
      jasmine.objectContaining({ id: 'xy1-1', name: 'Venusaur-EX', setCode: 'xy1', certificationStatus: 'BLOCKED' }),
    ]);
  });

  it('getAll() returns cached observable on repeated calls with same filter', () => {
    const obs1 = service.getAll({ setId: 'xy1' });
    // Second call before flushing should return the same cached observable
    const obs2 = service.getAll({ setId: 'xy1' });
    expect(obs1).toBe(obs2);
    // Subscribe to trigger the HTTP request, then flush the single request
    obs1.subscribe();
    http.expectOne((r) => r.url === API.cards.base).flush([]);
  });

  it('getAll() con filtro rarity agrega el param correcto', () => {
    service.getAll({ rarity: 'Rare' }).subscribe();
    const req = http.expectOne((r) => r.url === API.cards.base);
    expect(req.request.params.get('rarity')).toBe('Rare');
    req.flush([]);
  });

  it('getAll() con filtro hp agrega el param correcto', () => {
    service.getAll({ hp: 100 }).subscribe();
    const req = http.expectOne((r) => r.url === API.cards.base);
    expect(req.request.params.get('hp')).toBe('100');
    req.flush([]);
  });

  it('getAll() filters by name client-side in fallback mode', () => {
    let result: any[] = [];
    service.getAll({ name: 'Venusaur' }).subscribe((r) => (result = r));

    for (let i = 0; i < 3; i++) {
      http.expectOne((r) => r.url === API.cards.base).flush('error', { status: 500, statusText: 'Server Error' });
    }

    http.expectOne('/xy1.json').flush({
      data: [
        { id: 'xy1-1', name: 'Venusaur-EX', supertype: 'Pokémon', set: { id: 'xy1', name: 'XY' }, images: { large: 'venusaur.png' } },
        { id: 'xy1-2', name: 'Pikachu', supertype: 'Pokémon', set: { id: 'xy1', name: 'XY' }, images: { large: 'pika.png' } },
      ],
    });
    http.expectOne('/bw10.json').flush({ data: [] });

    expect(result.length).toBe(1);
    expect(result[0].name).toBe('Venusaur-EX');
  });

  it('getAll() filters by type in fallback mode', () => {
    let result: any[] = [];
    service.getAll({ type: 'Grass' }).subscribe((r) => (result = r));

    for (let i = 0; i < 3; i++) {
      http.expectOne((r) => r.url === API.cards.base).flush('error', { status: 500, statusText: 'Server Error' });
    }

    http.expectOne('/xy1.json').flush({
      data: [
        { id: 'xy1-1', name: 'Venusaur-EX', supertype: 'Pokémon', types: ['Grass'], set: { id: 'xy1' }, images: {} },
        { id: 'xy1-2', name: 'Charizard', supertype: 'Pokémon', types: ['Fire'], set: { id: 'xy1' }, images: {} },
      ],
    });
    http.expectOne('/bw10.json').flush({ data: [] });

    expect(result.every((c) => c.types?.includes('Grass'))).toBe(true);
  });

  it('getAll() filters by rarity in fallback mode', () => {
    let result: any[] = [];
    service.getAll({ rarity: 'Rare' }).subscribe((r) => (result = r));

    for (let i = 0; i < 3; i++) {
      http.expectOne((r) => r.url === API.cards.base).flush('error', { status: 500, statusText: 'Server Error' });
    }

    http.expectOne('/xy1.json').flush({
      data: [
        { id: 'xy1-1', name: 'Charizard', supertype: 'Pokémon', rarity: 'Rare', set: { id: 'xy1' }, images: {} },
        { id: 'xy1-2', name: 'Eevee', supertype: 'Pokémon', rarity: 'Common', set: { id: 'xy1' }, images: {} },
      ],
    });
    http.expectOne('/bw10.json').flush({ data: [] });

    expect(result.every((c) => c.rarity === 'Rare')).toBe(true);
  });

  it('getAll() filters by hp in fallback mode', () => {
    let result: any[] = [];
    service.getAll({ hp: 120 }).subscribe((r) => (result = r));

    for (let i = 0; i < 3; i++) {
      http.expectOne((r) => r.url === API.cards.base).flush('error', { status: 500, statusText: 'Server Error' });
    }

    http.expectOne('/xy1.json').flush({
      data: [
        { id: 'xy1-1', name: 'Snorlax', supertype: 'Pokémon', hp: '120', set: { id: 'xy1' }, images: {} },
        { id: 'xy1-2', name: 'Rattata', supertype: 'Pokémon', hp: '30', set: { id: 'xy1' }, images: {} },
      ],
    });
    http.expectOne('/bw10.json').flush({ data: [] });

    expect(result.every((c) => c.hp === 120)).toBe(true);
  });

  it('getAll() filters by subtype in fallback mode', () => {
    let result: any[] = [];
    service.getAll({ subtype: 'EX' }).subscribe((r) => (result = r));

    for (let i = 0; i < 3; i++) {
      http.expectOne((r) => r.url === API.cards.base).flush('error', { status: 500, statusText: 'Server Error' });
    }

    http.expectOne('/xy1.json').flush({
      data: [
        { id: 'xy1-1', name: 'Charizard-EX', supertype: 'Pokémon', subtypes: ['EX'], set: { id: 'xy1' }, images: {} },
        { id: 'xy1-2', name: 'Eevee', supertype: 'Pokémon', subtypes: ['Basic'], set: { id: 'xy1' }, images: {} },
      ],
    });
    http.expectOne('/bw10.json').flush({ data: [] });

    expect(result.every((c) => c.subtypes?.includes('EX'))).toBe(true);
  });

  it('mapExternalCard handles missing optional fields gracefully', () => {
    let result: any[] = [];
    service.getAll().subscribe((r) => (result = r));

    for (let i = 0; i < 3; i++) {
      http.expectOne((r) => r.url === API.cards.base).flush('error', { status: 500, statusText: 'Server Error' });
    }

    // Card with minimal fields (no images, rarity, artist, set, hp, types, attacks)
    http.expectOne('/xy1.json').flush({
      data: [{ id: 'min-1', name: 'MinCard', supertype: 'Trainer' }],
    });
    http.expectOne('/bw10.json').flush({ data: [] });

    const card = result[0];
    expect(card.rarity).toBe('');
    expect(card.artist).toBe('');
    expect(card.imageUrl).toBe('');
    expect(card.setName).toBe('');
  });

  it('fallback handles JSON fetch failure gracefully (catchError in forkJoin)', () => {
    let result: any[] = [];
    service.getAll().subscribe((r) => (result = r));

    for (let i = 0; i < 3; i++) {
      http.expectOne((r) => r.url === API.cards.base).flush('error', { status: 500, statusText: 'Server Error' });
    }

    http.expectOne('/xy1.json').flush('not found', { status: 404, statusText: 'Not Found' });
    http.expectOne('/bw10.json').flush('not found', { status: 404, statusText: 'Not Found' });

    // Both catalogs failed — result should be empty array (not an error)
    expect(result).toEqual([]);
  });
});
