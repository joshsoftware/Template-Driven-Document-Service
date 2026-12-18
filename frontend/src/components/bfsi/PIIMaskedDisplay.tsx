import { Eye, EyeOff } from 'lucide-react';
import { useEffect, useState, type ClipboardEvent, type ReactElement } from 'react';
import { mask, type PiiType } from '@/lib/pii';

const REVEAL_MS: Record<PiiType, number> = {
  pan: 30_000,
  aadhaar: 15_000,
  account_number: 30_000,
  mobile: 30_000,
  email: 30_000,
};

const LABELS: Record<PiiType, string> = {
  pan: 'PAN',
  aadhaar: 'Aadhaar',
  account_number: 'account number',
  mobile: 'mobile number',
  email: 'email',
};

interface PIIMaskedDisplayProps {
  type: PiiType;
  value: string;
  // Called on each reveal, e.g. to write an audit entry
  onReveal?: () => void;
}

// The only way PII is rendered: masked by default, click to reveal, masks itself again after a while
export function PIIMaskedDisplay({ type, value, onReveal }: PIIMaskedDisplayProps): ReactElement {
  const [revealed, setRevealed] = useState(false);

  useEffect(() => {
    if (!revealed) return undefined;
    const timer = window.setTimeout(() => setRevealed(false), REVEAL_MS[type]);
    return () => window.clearTimeout(timer);
  }, [revealed, type]);

  const toggle = (): void => {
    if (!revealed) onReveal?.();
    setRevealed((current) => !current);
  };

  // Copying a masked value gives the mask, never the real value
  const guardCopy = (event: ClipboardEvent<HTMLSpanElement>): void => {
    if (revealed) return;
    event.preventDefault();
    event.clipboardData.setData('text/plain', mask(type, value));
  };

  return (
    <span className="inline-flex items-center gap-1 font-mono tabular-nums" onCopy={guardCopy}>
      <span>{revealed ? value : mask(type, value)}</span>
      <button
        type="button"
        onClick={toggle}
        aria-label={`${revealed ? 'Hide' : 'Show'} masked ${LABELS[type]}`}
        aria-pressed={revealed}
        className="rounded p-0.5 text-text-secondary hover:text-text-primary focus-visible:outline focus-visible:outline-2 focus-visible:outline-accent"
      >
        {revealed ? <EyeOff aria-hidden size={16} /> : <Eye aria-hidden size={16} />}
      </button>
    </span>
  );
}
