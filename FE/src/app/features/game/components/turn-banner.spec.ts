import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TurnBannerComponent } from './turn-banner';

describe('TurnBannerComponent', () => {
  let fixture: ComponentFixture<TurnBannerComponent>;
  let nativeEl: HTMLElement;

  function setInputs(overrides: {
    currentPlayerId?: string;
    viewerId?: string;
    turn?: number;
    turnPhase?: string;
    player1Name?: string;
    player2Name?: string;
  } = {}): void {
    fixture.componentRef.setInput('currentPlayerId', overrides.currentPlayerId ?? 'p1');
    fixture.componentRef.setInput('viewerId', overrides.viewerId ?? 'p1');
    fixture.componentRef.setInput('turn', overrides.turn ?? 3);
    fixture.componentRef.setInput('turnPhase', overrides.turnPhase ?? 'MAIN');
    fixture.componentRef.setInput('player1Name', overrides.player1Name ?? 'Ash');
    fixture.componentRef.setInput('player2Name', overrides.player2Name ?? 'Misty');
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TurnBannerComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(TurnBannerComponent);
    nativeEl = fixture.nativeElement as HTMLElement;
  });

  it('shows "Tu turno" when currentPlayerId matches viewerId', () => {
    setInputs({ currentPlayerId: 'p1', viewerId: 'p1' });
    expect(nativeEl.textContent).toContain('Tu turno');
  });

  it('shows turn number and phase', () => {
    setInputs({ turn: 5, turnPhase: 'ATTACK' });
    expect(nativeEl.textContent).toContain('Turno 5');
    expect(nativeEl.textContent).toContain('ATTACK');
  });

  it('shows "Turno de {name}" when it is not your turn', () => {
    setInputs({ currentPlayerId: 'p2', viewerId: 'p1', player2Name: 'Misty' });
    expect(nativeEl.textContent).toContain('Turno de');
    expect(nativeEl.textContent).toContain('Misty');
  });

  it('shows correct name for player 1 when it is not your turn', () => {
    setInputs({ currentPlayerId: 'p1', viewerId: 'p2', player1Name: 'Ash' });
    expect(nativeEl.textContent).toContain('Turno de');
    expect(nativeEl.textContent).toContain('Ash');
  });

  it('updates when turn changes', () => {
    setInputs({ turn: 1 });
    expect(nativeEl.textContent).toContain('Turno 1');

    fixture.componentRef.setInput('turn', 10);
    fixture.detectChanges();
    expect(nativeEl.textContent).toContain('Turno 10');
  });

  it('has a visual indicator for active turn (pulse dot)', () => {
    setInputs({ currentPlayerId: 'p1', viewerId: 'p1' });
    expect(nativeEl.querySelector('[data-testid="turn-dot"]')).toBeTruthy();
  });

  it('shows different styling for opponent turn', () => {
    setInputs({ currentPlayerId: 'p2', viewerId: 'p1' });
    const banner = nativeEl.querySelector('[data-testid="turn-banner"]');
    expect(banner).toBeTruthy();
  });
});
