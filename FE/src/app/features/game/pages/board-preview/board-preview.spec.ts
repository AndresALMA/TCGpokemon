import { ComponentFixture, TestBed } from '@angular/core/testing';
import { BoardPreviewPage, BOARD_ASSETS } from './board-preview';

describe('BoardPreviewPage', () => {
  let fixture: ComponentFixture<BoardPreviewPage>;
  let comp: BoardPreviewPage;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [BoardPreviewPage] }).compileComponents();
    fixture = TestBed.createComponent(BoardPreviewPage);
    comp = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('creates the component', () => expect(comp).toBeTruthy());

  it('has default boardTheme fire', () => expect(comp.currentBoardTheme).toBe('fire'));

  it('assets.cardBack points to ptcgl path', () => {
    expect(comp.assets.cardBack).toContain('cardBack');
  });

  it('assets.mat points to a Gameboard asset', () => {
    expect(comp.assets.mat).toContain('Gameboard');
  });

  it('playerHand has 6 cards', () => expect(comp.playerHand.length).toBe(6));

  it('opponentBench has at least 1 card', () => expect(comp.opponentBench.length).toBeGreaterThan(0));

  it('BOARD_ASSETS.cardBack is exported', () => {
    expect(BOARD_ASSETS.cardBack).toContain('cardBack');
  });
});
