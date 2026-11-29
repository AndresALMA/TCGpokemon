import { TestBed } from '@angular/core/testing';
import { ExternalAuthService } from './external-auth.service';

const STORAGE_KEY = 'ptcgl-external-uid';

describe('ExternalAuthService', () => {
  let service: ExternalAuthService;

  beforeEach(() => {
    sessionStorage.removeItem(STORAGE_KEY);
    TestBed.configureTestingModule({ providers: [ExternalAuthService] });
    service = TestBed.inject(ExternalAuthService);
  });

  afterEach(() => sessionStorage.removeItem(STORAGE_KEY));

  // ── captureFromQueryParams ────────────────────────────────────────────────

  it('guarda el uid en sessionStorage cuando está presente', () => {
    service.captureFromQueryParams({ uid: 'ext-user-99' });
    expect(sessionStorage.getItem(STORAGE_KEY)).toBe('ext-user-99');
  });

  it('no escribe en sessionStorage cuando uid es null', () => {
    service.captureFromQueryParams({ uid: null });
    expect(sessionStorage.getItem(STORAGE_KEY)).toBeNull();
  });

  it('no escribe en sessionStorage cuando uid es undefined', () => {
    service.captureFromQueryParams({ uid: undefined });
    expect(sessionStorage.getItem(STORAGE_KEY)).toBeNull();
  });

  it('ignora el parámetro token (no lo persiste)', () => {
    service.captureFromQueryParams({ uid: 'abc', token: 'tok-xyz' });
    expect(sessionStorage.getItem(STORAGE_KEY)).toBe('abc');
    expect(sessionStorage.getItem('token')).toBeNull();
  });

  // ── getExternalUid ────────────────────────────────────────────────────────

  it('devuelve el uid guardado previamente', () => {
    sessionStorage.setItem(STORAGE_KEY, 'ext-user-42');
    expect(service.getExternalUid()).toBe('ext-user-42');
  });

  it('devuelve undefined cuando sessionStorage está vacío', () => {
    expect(service.getExternalUid()).toBeUndefined();
  });

  it('el ciclo capture→get devuelve el mismo uid', () => {
    service.captureFromQueryParams({ uid: 'round-trip-id' });
    expect(service.getExternalUid()).toBe('round-trip-id');
  });
});
