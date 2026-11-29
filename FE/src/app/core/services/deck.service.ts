import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { z } from 'zod';
import { API } from '../constants/api';
import { Deck, CreateDeckRequest, CreateRandomDeckRequest } from '../../shared/models/deck.model';
import { CardSchema } from '../../shared/models/zod-schemas';

const DeckSchema = z.object({
  id: z.number(),
  name: z.string(),
  playerId: z.number(),
  isPublic: z.boolean(),
  cards: z.array(CardSchema),
  deckBox: z.string().nullable().optional(),
  sleeve: z.string().nullable().optional(),
  coin: z.string().nullable().optional(),
});

const DeckListSchema = z.array(DeckSchema);

@Injectable({ providedIn: 'root' })
export class DeckService {
  private http = inject(HttpClient);

  getByPlayer(playerId: number): Observable<Deck[]> {
    return this.http.get<Deck[]>(API.decks.byPlayer(playerId)).pipe(
      map(data => DeckListSchema.parse(data))
    );
  }

  getById(id: number): Observable<Deck> {
    return this.http.get<Deck>(API.decks.byId(id)).pipe(
      map(data => DeckSchema.parse(data))
    );
  }

  create(request: CreateDeckRequest): Observable<Deck> {
    return this.http.post<Deck>(API.decks.base, request).pipe(
      map(data => DeckSchema.parse(data))
    );
  }

  createRandom(request: CreateRandomDeckRequest): Observable<Deck> {
    const params = new HttpParams()
      .set('playerId', request.playerId)
      .set('name', request.name);
    return this.http.post<Deck>(API.decks.random, null, { params }).pipe(
      map(data => DeckSchema.parse(data))
    );
  }

  update(id: number, request: CreateDeckRequest): Observable<Deck> {
    return this.http.put<Deck>(API.decks.byId(id), request).pipe(
      map(data => DeckSchema.parse(data))
    );
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(API.decks.byId(id));
  }

  getPublic(): Observable<Deck[]> {
    return this.http.get<Deck[]>(API.decks.public).pipe(
      map(data => DeckListSchema.parse(data))
    );
  }

  setVisibility(id: number, isPublic: boolean): Observable<Deck> {
    const params = new HttpParams().set('isPublic', isPublic);
    return this.http.patch<Deck>(API.decks.visibility(id), null, { params }).pipe(
      map(data => DeckSchema.parse(data))
    );
  }

  updateCustomization(id: number, request: { deckBox?: string; sleeve?: string; coin?: string }): Observable<Deck> {
    return this.http.patch<Deck>(API.decks.customization(id), request).pipe(
      map(data => DeckSchema.parse(data))
    );
  }
}
