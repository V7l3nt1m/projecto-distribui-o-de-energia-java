import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CentralEnergetica } from './central-energetica';

describe('CentralEnergetica', () => {
  let component: CentralEnergetica;
  let fixture: ComponentFixture<CentralEnergetica>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CentralEnergetica],
    }).compileComponents();

    fixture = TestBed.createComponent(CentralEnergetica);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
