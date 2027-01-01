function triggerVibrate(pattern: number | number[]): void {
  if (
    typeof navigator === 'undefined' ||
    typeof navigator.vibrate !== 'function'
  ) {
    return;
  }
  try {
    navigator.vibrate(pattern);
  } catch {
    // Ignore permission or platform restrictions
  }
}

export function hapticTick(): void {
  triggerVibrate(10);
}

export function hapticConfirm(): void {
  triggerVibrate(16);
}

export function hapticBoundary(): void {
  triggerVibrate([8, 28, 8]);
}
