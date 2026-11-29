import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { LoginPage } from './login-page';
import { AuthService } from '../../../../core/services/auth.service';
import { ToastService } from '../../../../core/services/toast.service';

describe('LoginPage', () => {
  let fixture: ComponentFixture<LoginPage>;
  let comp: LoginPage;
  let authSpy: jasmine.SpyObj<AuthService>;
  let toastSpy: jasmine.SpyObj<ToastService>;
  let router: Router;

  beforeEach(async () => {
    authSpy = jasmine.createSpyObj('AuthService', ['requestOtp']);
    toastSpy = jasmine.createSpyObj('ToastService', ['push']);

    await TestBed.configureTestingModule({
      imports: [LoginPage],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: authSpy },
        { provide: ToastService, useValue: toastSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(LoginPage);
    comp = fixture.componentInstance;
    router = TestBed.inject(Router);
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('starts with loading false', () => expect(comp.loading()).toBe(false));

  it('submit does nothing when email is empty', () => {
    comp.email = '';
    comp.submit();
    expect(authSpy.requestOtp).not.toHaveBeenCalled();
  });

  it('submit navigates to /auth/verify on success', () => {
    authSpy.requestOtp.and.returnValue(of(void 0));
    const spy = spyOn(router, 'navigate');
    comp.email = 'test@test.com';
    comp.submit();
    expect(spy).toHaveBeenCalledWith(['/auth/verify'], jasmine.any(Object));
  });

  it('shows 404 toast when user not found', () => {
    authSpy.requestOtp.and.returnValue(throwError(() => ({ status: 404 })));
    comp.email = 'notfound@test.com';
    comp.submit();
    expect(toastSpy.push).toHaveBeenCalledWith(jasmine.stringContaining('No existe'), 'error');
  });

  it('shows generic toast on other errors', () => {
    authSpy.requestOtp.and.returnValue(throwError(() => ({ status: 500 })));
    comp.email = 'fail@test.com';
    comp.submit();
    expect(toastSpy.push).toHaveBeenCalledWith(jasmine.stringContaining('No se pudo'), 'error');
  });

  it('resets loading on error', () => {
    authSpy.requestOtp.and.returnValue(throwError(() => ({ status: 500 })));
    comp.email = 'fail@test.com';
    comp.submit();
    expect(comp.loading()).toBe(false);
  });

  it('does not call requestOtp when already loading', () => {
    comp.email = 'test@test.com';
    comp['loading'].set(true);
    comp.submit();
    expect(authSpy.requestOtp).not.toHaveBeenCalled();
  });
});
