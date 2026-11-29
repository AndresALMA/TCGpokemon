import { ComponentFixture, TestBed } from '@angular/core/testing';
import { PetViewerComponent } from './pet-viewer';

describe('PetViewerComponent', () => {
  let fixture: ComponentFixture<PetViewerComponent>;
  let comp: PetViewerComponent;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [PetViewerComponent] }).compileComponents();
    fixture = TestBed.createComponent(PetViewerComponent);
    comp = fixture.componentInstance;
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('shows pet-silhouette when no glbPath provided', () => {
    expect(el.querySelector('.pet-silhouette')).toBeTruthy();
  });

  it('does not render model-viewer when glbPath is null', () => {
    expect(el.querySelector('model-viewer')).toBeNull();
  });

  it('renders model-viewer when glbPath is provided', () => {
    fixture.componentRef.setInput('glbPath', '/pets/mewtwo.glb');
    fixture.detectChanges();
    expect(el.querySelector('model-viewer')).toBeTruthy();
  });

  it('has default size md', () => expect(comp.size()).toBe('md'));
  it('has default animating false', () => expect(comp.animating()).toBe(false));
  it('has default cameraControls false', () => expect(comp.cameraControls()).toBe(false));
  it('has default autoRotate true', () => expect(comp.autoRotate()).toBe(true));
  it('has default animationState idle', () => expect(comp.animationState()).toBe('idle'));
});
