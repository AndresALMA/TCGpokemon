import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  ViewChild,
  output,
  signal,
} from '@angular/core';

const RPM_SUBDOMAIN = 'pokemon-tcg-tpi';
const RPM_PARAMS    = 'frameApi&clearCache';

@Component({
  selector: 'app-avatar-creator',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="relative w-full h-full rounded-2xl overflow-hidden border border-white/10">
      @if (loading()) {
        <div class="absolute inset-0 flex flex-col items-center justify-center gap-3 bg-[#0a0a0f] z-10">
          <span class="w-8 h-8 border-2 border-holo-via/30 border-t-holo-via rounded-full animate-spin"></span>
          <p class="text-xs text-slate-500 font-body">Cargando creador de avatar…</p>
        </div>
      }
      <iframe
        #rpmFrame
        [src]="rpmUrl"
        allow="camera *; microphone *; clipboard-write"
        class="w-full h-full border-0"
        (load)="onFrameLoad()">
      </iframe>
    </div>
  `,
})
export class AvatarCreatorComponent implements OnInit, OnDestroy {
  @ViewChild('rpmFrame') frameRef!: ElementRef<HTMLIFrameElement>;

  readonly avatarCreated = output<string>();

  readonly loading = signal(true);
  readonly rpmUrl  = `https://${RPM_SUBDOMAIN}.readyplayer.me/avatar?${RPM_PARAMS}`;

  private messageHandler = (event: MessageEvent) => this.handleMessage(event);

  ngOnInit(): void {
    window.addEventListener('message', this.messageHandler);
  }

  ngOnDestroy(): void {
    window.removeEventListener('message', this.messageHandler);
  }

  onFrameLoad(): void {
    this.loading.set(false);
  }

  private handleMessage(event: MessageEvent): void {
    if (!event.origin.includes('readyplayer.me')) return;

    try {
      const data = typeof event.data === 'string' ? JSON.parse(event.data) : event.data;
      if (data?.source === 'readyplayerme' && data?.eventName === 'v1.avatar.exported') {
        const url: string = data.data?.url ?? data.data?.avatarUrl ?? '';
        if (url) this.avatarCreated.emit(url);
      }
    } catch {
      // ignore non-JSON messages
    }
  }
}
