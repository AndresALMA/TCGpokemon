import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { RegisterPage } from './register-page';
import { AuthService } from '../../../../core/services/auth.service';
import { PlayerService } from '../../../../core/services/player.service';
import { ToastService } from '../../../../core/services/toast.service';

describe('RegisterPage', () => {
  let fixture: ComponentFixture<RegisterPage>;
  let comp: RegisterPage;
  let authSpy: jasmine.SpyObj<AuthService>;
  let playersSpy: jasmine.SpyObj<PlayerService>;
  let toastSpy: jasmine.SpyObj<ToastService>;
  let router: Router;

  beforeEach(async () => {
    authSpy = jasmine.createSpyObj('AuthService', ['requestOtp']);
    playersSpy = jasmine.createSpyObj('PlayerService', ['create']);
    toastSpy = jasmine.createSpyObj('ToastService', ['push']);

    await TestBed.configureTestingModule({
      imports: [RegisterPage],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: authSpy },
        { provide: PlayerService, useValue: playersSpy },
        { provide: ToastService, useValue: toastSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(RegisterPage);
    comp = fixture.componentInstance;
    router = TestBed.inject(Router);
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('starts with loading false', () => expect(comp.loading()).toBe(false));

  it('validate() sets usernameError when username is empty', () => {
    comp.username = '';
    comp.email = 'a@b.com';
    comp.submit();
    expect(comp.usernameError()).toContain('requerido');
  });

  it('validate() sets usernameError when username is too short', () => {
    comp.username = 'ab';
    comp.email = 'a@b.com';
    comp.submit();
    expect(comp.usernameError()).toContain('3');
  });

  it('validate() sets emailError when email is empty', () => {
    comp.username = 'validUser';
    comp.email = '';
    comp.submit();
    expect(comp.emailError()).toContain('requerido');
  });

  it('validate() sets emailError when email format is invalid', () => {
    comp.username = 'validUser';
    comp.email = 'invalid-email';
    comp.submit();
    expect(comp.emailError()).toContain('inválido');
  });

  it('navigates to verify on success', () => {
    playersSpy.create.and.returnValue(of({} as any));
    authSpy.requestOtp.and.returnValue(of(void 0));
    const spy = spyOn(router, 'navigate');
    comp.username = 'ashketchum';
    comp.email = 'ash@pokemon.com';
    comp.submit();
    expect(spy).toHaveBeenCalledWith(['/auth/verify'], jasmine.any(Object));
  });

  it('sets emailError on 400 email conflict', () => {
    playersSpy.create.and.returnValue(
      throwError(() => ({ status: 400, error: { message: 'Email already exists' } })),
    );
    comp.username = 'newuser';
    comp.email = 'taken@pokemon.com';
    comp.submit();
    expect(comp.emailError()).toContain('email');
  });

  it('sets usernameError on 400 username conflict', () => {
    playersSpy.create.and.returnValue(
      throwError(() => ({ status: 400, error: { message: 'Username already exists' } })),
    );
    comp.username = 'takenUser';
    comp.email = 'new@pokemon.com';
    comp.submit();
    expect(comp.usernameError()).toContain('nombre de usuario');
  });

  it('shows generic toast on unexpected error', () => {
    playersSpy.create.and.returnValue(throwError(() => ({ status: 500 })));
    comp.username = 'user123';
    comp.email = 'valid@pokemon.com';
    comp.submit();
    expect(toastSpy.push).toHaveBeenCalledWith(jasmine.stringContaining('No se pudo'), 'error');
  });
});
