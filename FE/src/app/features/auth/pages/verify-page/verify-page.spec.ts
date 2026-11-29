import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router, ActivatedRoute } from '@angular/router';
import { of, throwError } from 'rxjs';
import { VerifyPage } from './verify-page';
import { AuthService } from '../../../../core/services/auth.service';
import { SessionService } from '../../../../core/services/session.service';
import { ToastService } from '../../../../core/services/toast.service';
import { signal } from '@angular/core';

function makeActivatedRoute(email: string | null) {
  return {
    snapshot: {
      queryParamMap: { get: (key: string) => (key === 'email' ? email : null) },
    },
  };
}

describe('VerifyPage', () => {
  let fixture: ComponentFixture<VerifyPage>;
  let comp: VerifyPage;
  let authSpy: jasmine.SpyObj<AuthService>;
  let sessionSpy: jasmine.SpyObj<SessionService>;
  let toastSpy: jasmine.SpyObj<ToastService>;
  let router: Router;

  function setup(email: string | null = 'test@test.com') {
    authSpy = jasmine.createSpyObj('AuthService', ['verifyOtp', 'requestOtp']);
    sessionSpy = jasmine.createSpyObj('SessionService', ['setPlayer']);
    (sessionSpy as any).currentPlayer = signal(null);
    toastSpy = jasmine.createSpyObj('ToastService', ['push']);

    TestBed.configureTestingModule({
      imports: [VerifyPage],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: authSpy },
        { provide: SessionService, useValue: sessionSpy },
        { provide: ToastService, useValue: toastSpy },
        { provide: ActivatedRoute, useValue: makeActivatedRoute(email) },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(VerifyPage);
    comp = fixture.componentInstance;
    router = TestBed.inject(Router);
    fixture.detectChanges();
  }

  it('creates the component', () => {
    setup();
    expect(comp).toBeTruthy();
  });

  it('sets email from query params on init', () => {
    setup('ash@pokemon.com');
    expect(comp.email()).toBe('ash@pokemon.com');
  });

  it('redirects to /auth/login when no email in params', () => {
    setup(null);
    const spy = spyOn(router, 'navigate');
    // ngOnInit already ran, but let's call it again to verify behavior
    comp.ngOnInit();
    expect(spy).toHaveBeenCalledWith(['/auth/login']);
  });

  it('submit does nothing when code is not 6 digits', () => {
    setup();
    comp.code = '123';
    comp.submit();
    expect(authSpy.verifyOtp).not.toHaveBeenCalled();
  });

  it('submit calls verifyOtp and navigates on success', () => {
    setup();
    authSpy.verifyOtp.and.returnValue(of({ player: { username: 'Ash' } } as any));
    const spy = spyOn(router, 'navigate');
    comp.code = '123456';
    comp.submit();
    expect(spy).toHaveBeenCalledWith(['/lobby']);
  });

  it('shows error toast on 400 error', () => {
    setup();
    authSpy.verifyOtp.and.returnValue(throwError(() => ({ status: 400, error: { message: 'Bad code' } })));
    comp.code = '123456';
    comp.submit();
    expect(toastSpy.push).toHaveBeenCalledWith('Bad code', 'error');
  });

  it('shows generic error toast on non-400 error', () => {
    setup();
    authSpy.verifyOtp.and.returnValue(throwError(() => ({ status: 500 })));
    comp.code = '123456';
    comp.submit();
    expect(toastSpy.push).toHaveBeenCalledWith(jasmine.stringContaining('Error'), 'error');
  });

  it('resend sends OTP and shows info toast on success', () => {
    setup();
    authSpy.requestOtp.and.returnValue(of(void 0));
    comp.resend();
    expect(authSpy.requestOtp).toHaveBeenCalled();
    expect(toastSpy.push).toHaveBeenCalledWith(jasmine.any(String), 'info');
  });

  it('resend shows error toast on failure', () => {
    setup();
    authSpy.requestOtp.and.returnValue(throwError(() => ({ status: 500 })));
    comp.resend();
    expect(toastSpy.push).toHaveBeenCalledWith(jasmine.any(String), 'error');
  });
});
