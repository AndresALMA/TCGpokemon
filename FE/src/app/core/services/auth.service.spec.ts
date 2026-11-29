import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AuthService } from './auth.service';
import { API } from '../constants/api';

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;

  const stubPlayer = { id: 1, username: 'Ash', email: 'ash@pokemon.com', createdAt: '2024-01-01' };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [AuthService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  // ── checkEmail ────────────────────────────────────────────────────────────

  it('checkEmail() hace POST al endpoint correcto con el email en el body', () => {
    service.checkEmail('ash@pokemon.com').subscribe();
    const req = http.expectOne(API.auth.checkEmail);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ email: 'ash@pokemon.com' });
    req.flush({ exists: false });
  });

  it('checkEmail() devuelve el flag exists de la respuesta', () => {
    let result: { exists: boolean } | undefined;
    service.checkEmail('misty@pokemon.com').subscribe(r => (result = r));
    http.expectOne(API.auth.checkEmail).flush({ exists: true });
    expect(result).toEqual({ exists: true });
  });

  // ── requestOtp ───────────────────────────────────────────────────────────

  it('requestOtp() hace POST al endpoint OTP con el email en el body', () => {
    service.requestOtp('ash@pokemon.com').subscribe();
    const req = http.expectOne(API.auth.requestOtp);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ email: 'ash@pokemon.com' });
    req.flush(null);
  });

  // ── verifyOtp ────────────────────────────────────────────────────────────

  it('verifyOtp() hace POST con email y code en el body', () => {
    service.verifyOtp('ash@pokemon.com', '123456').subscribe();
    const req = http.expectOne(API.auth.verifyOtp);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ email: 'ash@pokemon.com', code: '123456' });
    req.flush({ player: stubPlayer });
  });

  it('verifyOtp() devuelve el AuthResponse con el player', () => {
    let result: { player: typeof stubPlayer } | undefined;
    service.verifyOtp('ash@pokemon.com', '000000').subscribe(r => (result = r as any));
    http.expectOne(API.auth.verifyOtp).flush({ player: stubPlayer });
    expect(result?.player.username).toBe('Ash');
  });

  // ── me ───────────────────────────────────────────────────────────────────

  it('me() hace GET al endpoint auth/me', () => {
    service.me().subscribe();
    const req = http.expectOne(API.auth.me);
    expect(req.request.method).toBe('GET');
    req.flush({ player: stubPlayer });
  });

  it('me() devuelve el AuthResponse de la sesión activa', () => {
    let result: { player: typeof stubPlayer } | undefined;
    service.me().subscribe(r => (result = r as any));
    http.expectOne(API.auth.me).flush({ player: stubPlayer });
    expect(result?.player.id).toBe(1);
  });

  // ── logout ───────────────────────────────────────────────────────────────

  it('logout() hace POST al endpoint de logout', () => {
    service.logout().subscribe();
    const req = http.expectOne(API.auth.logout);
    expect(req.request.method).toBe('POST');
    req.flush(null);
  });
});
