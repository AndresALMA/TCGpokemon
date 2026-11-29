import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { DictionaryService } from './dictionary.service';
import { API } from '../constants/api';

describe('DictionaryService', () => {
  let service: DictionaryService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), DictionaryService],
    });
    service = TestBed.inject(DictionaryService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('getTypes() llama a /dictionaries/types con GET', () => {
    service.getTypes().subscribe();
    const req = http.expectOne(API.dictionaries.types);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('getTypes() retorna el array del backend', () => {
    const types = ['Fire', 'Water', 'Grass'];
    let result: unknown;
    service.getTypes().subscribe((r) => (result = r));
    http.expectOne(API.dictionaries.types).flush(types);
    expect(result).toEqual(types);
  });

  it('getSubtypes() llama a /dictionaries/subtypes con GET', () => {
    service.getSubtypes().subscribe();
    const req = http.expectOne(API.dictionaries.subtypes);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('getSubtypes() retorna el array del backend', () => {
    const subtypes = ['Basic', 'EX', 'ACE SPEC'];
    let result: unknown;
    service.getSubtypes().subscribe((r) => (result = r));
    http.expectOne(API.dictionaries.subtypes).flush(subtypes);
    expect(result).toEqual(subtypes);
  });

  it('getRarities() llama a /dictionaries/rarities con GET', () => {
    service.getRarities().subscribe();
    const req = http.expectOne(API.dictionaries.rarities);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('getRarities() retorna el array del backend', () => {
    const rarities = ['Common', 'Uncommon', 'Rare Holo EX'];
    let result: unknown;
    service.getRarities().subscribe((r) => (result = r));
    http.expectOne(API.dictionaries.rarities).flush(rarities);
    expect(result).toEqual(rarities);
  });
});
