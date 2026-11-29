import { Injectable } from '@angular/core';

const STORAGE_KEY = 'ptcgl-external-uid';

/**
 * Vínculo con la cuenta de pokemon.lmstores.com (Fase 2). El sitio abre el TPI con
 * `?uid=<id>` y opcionalmente `&token=...`; se guarda en sessionStorage para sobrevivir
 * los pasos del flujo OTP (email -> username -> código) hasta crear el player.
 * Sin `uid` el TPI funciona standalone (modo invitado).
 */
@Injectable({ providedIn: 'root' })
export class ExternalAuthService {
  captureFromQueryParams(params: { uid?: string | null; token?: string | null }): void {
    if (!params.uid) {
      return;
    }
    try {
      sessionStorage.setItem(STORAGE_KEY, params.uid);
    } catch {
      // sessionStorage no disponible (modo privado); queda sin vincular
    }
  }

  getExternalUid(): string | undefined {
    try {
      return sessionStorage.getItem(STORAGE_KEY) ?? undefined;
    } catch {
      return undefined;
    }
  }
}
