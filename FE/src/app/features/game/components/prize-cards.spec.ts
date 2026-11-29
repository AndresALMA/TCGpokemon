import { ComponentFixture, TestBed } from '@angular/core/testing';
import { PrizeCardsComponent } from './prize-cards';

describe('PrizeCardsComponent', () => {
  let fixture: ComponentFixture<PrizeCardsComponent>;
  let nativeEl: HTMLElement;

  function setPrizeCount(count: number): void {
    fixture.componentRef.setInput('prizeCount', count);
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PrizeCardsComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(PrizeCardsComponent);
    nativeEl = fixture.nativeElement as HTMLElement;
  });

  it('shows 6 slots in a 2x3 grid for 6 prizes', () => {
    setPrizeCount(6);
    const slots = nativeEl.querySelectorAll('[data-testid="prize-slot"]');
    expect(slots.length).toBe(6);
  });

  it('shows filled (face-down) slots for remaining prizes', () => {
    setPrizeCount(4);
    const slots = nativeEl.querySelectorAll('[data-testid="prize-slot"]');
    const filledSlots = nativeEl.querySelectorAll('[data-testid="prize-filled"]');
    expect(filledSlots.length).toBe(4);
    expect(slots.length).toBe(6);
  });

  it('shows empty slots for taken prizes', () => {
    setPrizeCount(3);
    const emptySlots = nativeEl.querySelectorAll('[data-testid="prize-empty"]');
    expect(emptySlots.length).toBe(3); // 6 - 3 = 3 empty
  });

  it('shows remaining count text', () => {
    setPrizeCount(5);
    expect(nativeEl.textContent).toContain('5');
    expect(nativeEl.textContent).toContain('Premios');
  });

  it('shows 0 remaining count text when all taken', () => {
    setPrizeCount(0);
    expect(nativeEl.textContent).toContain('0');
  });

  it('shows all 6 slots as empty when all prizes taken', () => {
    setPrizeCount(0);
    const emptySlots = nativeEl.querySelectorAll('[data-testid="prize-empty"]');
    expect(emptySlots.length).toBe(6);
  });

  it('shows total of 6 slot containers regardless of count', () => {
    setPrizeCount(2);
    const slots = nativeEl.querySelectorAll('[data-testid="prize-slot"]');
    expect(slots.length).toBe(6);
  });
});
