import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of, Subject } from 'rxjs';
import { ChatComponent } from './chat';
import { WebSocketService, ChatMessage } from '../../../core/services/websocket.service';
import { GameService } from '../../../core/services/game.service';

describe('ChatComponent', () => {
  let fixture: ComponentFixture<ChatComponent>;
  let comp: ChatComponent;
  let el: HTMLElement;
  let chatSubject: Subject<ChatMessage>;
  let wsSpy: jasmine.SpyObj<WebSocketService>;
  let gameSpy: jasmine.SpyObj<GameService>;

  beforeEach(async () => {
    chatSubject = new Subject<ChatMessage>();
    wsSpy = jasmine.createSpyObj('WebSocketService', ['sendChat']);
    (wsSpy as any).chat$ = chatSubject.asObservable();
    gameSpy = jasmine.createSpyObj('GameService', ['getChatHistory']);
    gameSpy.getChatHistory.and.returnValue(of([]));

    await TestBed.configureTestingModule({
      imports: [ChatComponent],
      providers: [
        { provide: WebSocketService, useValue: wsSpy },
        { provide: GameService, useValue: gameSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ChatComponent);
    comp = fixture.componentInstance;
    fixture.componentRef.setInput('gameId', 'game-1');
    fixture.componentRef.setInput('viewerId', 'player-1');
    fixture.componentRef.setInput('username', 'Ash');
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('shows empty state when no messages', () => {
    expect(el.textContent).toContain('Sin mensajes aún');
  });

  it('renders received chat messages', () => {
    chatSubject.next({ playerId: 'player-2', username: 'Gary', text: 'Hola!', gameId: 'game-1', sentAt: '' });
    fixture.detectChanges();
    expect(el.textContent).toContain('Gary');
    expect(el.textContent).toContain('Hola!');
  });

  it('send() calls ws.sendChat and clears draft', () => {
    comp['draft'] = 'Vamos!';
    comp['send']();
    expect(wsSpy.sendChat).toHaveBeenCalledWith('game-1', jasmine.objectContaining({ text: 'Vamos!' }));
    expect(comp['draft']).toBe('');
  });

  it('send() does nothing when draft is blank', () => {
    comp['draft'] = '   ';
    comp['send']();
    expect(wsSpy.sendChat).not.toHaveBeenCalled();
  });

  it('loads persisted history on init', () => {
    expect(gameSpy.getChatHistory).toHaveBeenCalledWith('game-1');
  });

  it('renders persisted history returned by the backend', async () => {
    gameSpy.getChatHistory.and.returnValue(
      of([{ playerId: 'player-2', username: 'Gary', text: 'GG', gameId: 'game-1', sentAt: '1' }]),
    );

    const f = TestBed.createComponent(ChatComponent);
    f.componentRef.setInput('gameId', 'game-1');
    f.componentRef.setInput('viewerId', 'player-1');
    f.componentRef.setInput('username', 'Ash');
    f.detectChanges();

    expect((f.nativeElement as HTMLElement).textContent).toContain('GG');
  });

  it('unsubscribes on destroy', () => {
    const sub = comp['sub'];
    spyOn(sub!, 'unsubscribe');
    comp.ngOnDestroy();
    expect(sub!.unsubscribe).toHaveBeenCalled();
  });
});
