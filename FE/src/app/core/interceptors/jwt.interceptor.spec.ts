import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { jwtInterceptor } from './jwt.interceptor';

describe('jwtInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([jwtInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('adds withCredentials: true to GET requests', () => {
    http.get('/api/players/1').subscribe();
    const req = httpMock.expectOne('/api/players/1');
    expect(req.request.withCredentials).toBe(true);
    req.flush({});
  });

  it('adds withCredentials: true to POST requests', () => {
    http.post('/api/auth/login', { username: 'Ash', password: 'pikachu' }).subscribe();
    const req = httpMock.expectOne('/api/auth/login');
    expect(req.request.withCredentials).toBe(true);
    req.flush({});
  });

  it('preserves the original request method', () => {
    http.delete('/api/games/42').subscribe();
    const req = httpMock.expectOne('/api/games/42');
    expect(req.request.method).toBe('DELETE');
    expect(req.request.withCredentials).toBe(true);
    req.flush(null);
  });

  it('preserves the original request URL', () => {
    http.get('/api/cards?type=Fire').subscribe();
    const req = httpMock.expectOne(r => r.url.includes('/api/cards'));
    expect(req.request.url).toContain('/api/cards');
    expect(req.request.withCredentials).toBe(true);
    req.flush([]);
  });

  it('applies to every request in the same TestBed session', () => {
    http.get('/api/players/1').subscribe();
    http.get('/api/decks').subscribe();

    const req1 = httpMock.expectOne('/api/players/1');
    const req2 = httpMock.expectOne('/api/decks');

    expect(req1.request.withCredentials).toBe(true);
    expect(req2.request.withCredentials).toBe(true);

    req1.flush({});
    req2.flush([]);
  });
});
