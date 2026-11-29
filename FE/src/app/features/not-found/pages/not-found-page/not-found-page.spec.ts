import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { Title } from '@angular/platform-browser';
import { NotFoundPage } from './not-found-page';
import { ParticleBackgroundComponent } from '../../../profile/components/particle-background/particle-background.component';
import { Component, input } from '@angular/core';

// Stub particle background to avoid canvas animations in tests
@Component({ selector: 'app-particle-background', standalone: true, template: '' })
class ParticleBackgroundStub {
  readonly theme = input.required<string>();
}

describe('NotFoundPage', () => {
  let fixture: ComponentFixture<NotFoundPage>;
  let comp: NotFoundPage;
  let router: Router;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [NotFoundPage],
      providers: [provideRouter([])],
    })
      .overrideComponent(NotFoundPage, {
        remove: { imports: [ParticleBackgroundComponent] },
        add: { imports: [ParticleBackgroundStub] },
      })
      .compileComponents();

    fixture = TestBed.createComponent(NotFoundPage);
    comp = fixture.componentInstance;
    router = TestBed.inject(Router);
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('sets page title on init', () => {
    const title = TestBed.inject(Title);
    expect(title.getTitle()).toContain('404');
  });

  it('picks 3 dancers on init', () => {
    expect(comp.dancers().length).toBe(3);
  });

  it('dancers are distinct', () => {
    const dancers = comp.dancers();
    const unique = new Set(dancers);
    expect(unique.size).toBe(3);
  });

  it('spriteUrl returns a pokemonshowdown URL', () => {
    expect(comp.spriteUrl('pikachu')).toContain('pokemonshowdown');
    expect(comp.spriteUrl('pikachu')).toContain('pikachu');
  });

  it('onSpriteError replaces /ani/ with /gen5/', () => {
    const img = document.createElement('img');
    img.src = 'https://play.pokemonshowdown.com/sprites/ani/pikachu.gif';
    comp.onSpriteError({ target: img } as unknown as Event);
    expect(img.src).toContain('/gen5/');
  });

  it('onSpriteError does nothing when URL does not contain /ani/', () => {
    const img = document.createElement('img');
    img.src = 'https://play.pokemonshowdown.com/sprites/gen5/pikachu.png';
    const original = img.src;
    comp.onSpriteError({ target: img } as unknown as Event);
    expect(img.src).toBe(original);
  });

  it('goHome navigates to /lobby', () => {
    const spy = spyOn(router, 'navigate');
    comp.goHome();
    expect(spy).toHaveBeenCalledWith(['/lobby']);
  });

  it('renders a 404 text in the DOM', () => {
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('404');
  });
});
