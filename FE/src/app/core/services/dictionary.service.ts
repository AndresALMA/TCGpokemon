import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { shareReplay } from 'rxjs/operators';
import { API } from '../constants/api';

@Injectable({ providedIn: 'root' })
export class DictionaryService {
  private http = inject(HttpClient);

  private types$?: Observable<string[]>;
  private subtypes$?: Observable<string[]>;
  private rarities$?: Observable<string[]>;

  getTypes(): Observable<string[]> {
    if (!this.types$) {
      this.types$ = this.http.get<string[]>(API.dictionaries.types).pipe(
        shareReplay(1)
      );
    }
    return this.types$;
  }

  getSubtypes(): Observable<string[]> {
    if (!this.subtypes$) {
      this.subtypes$ = this.http.get<string[]>(API.dictionaries.subtypes).pipe(
        shareReplay(1)
      );
    }
    return this.subtypes$;
  }

  getRarities(): Observable<string[]> {
    if (!this.rarities$) {
      this.rarities$ = this.http.get<string[]>(API.dictionaries.rarities).pipe(
        shareReplay(1)
      );
    }
    return this.rarities$;
  }
}
