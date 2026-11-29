import { TestBed } from '@angular/core/testing';
import { PetDisplayPreferenceService } from './pet-display-preference.service';

const STORAGE_KEY = 'ptcgl-pets-enabled';

describe('PetDisplayPreferenceService', () => {
  afterEach(() => localStorage.removeItem(STORAGE_KEY));

  function build(): PetDisplayPreferenceService {
    TestBed.configureTestingModule({ providers: [PetDisplayPreferenceService] });
    return TestBed.inject(PetDisplayPreferenceService);
  }

  // ── estado inicial ────────────────────────────────────────────────────────

  it('enabled arranca en true cuando localStorage está vacío', () => {
    localStorage.removeItem(STORAGE_KEY);
    const svc = build();
    expect(svc.enabled()).toBe(true);
  });

  it('enabled arranca en false cuando localStorage tiene "false"', () => {
    localStorage.setItem(STORAGE_KEY, 'false');
    const svc = build();
    expect(svc.enabled()).toBe(false);
  });

  it('enabled arranca en true para cualquier valor distinto de "false"', () => {
    localStorage.setItem(STORAGE_KEY, 'true');
    const svc = build();
    expect(svc.enabled()).toBe(true);
  });

  // ── setEnabled ────────────────────────────────────────────────────────────

  it('setEnabled(false) actualiza el signal y persiste en localStorage', () => {
    const svc = build();
    svc.setEnabled(false);
    expect(svc.enabled()).toBe(false);
    expect(localStorage.getItem(STORAGE_KEY)).toBe('false');
  });

  it('setEnabled(true) actualiza el signal y persiste en localStorage', () => {
    localStorage.setItem(STORAGE_KEY, 'false');
    const svc = build();
    svc.setEnabled(true);
    expect(svc.enabled()).toBe(true);
    expect(localStorage.getItem(STORAGE_KEY)).toBe('true');
  });

  // ── toggle ────────────────────────────────────────────────────────────────

  it('toggle() invierte el estado de true a false', () => {
    const svc = build();
    expect(svc.enabled()).toBe(true);
    svc.toggle();
    expect(svc.enabled()).toBe(false);
  });

  it('toggle() invierte el estado de false a true', () => {
    localStorage.setItem(STORAGE_KEY, 'false');
    const svc = build();
    svc.toggle();
    expect(svc.enabled()).toBe(true);
  });

  it('toggle() dos veces vuelve al estado original', () => {
    const svc = build();
    svc.toggle();
    svc.toggle();
    expect(svc.enabled()).toBe(true);
  });
});
