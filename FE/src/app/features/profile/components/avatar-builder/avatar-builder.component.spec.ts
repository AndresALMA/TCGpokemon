import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AvatarBuilderComponent } from './avatar-builder.component';

describe('AvatarBuilderComponent', () => {
  let fixture: ComponentFixture<AvatarBuilderComponent>;
  let comp: AvatarBuilderComponent;

  beforeEach(async () => {
    localStorage.removeItem('avatar_builder_config');
    await TestBed.configureTestingModule({ imports: [AvatarBuilderComponent] }).compileComponents();
    fixture = TestBed.createComponent(AvatarBuilderComponent);
    comp = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    localStorage.removeItem('avatar_builder_config');
    fixture.destroy();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('has default skin tone of 1', () => {
    expect(comp.selectedSkin()).toBe(1);
  });

  it('activeCategory defaults to "skin"', () => {
    expect(comp.activeCategory()).toBe('skin');
  });

  it('categories list has expected entries', () => {
    const ids = comp.categories.map((c: any) => c.id);
    expect(ids).toContain('skin');
    expect(ids).toContain('hair');
    expect(ids).toContain('eyes');
    expect(ids).toContain('outfit');
  });

  it('composedSvg returns a non-empty string', () => {
    expect(comp.composedSvg().length).toBeGreaterThan(0);
    expect(comp.composedSvg()).toContain('<svg');
  });

  it('selectPreset emits the preset URL', () => {
    const emitted: string[] = [];
    comp.avatarCreated.subscribe((url: string) => emitted.push(url));
    comp.selectPreset('https://example.com/preset.png');
    expect(emitted).toContain('https://example.com/preset.png');
  });

  it('onConfirm emits a base64 data URL', () => {
    const emitted: string[] = [];
    comp.avatarCreated.subscribe((url: string) => emitted.push(url));
    comp.onConfirm();
    expect(emitted.length).toBe(1);
    expect(emitted[0]).toContain('data:image/svg+xml;base64,');
  });

  it('loads config from localStorage on init', () => {
    localStorage.setItem('avatar_builder_config', JSON.stringify({ skin: 3, hairStyle: 1, hairColor: 2, eyes: 0, outfit: 1, accessory: 0, background: 1, companion: 0 }));
    fixture.destroy();
    fixture = TestBed.createComponent(AvatarBuilderComponent);
    comp = fixture.componentInstance;
    fixture.detectChanges();
    expect(comp.selectedSkin()).toBe(3);
  });

  it('handles invalid localStorage data gracefully', () => {
    localStorage.setItem('avatar_builder_config', 'NOT_JSON{{{');
    expect(() => {
      fixture.destroy();
      fixture = TestBed.createComponent(AvatarBuilderComponent);
      comp = fixture.componentInstance;
      fixture.detectChanges();
    }).not.toThrow();
  });
});
