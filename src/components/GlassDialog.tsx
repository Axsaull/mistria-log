import { useEffect, useRef, useState, type ReactNode } from 'react';

interface GlassDialogProps {
  open: boolean;
  onClose: () => void;
  ariaLabelledBy?: string;
  ariaLabel?: string;
  variant?: 'sheet' | 'calendar';
  children: ReactNode;
}

let cachedCanTransitionDisplay: boolean | undefined;

function canTransitionDisplay(): boolean {
  if (cachedCanTransitionDisplay !== undefined) {
    return cachedCanTransitionDisplay;
  }
  if (
    typeof window === 'undefined' ||
    !window.CSS?.supports?.('transition-behavior', 'allow-discrete') ||
    !document.body
  ) {
    return false;
  }
  const probe = document.createElement('div');
  probe.style.cssText =
    'transition: display 1s allow-discrete !important; display: block;';
  document.body.appendChild(probe);
  getComputedStyle(probe).display;
  probe.style.display = 'none';
  cachedCanTransitionDisplay = getComputedStyle(probe).display === 'block';
  probe.remove();
  return cachedCanTransitionDisplay;
}

function supportsTopLayerExit(): boolean {
  return (
    typeof window !== 'undefined' &&
    Boolean(window.CSS?.supports?.('overlay', 'auto')) &&
    canTransitionDisplay()
  );
}

async function waitForDialogAnimations(dialog: HTMLDialogElement): Promise<void> {
  const animations = dialog.getAnimations({ subtree: true });
  if (animations.length === 0) return;
  await Promise.race([
    Promise.allSettled(animations.map((a) => a.finished)),
    new Promise((resolve) => window.setTimeout(resolve, 400)),
  ]);
}

export function GlassDialog({
  open,
  onClose,
  ariaLabelledBy,
  ariaLabel,
  variant = 'sheet',
  children,
}: GlassDialogProps) {
  const dialogRef = useRef<HTMLDialogElement | null>(null);
  const onCloseRef = useRef(onClose);
  onCloseRef.current = onClose;

  const lastChildrenRef = useRef<ReactNode>(null);
  const [keepMounted, setKeepMounted] = useState(open);
  const openRef = useRef(open);
  openRef.current = open;

  if (open) {
    lastChildrenRef.current = children;
  }

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;

    let cancelled = false;

    if (open) {
      setKeepMounted(true);
      dialog.removeAttribute('data-closing');
      if (!dialog.open) {
        dialog.showModal();
      }
    } else if (dialog.open) {
      if (supportsTopLayerExit()) {
        dialog.close();
        void waitForDialogAnimations(dialog).then(() => {
          if (!cancelled && !openRef.current && !dialog.open) {
            lastChildrenRef.current = null;
            setKeepMounted(false);
          }
        });
      } else {
        dialog.setAttribute('data-closing', '');
        void waitForDialogAnimations(dialog).then(() => {
          if (cancelled || openRef.current) return;
          if (dialog.hasAttribute('data-closing')) {
            dialog.removeAttribute('data-closing');
            if (dialog.open) {
              dialog.close();
            }
          }
          if (!dialog.open) {
            lastChildrenRef.current = null;
            setKeepMounted(false);
          }
        });
      }
    } else {
      void waitForDialogAnimations(dialog).then(() => {
        if (!cancelled && !openRef.current && !dialog.open) {
          lastChildrenRef.current = null;
          setKeepMounted(false);
        }
      });
    }

    return () => {
      cancelled = true;
    };
  }, [open]);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;

    const animateAndClose = async () => {
      if (!dialog.open || dialog.hasAttribute('data-closing')) return;
      if (!supportsTopLayerExit()) {
        dialog.setAttribute('data-closing', '');
        await waitForDialogAnimations(dialog);
        if (!dialog.hasAttribute('data-closing')) return;
        dialog.removeAttribute('data-closing');
      }
      if (dialog.open) {
        dialog.close();
      }
    };

    const handleClose = () => {
      dialog.returnValue = '';
      if (!dialog.open) {
        dialog.removeAttribute('data-closing');
        if (openRef.current) {
          onCloseRef.current();
        }
      }
    };

    const handleCancel = (event: Event) => {
      if (!supportsTopLayerExit()) {
        event.preventDefault();
        void animateAndClose();
      }
    };

    dialog.addEventListener('close', handleClose);
    dialog.addEventListener('cancel', handleCancel);

    const hasNativeClosedBy =
      typeof HTMLDialogElement !== 'undefined' &&
      'closedBy' in HTMLDialogElement.prototype;

    let pressedOutside = false;
    const isOutside = (e: PointerEvent) => {
      const rect = dialog.getBoundingClientRect();
      return (
        e.clientX < rect.left ||
        e.clientX > rect.right ||
        e.clientY < rect.top ||
        e.clientY > rect.bottom
      );
    };

    const handlePointerDown = (e: PointerEvent) => {
      pressedOutside = isOutside(e);
    };

    const handlePointerUp = (e: PointerEvent) => {
      if (pressedOutside && isOutside(e)) {
        void animateAndClose();
      }
      pressedOutside = false;
    };

    if (!hasNativeClosedBy) {
      dialog.addEventListener('pointerdown', handlePointerDown);
      dialog.addEventListener('pointerup', handlePointerUp);
    }

    return () => {
      dialog.removeEventListener('close', handleClose);
      dialog.removeEventListener('cancel', handleCancel);
      if (!hasNativeClosedBy) {
        dialog.removeEventListener('pointerdown', handlePointerDown);
        dialog.removeEventListener('pointerup', handlePointerUp);
      }
    };
  }, []);

  const activeContent = open
    ? children
    : keepMounted
      ? lastChildrenRef.current
      : null;

  return (
    <dialog
      ref={dialogRef}
      className={`glass-dialog glass-dialog--${variant}`}
      aria-labelledby={ariaLabelledBy}
      aria-label={ariaLabel}
      {...({ closedby: 'any' } as Record<string, string>)}
    >
      {activeContent ? (
        <div className="glass-dialog-inner">{activeContent}</div>
      ) : null}
    </dialog>
  );
}
