import { FileIcon } from 'lucide-react';
import type { ReactElement, ReactNode } from 'react';
import { IconTile } from '@/components/common/IconTile';

interface FileCardProps {
  fileName: string;
  // Such as size and who uploaded it
  details?: string;
  // Replace and download buttons
  actions?: ReactNode;
}

export function FileCard({ fileName, details, actions }: FileCardProps): ReactElement {
  return (
    <div className="flex flex-wrap items-center gap-3 rounded-control border border-border-subtle px-3.5 py-3">
      <IconTile icon={FileIcon} />
      <div className="min-w-0 flex-1 basis-40">
        <p className="break-words text-sm font-semibold text-text-primary">{fileName}</p>
        {details && <p className="mt-0.5 text-[12.5px] text-text-tertiary">{details}</p>}
      </div>
      {actions}
    </div>
  );
}
