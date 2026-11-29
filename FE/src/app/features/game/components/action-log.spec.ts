import { ComponentFixture, TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { ActionLogComponent } from './action-log';
import { ActionLogService } from '../../../core/services/action-log.service';

describe('ActionLogComponent', () => {
  let fixture: ComponentFixture<ActionLogComponent>;
  let el: HTMLElement;
  let fakeService: { items: ReturnType<typeof signal> };

  beforeEach(async () => {
    fakeService = { items: signal<any[]>([]) };

    await TestBed.configureTestingModule({
      imports: [ActionLogComponent],
      providers: [{ provide: ActionLogService, useValue: fakeService }],
    }).compileComponents();

    fixture = TestBed.createComponent(ActionLogComponent);
    el = fixture.nativeElement as HTMLElement;
    fixture.detectChanges();
  });

  it('creates the component', () => expect(fixture.componentInstance).toBeTruthy());

  it('renders no items when list is empty', () => {
    expect(el.querySelectorAll('[data-testid="action-log-item"]').length).toBe(0);
  });

  it('renders one item per log entry', () => {
    fakeService.items.set([
      { id: 1, message: 'Pikachu atacó', turn: 1 },
      { id: 2, message: 'Charizard fue KO', turn: 2 },
    ]);
    fixture.detectChanges();
    const items = el.querySelectorAll('[data-testid="action-log-item"]');
    expect(items.length).toBe(2);
    expect(el.textContent).toContain('Pikachu atacó');
    expect(el.textContent).toContain('Charizard fue KO');
  });

  it('shows turn number for each item', () => {
    fakeService.items.set([{ id: 1, message: 'Algo', turn: 5 }]);
    fixture.detectChanges();
    expect(el.textContent).toContain('T5');
  });
});
