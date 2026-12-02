import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ConsumerNodes } from './consumer-nodes';

describe('ConsumerNodes', () => {
  let component: ConsumerNodes;
  let fixture: ComponentFixture<ConsumerNodes>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ConsumerNodes],
    }).compileComponents();

    fixture = TestBed.createComponent(ConsumerNodes);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
