export function initMaterialRipple(): () => void {
  const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');

  const handlePointerDown = (event: PointerEvent) => {
    if (reducedMotion.matches) return;
    if (event.button !== 0 && event.pointerType === 'mouse') return;

    const target = event.target as HTMLElement | null;
    const host = target?.closest<HTMLElement>('.md-interactive');
    if (
      !host ||
      host.hasAttribute('disabled') ||
      host.getAttribute('aria-disabled') === 'true'
    ) {
      return;
    }

    const rect = host.getBoundingClientRect();
    const size = Math.max(rect.width, rect.height) * 2.1;
    const x = event.clientX - rect.left - size / 2;
    const y = event.clientY - rect.top - size / 2;

    const wave = document.createElement('span');
    wave.className = 'md-ripple-wave';
    wave.style.width = `${size}px`;
    wave.style.height = `${size}px`;
    wave.style.transform = `translate3d(${x}px, ${y}px, 0) scale(0)`;
    host.appendChild(wave);

    const expandAnim = wave.animate(
      [
        { transform: `translate3d(${x}px, ${y}px, 0) scale(0)`, opacity: 0.16 },
        { transform: `translate3d(${x}px, ${y}px, 0) scale(1)`, opacity: 0.14 },
      ],
      {
        duration: 380,
        easing: 'cubic-bezier(0.16, 1, 0.3, 1)',
        fill: 'forwards',
      }
    );

    let faded = false;
    const fadeOut = () => {
      if (faded) return;
      faded = true;
      window.removeEventListener('pointerup', fadeOut);
      window.removeEventListener('pointercancel', fadeOut);
      if (!wave.isConnected) {
        expandAnim.cancel();
        return;
      }
      const fadeAnim = wave.animate([{ opacity: 0.14 }, { opacity: 0 }], {
        duration: 220,
        easing: 'cubic-bezier(0.22, 1, 0.36, 1)',
        fill: 'forwards',
      });
      const removeWave = () => {
        expandAnim.cancel();
        wave.remove();
      };
      fadeAnim.onfinish = removeWave;
      fadeAnim.oncancel = removeWave;
    };

    window.addEventListener('pointerup', fadeOut, { once: true });
    window.addEventListener('pointercancel', fadeOut, { once: true });
    expandAnim.onfinish = () => {
      if (wave.isConnected && !faded) {
        window.setTimeout(fadeOut, 180);
      }
    };
  };

  document.addEventListener('pointerdown', handlePointerDown, { passive: true });
  return () => {
    document.removeEventListener('pointerdown', handlePointerDown);
  };
}
