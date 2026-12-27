import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';

export async function settle(): Promise<void> {
  await TestBed.inject(ApplicationRef).whenStable();
}

export function findButton(
  page: HTMLElement,
  name: string,
): HTMLButtonElement | undefined {
  return Array.from(page.querySelectorAll('button')).find((button) =>
    button.textContent.includes(name),
  );
}

export function getButton(page: HTMLElement, name: string): HTMLButtonElement {
  const button = findButton(page, name);
  if (!button) {
    throw new Error(`No "${name}" button on the page`);
  }
  return button;
}

export function typeInto(
  page: HTMLElement,
  selector: string,
  text: string,
): void {
  const input = page.querySelector<HTMLInputElement>(selector);
  if (!input) {
    throw new Error(`No ${selector} input on the page`);
  }
  input.value = text;
  input.dispatchEvent(new Event('input'));
  TestBed.inject(ApplicationRef).tick();
}

/** The words of every error on the page that also shows an icon. */
export function readErrors(page: HTMLElement): string[] {
  return Array.from(page.querySelectorAll('[role="alert"]'))
    .filter((alert) => alert.querySelector('svg'))
    .map((alert) => alert.textContent.trim());
}

export function hasSpinner(element: Element | null | undefined): boolean {
  return !!element?.querySelector('[data-testid="spinner"]');
}

/** The words of every status message on the page that also shows a spinner. */
export function readBusyStatuses(page: HTMLElement): string[] {
  return Array.from(page.querySelectorAll('[role="status"]'))
    .filter(hasSpinner)
    .map((status) => status.textContent.trim());
}
