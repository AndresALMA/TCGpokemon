import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AvatarViewerComponent } from './avatar-viewer';

describe('AvatarViewerComponent', () => {
  let fixture: ComponentFixture<AvatarViewerComponent>;
  let comp: AvatarViewerComponent;
  let el: HTMLElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [AvatarViewerComponent] }).compileComponents();
    fixture = TestBed.createComponent(AvatarViewerComponent);
    comp = fixture.componentInstance;
    fixture.componentRef.setInput('src', '/avatars/trainer.glb');
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('renders a model-viewer element', () => {
    expect(el.querySelector('model-viewer')).toBeTruthy();
  });

  it('sets src attribute on model-viewer', () => {
    const mv = el.querySelector('model-viewer');
    expect(mv?.getAttribute('src')).toBe('/avatars/trainer.glb');
  });
});
