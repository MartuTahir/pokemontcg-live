import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CardPreview } from './card-preview';

describe('CardPreview (MB-01 esqueleto)', () => {
  let fixture: ComponentFixture<CardPreview>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CardPreview],
    }).compileComponents();

    fixture = TestBed.createComponent(CardPreview);
    fixture.detectChanges();
  });

  const frame = (): HTMLElement | null =>
    fixture.nativeElement.querySelector('[data-testid="card-preview-frame"]');

  it('se monta sin abrir el overlay (open por default en false)', () => {
    expect(fixture.componentInstance.open()).toBeFalse();
    expect(frame()).toBeNull();
  });

  it('muestra el marco de carta ampliado cuando open pasa a true', () => {
    fixture.componentRef.setInput('open', true);
    fixture.detectChanges();
    expect(frame()).not.toBeNull();
  });

  it('emite `closed` cuando el overlay pide cerrarse', () => {
    fixture.componentRef.setInput('open', true);
    fixture.detectChanges();

    let closedEmitted = false;
    fixture.componentInstance.closed.subscribe(() => (closedEmitted = true));

    fixture.componentInstance.onClose();

    expect(closedEmitted).toBeTrue();
  });
});
