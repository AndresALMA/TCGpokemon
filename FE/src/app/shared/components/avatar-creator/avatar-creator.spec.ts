import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AvatarCreatorComponent } from './avatar-creator';

describe('AvatarCreatorComponent', () => {
  let fixture: ComponentFixture<AvatarCreatorComponent>;
  let comp: AvatarCreatorComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AvatarCreatorComponent],
    })
    .overrideComponent(AvatarCreatorComponent, {
      set: { template: '<div class="rpm-stub"></div>' },
    })
    .compileComponents();

    fixture = TestBed.createComponent(AvatarCreatorComponent);
    comp = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => fixture.destroy());

  it('creates the component', () => expect(comp).toBeTruthy());

  it('starts in loading state', () => {
    expect(comp.loading()).toBe(true);
  });

  it('sets loading to false after frame load', () => {
    comp.onFrameLoad();
    expect(comp.loading()).toBe(false);
  });

  it('emits avatarCreated when receiving valid RPM message', () => {
    const emitted: string[] = [];
    comp.avatarCreated.subscribe((url: string) => emitted.push(url));

    const data = JSON.stringify({
      source: 'readyplayerme',
      eventName: 'v1.avatar.exported',
      data: { url: 'https://models.readyplayer.me/avatar.glb' },
    });
    window.dispatchEvent(new MessageEvent('message', {
      origin: 'https://readyplayer.me',
      data,
    }));
    expect(emitted).toContain('https://models.readyplayer.me/avatar.glb');
  });

  it('does not emit for messages from other origins', () => {
    const emitted: string[] = [];
    comp.avatarCreated.subscribe((url: string) => emitted.push(url));

    const data = JSON.stringify({
      source: 'readyplayerme',
      eventName: 'v1.avatar.exported',
      data: { url: 'https://example.com/avatar.glb' },
    });
    window.dispatchEvent(new MessageEvent('message', { origin: 'https://evil.com', data }));
    expect(emitted.length).toBe(0);
  });

  it('does not emit when event source is not readyplayerme', () => {
    const emitted: string[] = [];
    comp.avatarCreated.subscribe((url: string) => emitted.push(url));

    const data = JSON.stringify({ source: 'other', eventName: 'v1.avatar.exported', data: { url: 'x' } });
    window.dispatchEvent(new MessageEvent('message', { origin: 'https://readyplayer.me', data }));
    expect(emitted.length).toBe(0);
  });

  it('ngOnDestroy removes message listener', () => {
    const spy = spyOn(window, 'removeEventListener');
    comp.ngOnDestroy();
    expect(spy).toHaveBeenCalledWith('message', jasmine.any(Function));
  });

  it('rpmUrl contains readyplayer.me domain', () => {
    expect(comp.rpmUrl).toContain('readyplayer.me');
  });
});
