import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { of } from 'rxjs';
import { SplashPage } from './splash-page';
import { SessionService } from '../../../../core/services/session.service';
import { CardService } from '../../../../core/services/card.service';
import { ExternalAuthService } from '../../../../core/services/external-auth.service';

describe('SplashPage', () => {
  let fixture: ComponentFixture<SplashPage>;
  let comp: SplashPage;
  let sessionSpy: any;
  let cardSpy: jasmine.SpyObj<CardService>;
  let externalAuthSpy: jasmine.SpyObj<ExternalAuthService>;
  let httpMock: HttpTestingController;
  let router: Router;
  let navSpy: jasmine.Spy;

  beforeEach(async () => {
    sessionSpy = { currentPlayer: signal(null) };
    cardSpy = jasmine.createSpyObj('CardService', ['getAll']);
    cardSpy.getAll.and.returnValue(of([]));
    externalAuthSpy = jasmine.createSpyObj('ExternalAuthService', ['captureFromQueryParams']);

    await TestBed.configureTestingModule({
      imports: [SplashPage],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: SessionService, useValue: sessionSpy },
        { provide: CardService, useValue: cardSpy },
        { provide: ExternalAuthService, useValue: externalAuthSpy },
      ],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    navSpy = spyOn(router, 'navigateByUrl');

    fixture = TestBed.createComponent(SplashPage);
    comp = fixture.componentInstance;
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('creates the component', fakeAsync(() => {
    fixture.detectChanges();
    const req = httpMock.expectOne(r => r.url.includes('/ping'));
    req.flush('pong');
    tick(2000);
    expect(comp).toBeTruthy();
  }));

  it('starts with progress 0', fakeAsync(() => {
    fixture.detectChanges();
    expect(comp.progress()).toBe(0);
    const req = httpMock.expectOne(r => r.url.includes('/ping'));
    req.flush('pong');
    tick(2000);
  }));

  it('advances progress over time', fakeAsync(() => {
    fixture.detectChanges();
    tick(100);
    expect(comp.progress()).toBeGreaterThan(0);
    const req = httpMock.expectOne(r => r.url.includes('/ping'));
    req.flush('pong');
    tick(2000);
  }));

  it('navigates to /lobby when player is logged in', fakeAsync(() => {
    sessionSpy.currentPlayer = signal({ id: 1, username: 'Ash', email: '', createdAt: '' });
    fixture.detectChanges();
    const req = httpMock.expectOne(r => r.url.includes('/ping'));
    req.flush('pong');
    tick(2000);
    expect(navSpy).toHaveBeenCalledWith('/lobby');
  }));

  it('navigates to /auth/login when no player', fakeAsync(() => {
    sessionSpy.currentPlayer = signal(null);
    fixture.detectChanges();
    const req = httpMock.expectOne(r => r.url.includes('/ping'));
    req.flush('pong');
    tick(2000);
    expect(navSpy).toHaveBeenCalledWith('/auth/login');
  }));

  it('gracefully handles ping failure', fakeAsync(() => {
    fixture.detectChanges();
    const req = httpMock.expectOne(r => r.url.includes('/ping'));
    req.error(new ProgressEvent('error'));
    tick(2000);
    expect(navSpy).toHaveBeenCalled();
  }));

  it('clears progress interval on destroy', fakeAsync(() => {
    fixture.detectChanges();
    expect(() => comp.ngOnDestroy()).not.toThrow();
    const req = httpMock.expectOne(r => r.url.includes('/ping'));
    req.flush('pong');
    tick(2000);
  }));
});
