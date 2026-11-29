import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AprenderPage } from './aprender-page';
import { provideRouter } from '@angular/router';

describe('AprenderPage', () => {
  let component: AprenderPage;
  let fixture: ComponentFixture<AprenderPage>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AprenderPage],
      providers: [provideRouter([])]
    }).compileComponents();

    fixture = TestBed.createComponent(AprenderPage);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create the component', () => {
    expect(component).toBeTruthy();
  });

  it('should have basic tab active by default', () => {
    expect(component.activeTab()).toBe('basic');
  });

  it('should change the active tab when selectTab is called', () => {
    component.selectTab('mechanics');
    expect(component.activeTab()).toBe('mechanics');

    component.selectTab('tips');
    expect(component.activeTab()).toBe('tips');
  });

  it('should render correct number of mechanics steps', () => {
    expect(component.mechanics().length).toBe(3);
    expect(component.mechanics()[0].title).toBe('Fase de Preparación');
  });

  it('should render correct number of tips', () => {
    expect(component.tips().length).toBe(4);
    expect(component.tips()[0].title).toBe('La regla del primer turno');
  });
});
