import { Component } from '@angular/core';
import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { RoamingPetComponent } from './roaming-pet';
import type { CosmeticItem } from '../../../core/services/cosmetics.service';

function makePet(): CosmeticItem {
  return { id: 'pikachu', name: 'Pikachu', collection: 'pet', sprite: '/ani/pikachu.gif', price: 0, rarity: 'COMMON' } as unknown as CosmeticItem;
}

@Component({
  standalone: true,
  imports: [RoamingPetComponent],
  template: `<div style="width:400px;height:400px;position:relative"><app-roaming-pet [pet]="pet" /></div>`,
})
class TestHost {
  pet = makePet();
}

describe('RoamingPetComponent', () => {
  let fixture: ComponentFixture<TestHost>;
  let comp: RoamingPetComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [TestHost] }).compileComponents();
    fixture = TestBed.createComponent(TestHost);
    fixture.detectChanges();
    comp = fixture.debugElement.children[0].children[0].componentInstance as RoamingPetComponent;
  });

  afterEach(() => fixture.destroy());

  it('creates the component', () => expect(comp).toBeTruthy());

  it('facingLeft starts as false', () => {
    expect(comp.facingLeft()).toBe(false);
  });

  it('bubble starts as null', () => {
    expect(comp.bubble()).toBeNull();
  });

  it('onSpriteError changes /ani/ to /gen5/', () => {
    const img = document.createElement('img');
    img.src = 'http://localhost/ani/pikachu.gif';
    comp.onSpriteError({ target: img } as any);
    expect(img.src).toContain('/gen5/');
  });

  it('onSpriteError ignores images that do not have /ani/', () => {
    const img = document.createElement('img');
    img.src = 'http://localhost/gen5/pikachu.gif';
    comp.onSpriteError({ target: img } as any);
    expect(img.src).toContain('/gen5/');
  });

  it('ngOnDestroy does not throw', fakeAsync(() => {
    expect(() => comp.ngOnDestroy()).not.toThrow();
    tick(2000);
  }));
});
