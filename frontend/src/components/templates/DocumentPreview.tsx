import { useEffect, useRef, type ReactElement } from 'react';
import { useTranslation } from 'react-i18next';

interface DocumentPreviewProps {
  title: string;
  pdf?: Blob;
  isLoading?: boolean;
  emptyMessage: string;
}

function PdfFrame({ title, pdf }: { title: string; pdf: Blob }): ReactElement {
  const frameRef = useRef<HTMLIFrameElement>(null);

  // The object URL lives only as long as the frame shows it
  useEffect(() => {
    const url = URL.createObjectURL(pdf);
    if (frameRef.current) frameRef.current.src = url;
    return () => URL.revokeObjectURL(url);
  }, [pdf]);

  return <iframe ref={frameRef} title={title} className="h-[720px] w-full bg-surface-0" />;
}

// The PDF the backend rendered, in the browser's own viewer
export function DocumentPreview({
  title,
  pdf,
  isLoading = false,
  emptyMessage,
}: DocumentPreviewProps): ReactElement {
  const { t } = useTranslation();
  return (
    <div aria-busy={isLoading} className="rounded-control bg-surface-3 p-4">
      {pdf && !isLoading ? (
        <PdfFrame title={title} pdf={pdf} />
      ) : (
        <p role="status" className="bg-surface-0 px-6 py-16 text-center text-sm text-text-tertiary">
          {isLoading ? t('common.loading') : emptyMessage}
        </p>
      )}
    </div>
  );
}
