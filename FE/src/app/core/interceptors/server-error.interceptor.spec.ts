import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { Router } from '@angular/router';
import { serverErrorInterceptor } from './server-error.interceptor';

describe('serverErrorInterceptor', () => {
  let http: HttpClient;
  let httpController: HttpTestingController;
  let router: { navigate: jasmine.Spy };

  beforeEach(() => {
    router = { navigate: jasmine.createSpy('navigate') };
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([serverErrorInterceptor])),
        provideHttpClientTesting(),
        { provide: Router, useValue: router },
      ],
    });
    http = TestBed.inject(HttpClient);
    httpController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpController.verify());

  it('redirige a /error ante una respuesta 500', () => {
    http.get('/api/x').subscribe({ next: () => {}, error: () => {} });
    httpController.expectOne('/api/x').flush('boom', { status: 500, statusText: 'Server Error' });
    expect(router.navigate).toHaveBeenCalledWith(['/error']);
  });

  it('redirige a /error cuando el servidor no responde (status 0)', () => {
    http.get('/api/x').subscribe({ next: () => {}, error: () => {} });
    httpController.expectOne('/api/x').error(new ProgressEvent('error'), { status: 0 });
    expect(router.navigate).toHaveBeenCalledWith(['/error']);
  });

  it('NO redirige ante errores de cliente (404)', () => {
    http.get('/api/x').subscribe({ next: () => {}, error: () => {} });
    httpController.expectOne('/api/x').flush('nope', { status: 404, statusText: 'Not Found' });
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('NO redirige ante 401 (lo maneja el cliente)', () => {
    http.get('/api/x').subscribe({ next: () => {}, error: () => {} });
    httpController.expectOne('/api/x').flush('unauth', { status: 401, statusText: 'Unauthorized' });
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('re-propaga el error al llamador además de redirigir', (done) => {
    http.get('/api/x').subscribe({
      next: () => {},
      error: (err) => {
        expect(err.status).toBe(503);
        done();
      },
    });
    httpController.expectOne('/api/x').flush('down', { status: 503, statusText: 'Unavailable' });
  });
});
