import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GbaConfirm } from './gba-confirm';

@Component({
  imports: [GbaConfirm],
  template: `
    <gba-confirm
      [open]="open"
      title="¿Seguro?"
      body="No vas a poder volver atrás."
      (closed)="onClosed()"
    >
      <ng-container actions>
        <button type="button" data-testid="host-action">OK</button>
      </ng-container>
    </gba-confirm>
  `,
})
class HostComponent {
  open = false;
  closedCount = 0;
  onClosed(): void {
    this.closedCount++;
  }
}

describe('GbaConfirm (#355)', () => {
  let fixture: ComponentFixture<HostComponent>;
  let host: HostComponent;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HostComponent] });
    fixture = TestBed.createComponent(HostComponent);
    host = fixture.componentInstance;
  });

  function open(): void {
    host.open = true;
    fixture.detectChanges();
  }

  function query(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  it('no renderiza nada cuando open=false', () => {
    fixture.detectChanges();
    expect(query('overlay')).toBeNull();
    expect(query('gba-confirm-title')).toBeNull();
  });

  it('renderiza title y body cuando open=true', () => {
    open();
    expect(query('gba-confirm-title')?.textContent).toContain('¿Seguro?');
    expect(query('gba-confirm-body')?.textContent).toContain('No vas a poder volver atrás.');
  });

  it('proyecta el slot [actions]', () => {
    open();
    expect(query('host-action')).not.toBeNull();
    // El slot debe quedar dentro del contenedor de acciones del helper.
    expect(query('gba-confirm-actions')?.contains(query('host-action'))).toBe(true);
  });

  it('emite closed al apretar el × ghost-close', () => {
    open();
    query('gba-confirm-close')!.querySelector('button')!.click();
    expect(host.closedCount).toBe(1);
  });

  it('emite closed al click en el overlay', () => {
    open();
    query('overlay')!.click();
    expect(host.closedCount).toBe(1);
  });

  it('emite closed al ESC sobre el overlay', () => {
    open();
    query('overlay')!.dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }),
    );
    fixture.detectChanges();
    expect(host.closedCount).toBe(1);
  });
});
