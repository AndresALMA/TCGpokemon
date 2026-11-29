import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ParticleBackgroundComponent } from './particle-background.component';

describe('ParticleBackgroundComponent', () => {
  let fixture: ComponentFixture<ParticleBackgroundComponent>;
  let comp: ParticleBackgroundComponent;
  let el: HTMLElement;
  let rafSpy: jasmine.Spy;

  function setup(theme = 'psychic') {
    // Prevent infinite rAF loop from hanging the test runner
    rafSpy = spyOn(window, 'requestAnimationFrame').and.returnValue(0 as any);

    TestBed.configureTestingModule({ imports: [ParticleBackgroundComponent] }).compileComponents();
    fixture = TestBed.createComponent(ParticleBackgroundComponent);
    comp = fixture.componentInstance;
    fixture.componentRef.setInput('theme', theme);
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
  }

  afterEach(() => {
    // Ensure cleanup does not throw even with mocked rAF
    try { comp.ngOnDestroy(); } catch { /* ignore */ }
    TestBed.resetTestingModule();
  });

  it('creates with psychic theme', () => {
    setup('psychic');
    expect(comp).toBeTruthy();
  });

  it('renders a canvas element', () => {
    setup('fire');
    expect(el.querySelector('canvas')).toBeTruthy();
  });

  it('creates with fire theme', () => {
    setup('fire');
    expect(comp).toBeTruthy();
  });

  it('creates with water theme', () => {
    setup('water');
    expect(comp).toBeTruthy();
  });

  it('creates with grass theme', () => {
    setup('grass');
    expect(comp).toBeTruthy();
  });

  it('creates with electric theme', () => {
    setup('electric');
    expect(comp).toBeTruthy();
  });

  it('cleans up on destroy', () => {
    setup('psychic');
    expect(() => comp.ngOnDestroy()).not.toThrow();
  });
});
