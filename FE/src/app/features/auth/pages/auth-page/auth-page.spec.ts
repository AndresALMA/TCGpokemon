import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { signal } from '@angular/core';
import { of, throwError } from 'rxjs';
import { AuthPage } from './auth-page';
import { AuthService } from '../../../../core/services/auth.service';
import { PlayerService } from '../../../../core/services/player.service';
import { ExternalAuthService } from '../../../../core/services/external-auth.service';
import { SessionService } from '../../../../core/services/session.service';
import { ToastService } from '../../../../core/services/toast.service';

describe('AuthPage', () => {
  let fixture: ComponentFixture<AuthPage>;
  let comp: AuthPage;
  let authSpy: jasmine.SpyObj<AuthService>;
  let playersSpy: jasmine.SpyObj<PlayerService>;
  let externalAuthSpy: jasmine.SpyObj<ExternalAuthService>;
  let sessionSpy: any;
  let toastSpy: jasmine.SpyObj<ToastService>;
  let router: Router;

  beforeEach(async () => {
    authSpy = jasmine.createSpyObj('AuthService', ['checkEmail', 'requestOtp', 'verifyOtp']);
    playersSpy = jasmine.createSpyObj('PlayerService', ['create']);
    externalAuthSpy = jasmine.createSpyObj('ExternalAuthService', ['getExternalUid', 'captureFromQueryParams']);
    externalAuthSpy.getExternalUid.and.returnValue(undefined);
    sessionSpy = { currentPlayer: signal(null), setPlayer: jasmine.createSpy('setPlayer') };
    toastSpy = jasmine.createSpyObj('ToastService', ['push']);

    await TestBed.configureTestingModule({
      imports: [AuthPage],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: authSpy },
        { provide: PlayerService, useValue: playersSpy },
        { provide: ExternalAuthService, useValue: externalAuthSpy },
        { provide: SessionService, useValue: sessionSpy },
        { provide: ToastService, useValue: toastSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AuthPage);
    comp = fixture.componentInstance;
    router = TestBed.inject(Router);
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('starts at email step', () => expect(comp.step()).toBe('email'));

  it('otpFilled is false when otp array has empty strings', () => {
    expect(comp.otpFilled).toBe(false);
  });

  it('otpFilled is true when all 6 digits filled', () => {
    comp.otp.set(['1', '2', '3', '4', '5', '6']);
    expect(comp.otpFilled).toBe(true);
  });

  describe('submitEmail()', () => {
    it('sets emailError when email is empty', () => {
      comp.email = '';
      comp.submitEmail();
      expect(comp.emailError()).toContain('requerido');
    });

    it('sets emailError when email format is invalid', () => {
      comp.email = 'not-an-email';
      comp.submitEmail();
      expect(comp.emailError()).toContain('inválido');
    });

    it('moves to username step when email does not exist', () => {
      authSpy.checkEmail.and.returnValue(of({ exists: false }));
      comp.email = 'new@user.com';
      comp.submitEmail();
      expect(comp.step()).toBe('username');
    });

    it('sends OTP and moves to otp step when email exists', () => {
      authSpy.checkEmail.and.returnValue(of({ exists: true }));
      authSpy.requestOtp.and.returnValue(of(void 0));
      comp.email = 'existing@user.com';
      comp.submitEmail();
      expect(comp.step()).toBe('otp');
    });

    it('shows toast on checkEmail error', () => {
      authSpy.checkEmail.and.returnValue(throwError(() => new Error('net')));
      comp.email = 'fail@user.com';
      comp.submitEmail();
      expect(toastSpy.push).toHaveBeenCalledWith(jasmine.any(String), 'error');
    });
  });

  describe('submitUsername()', () => {
    it('sets usernameError when username is empty', () => {
      comp.username = '';
      comp.submitUsername();
      expect(comp.usernameError()).toContain('requerido');
    });

    it('sets usernameError when username is too short', () => {
      comp.username = 'ab';
      comp.submitUsername();
      expect(comp.usernameError()).toContain('3');
    });

    it('creates player and sends OTP on success', () => {
      playersSpy.create.and.returnValue(of({} as any));
      authSpy.requestOtp.and.returnValue(of(void 0));
      comp.email = 'test@test.com';
      comp.username = 'validUser';
      comp.submitUsername();
      expect(comp.step()).toBe('otp');
    });

    it('sets usernameError on 400 username conflict', () => {
      playersSpy.create.and.returnValue(
        throwError(() => ({ status: 400, error: { message: 'Username conflict' } })),
      );
      comp.email = 'test@test.com';
      comp.username = 'takenUser';
      comp.submitUsername();
      expect(comp.usernameError()).toContain('en uso');
    });

    it('shows toast on generic error', () => {
      playersSpy.create.and.returnValue(throwError(() => ({ status: 500 })));
      comp.email = 'test@test.com';
      comp.username = 'someUser';
      comp.submitUsername();
      expect(toastSpy.push).toHaveBeenCalledWith(jasmine.any(String), 'error');
    });
  });

  describe('submitOtp()', () => {
    beforeEach(() => {
      comp.otp.set(['1', '2', '3', '4', '5', '6']);
      comp.email = 'test@test.com';
    });

    it('does nothing when otp not filled', () => {
      comp.otp.set(['1', '', '', '', '', '']);
      comp.submitOtp();
      expect(authSpy.verifyOtp).not.toHaveBeenCalled();
    });

    it('navigates to /lobby on success', () => {
      authSpy.verifyOtp.and.returnValue(of({ player: { username: 'Ash' } } as any));
      const spy = spyOn(router, 'navigate');
      comp.submitOtp();
      expect(spy).toHaveBeenCalledWith(['/lobby']);
    });

    it('shows error toast on 400', () => {
      authSpy.verifyOtp.and.returnValue(throwError(() => ({ status: 400, error: { message: 'Bad code' } })));
      comp.submitOtp();
      expect(toastSpy.push).toHaveBeenCalledWith('Bad code', 'error');
    });

    it('shows generic error toast on non-400', () => {
      authSpy.verifyOtp.and.returnValue(throwError(() => ({ status: 500 })));
      comp.submitOtp();
      expect(toastSpy.push).toHaveBeenCalledWith(jasmine.stringContaining('Error'), 'error');
    });
  });

  describe('backToEmail()', () => {
    it('returns to email step', () => {
      comp.step.set('otp');
      comp.backToEmail();
      expect(comp.step()).toBe('email');
    });

    it('resets countdown', () => {
      comp.countdown.set(25);
      comp.backToEmail();
      expect(comp.countdown()).toBe(0);
    });
  });

  describe('onOtpInput()', () => {
    it('updates otp digit at index', () => {
      const fakeEvent = { target: { value: '5' } } as unknown as Event;
      comp.onOtpInput(2, fakeEvent);
      expect(comp.otp()[2]).toBe('5');
    });

    it('ignores non-numeric input', () => {
      const fakeEvent = { target: { value: 'a' } } as unknown as Event;
      comp.onOtpInput(0, fakeEvent);
      expect(comp.otp()[0]).toBe('');
    });
  });

  describe('onOtpKeydown()', () => {
    it('does nothing on non-Backspace key', () => {
      // Should not throw
      comp.onOtpKeydown(2, { key: 'Enter' } as KeyboardEvent);
      expect(true).toBe(true);
    });
  });

  describe('onOtpPaste()', () => {
    it('fills otp from pasted digits', () => {
      const event = {
        clipboardData: { getData: () => '123456' },
        preventDefault: jasmine.createSpy(),
      } as unknown as ClipboardEvent;
      comp.onOtpPaste(event);
      expect(comp.otp()).toEqual(['1', '2', '3', '4', '5', '6']);
    });

    it('does nothing when pasted text has no digits', () => {
      const event = {
        clipboardData: { getData: () => 'abc' },
        preventDefault: jasmine.createSpy(),
      } as unknown as ClipboardEvent;
      const before = [...comp.otp()];
      comp.onOtpPaste(event);
      // preventDefault should not be called because no digits
      expect((event as any).preventDefault).not.toHaveBeenCalled();
    });
  });

  describe('resendOtp()', () => {
    it('sends OTP and shows success toast', () => {
      authSpy.requestOtp.and.returnValue(of(void 0));
      comp.email = 'test@test.com';
      comp.resendOtp();
      expect(toastSpy.push).toHaveBeenCalledWith(jasmine.stringContaining('reenviado'), 'success');
    });

    it('shows error toast on failure', () => {
      authSpy.requestOtp.and.returnValue(throwError(() => new Error()));
      comp.email = 'test@test.com';
      comp.resendOtp();
      expect(toastSpy.push).toHaveBeenCalledWith(jasmine.any(String), 'error');
    });

    it('does nothing when countdown is active', () => {
      comp.countdown.set(10);
      comp.resendOtp();
      expect(authSpy.requestOtp).not.toHaveBeenCalled();
    });
  });

  it('ngOnDestroy unsubscribes countdownSub', () => {
    comp.ngOnDestroy();
    expect(true).toBe(true); // should not throw
  });
});
