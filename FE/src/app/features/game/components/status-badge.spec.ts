import { ComponentFixture, TestBed } from '@angular/core/testing';
import { StatusBadgeComponent } from './status-badge';
import { StatusEffectSet } from '../../../shared/models/game.model';

describe('StatusBadgeComponent', () => {
  let fixture: ComponentFixture<StatusBadgeComponent>;
  let nativeEl: HTMLElement;

  function createStatus(overrides: Partial<StatusEffectSet> = {}): StatusEffectSet {
    return {
      burned: false,
      poisoned: false,
      exclusiveCondition: null,
      exclusiveConditionAppliedTurn: null,
      ...overrides,
    };
  }

  function setStatus(overrides: Partial<StatusEffectSet> = {}): void {
    fixture.componentRef.setInput('statusConditions', createStatus(overrides));
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [StatusBadgeComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(StatusBadgeComponent);
    nativeEl = fixture.nativeElement as HTMLElement;
    // Note: detectChanges is called in each test via setStatus()
  });

  it('shows nothing when no status conditions are active', () => {
    setStatus();
    expect(nativeEl.textContent?.trim()).toBe('');
  });

  it('shows burned badge when burned is true', () => {
    setStatus({ burned: true });
    expect(nativeEl.textContent).toContain('🔥');
    expect(nativeEl.querySelector('[aria-label="Quemado"]')).toBeTruthy();
  });

  it('shows poisoned badge when poisoned is true', () => {
    setStatus({ poisoned: true });
    expect(nativeEl.textContent).toContain('☠️');
    expect(nativeEl.querySelector('[aria-label="Envenenado"]')).toBeTruthy();
  });

  it('shows asleep badge when exclusiveCondition is ASLEEP', () => {
    setStatus({ exclusiveCondition: 'ASLEEP', exclusiveConditionAppliedTurn: 2 });
    expect(nativeEl.textContent).toContain('💤');
    expect(nativeEl.querySelector('[aria-label="Dormido"]')).toBeTruthy();
  });

  it('shows confused badge when exclusiveCondition is CONFUSED', () => {
    setStatus({ exclusiveCondition: 'CONFUSED', exclusiveConditionAppliedTurn: 3 });
    expect(nativeEl.textContent).toContain('😵');
    expect(nativeEl.querySelector('[aria-label="Confuso"]')).toBeTruthy();
  });

  it('shows paralyzed badge when exclusiveCondition is PARALYZED', () => {
    setStatus({ exclusiveCondition: 'PARALYZED', exclusiveConditionAppliedTurn: 1 });
    expect(nativeEl.textContent).toContain('⚡');
    expect(nativeEl.querySelector('[aria-label="Paralizado"]')).toBeTruthy();
  });

  it('shows multiple status badges simultaneously', () => {
    setStatus({ burned: true, poisoned: true, exclusiveCondition: 'ASLEEP', exclusiveConditionAppliedTurn: 4 });
    expect(nativeEl.textContent).toContain('🔥');
    expect(nativeEl.textContent).toContain('☠️');
    expect(nativeEl.textContent).toContain('💤');
  });

  it('has role="status" on the container', () => {
    setStatus({ burned: true });
    expect(nativeEl.querySelector('[role="status"]')).toBeTruthy();
  });
});
