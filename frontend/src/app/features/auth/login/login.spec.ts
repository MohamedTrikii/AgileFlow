import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { Login } from './login';

describe('Login', () => {
  const auth = { login: vi.fn() };

  beforeEach(async () => {
    vi.resetAllMocks();
    await TestBed.configureTestingModule({
      imports: [Login],
      providers: [provideRouter([]), { provide: AuthService, useValue: auth }],
    }).compileComponents();
    vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  });

  function setup(returnUrl?: string) {
    const fixture = TestBed.createComponent(Login);
    if (returnUrl) {
      fixture.componentRef.setInput('returnUrl', returnUrl);
    }
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const type = (name: string, value: string) => {
      const input = el.querySelector(`[formControlName="${name}"]`) as HTMLInputElement;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    };
    const submit = () => {
      (el.querySelector('button[type="submit"]') as HTMLButtonElement).click();
      fixture.detectChanges();
    };
    return { el, type, submit };
  }

  it('validates the fields before calling the API', () => {
    const { el, type, submit } = setup();
    type('email', 'not-an-email');
    submit();

    expect(auth.login).not.toHaveBeenCalled();
    expect(el.textContent).toContain('Enter a valid email');
    expect(el.textContent).toContain('Password is required');
  });

  it('signs in and goes back to the requested page', () => {
    auth.login.mockReturnValue(of({}));
    const { type, submit } = setup('/projects');
    type('email', ' lead@agileflow.io ');
    type('password', 'pw');
    submit();

    expect(auth.login).toHaveBeenCalledWith('lead@agileflow.io', 'pw');
    expect(TestBed.inject(Router).navigateByUrl).toHaveBeenCalledWith('/projects');
  });

  it.each(['//evil.example.com', '/\\evil.example.com', 'https://evil.example.com'])(
    'ignores the return URL %s that points to another site',
    (returnUrl) => {
      auth.login.mockReturnValue(of({}));
      const { type, submit } = setup(returnUrl);
      type('email', 'lead@agileflow.io');
      type('password', 'pw');
      submit();

      expect(TestBed.inject(Router).navigateByUrl).toHaveBeenCalledWith('/');
    },
  );

  it('shows one message for refused credentials', () => {
    auth.login.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 401 })));
    const { el, type, submit } = setup();
    type('email', 'lead@agileflow.io');
    type('password', 'wrong');
    submit();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Invalid email or password.');
  });

  it('explains when the server cannot be reached', () => {
    auth.login.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 0 })));
    const { el, type, submit } = setup();
    type('email', 'lead@agileflow.io');
    type('password', 'pw');
    submit();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Cannot reach the server');
  });
});
