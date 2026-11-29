import { Injectable, signal } from '@angular/core';

const STORAGE_KEY = 'ptcgl-pets-enabled';

function readStoredPreference(): boolean {
  try {
    return localStorage.getItem(STORAGE_KEY) !== 'false';
  } catch {
    return true;
  }
}

/** Toggle global (persistido) que prende/apaga la mascota 3D en tablero y pantalla VS. */
@Injectable({ providedIn: 'root' })
export class PetDisplayPreferenceService {
  readonly enabled = signal(readStoredPreference());

  setEnabled(value: boolean): void {
    this.enabled.set(value);
    try {
      localStorage.setItem(STORAGE_KEY, String(value));
    } catch {
      // localStorage no disponible (modo privado); el toggle queda en memoria
    }
  }

  toggle(): void {
    this.setEnabled(!this.enabled());
  }
}
