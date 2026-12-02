import { ComponentFixture, TestBed } from '@angular/core/testing';
import { EventosKafka } from './eventos-kafka';

describe('EventosKafka', () => {
  let component: EventosKafka;
  let fixture: ComponentFixture<EventosKafka>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EventosKafka],
    }).compileComponents();

    fixture = TestBed.createComponent(EventosKafka);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
