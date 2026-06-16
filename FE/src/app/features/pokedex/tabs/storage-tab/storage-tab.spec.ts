import { CdkVirtualScrollViewport } from '@angular/cdk/scrolling';
import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { of } from 'rxjs';

import { CardService } from '../../../../core/services/card.service';
import { Card } from '../../../../shared/models/card.model';
import { PokedexStorageTab } from './storage-tab';

function makeCards(n: number): Card[] {
  return Array.from({ length: n }, (_, i) => ({
    id: `xy1-${i}`,
    name: `Carta ${i}`,
    type: 'POKEMON_BASICO',
    elementType: 'GRASS',
    imageUrl: '',
    setCode: 'xy1',
  }));
}

describe('PokedexStorageTab (#238)', () => {
  let fixture: ComponentFixture<PokedexStorageTab>;

  function configure(total: number): void {
    const cards = makeCards(total);
    TestBed.configureTestingModule({
      imports: [PokedexStorageTab],
      providers: [
        {
          provide: CardService,
          useValue: {
            // Single page (size === total) so the expand() pager stops at once.
            searchCards: () => of({ content: cards, total, page: 1, size: total }),
          },
        },
      ],
    });
  }

  it('Virtual Scroll: renderiza muchos menos nodos que el total del catálogo', fakeAsync(() => {
    configure(146);
    fixture = TestBed.createComponent(PokedexStorageTab);
    fixture.detectChanges();

    const viewport = fixture.debugElement.query(By.directive(CdkVirtualScrollViewport))
      .componentInstance as CdkVirtualScrollViewport;
    viewport.elementRef.nativeElement.style.height = '300px';
    viewport.checkViewportSize();
    fixture.detectChanges();
    tick();
    fixture.detectChanges();

    const rendered = fixture.nativeElement.querySelectorAll('app-card-cell').length;
    expect(rendered).toBeGreaterThan(0);
    expect(rendered).toBeLessThan(146);
  }));

  it('filtra por nombre', () => {
    configure(10);
    fixture = TestBed.createComponent(PokedexStorageTab);
    fixture.detectChanges();

    const input = fixture.nativeElement.querySelector(
      '[data-testid="search"]',
    ) as HTMLInputElement;
    input.value = 'Carta 3';
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-testid="empty"]')).toBeNull();
  });
});
