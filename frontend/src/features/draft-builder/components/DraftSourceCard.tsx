import { CopyIcon, FilePlusIcon } from 'lucide-react';
import type { ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { Card } from '@/components/common/Card';
import { IconTile } from '@/components/common/IconTile';
import type { ISourceVersion } from '../types';

export function DraftSourceCard({ source }: { source?: ISourceVersion }): ReactElement {
  const { t } = useTranslation();
  const version = source?.version;
  return (
    <Card aria-labelledby="draft-source" className="flex flex-col gap-3 p-5">
      <h2 id="draft-source" className="text-[15px] font-semibold text-text-primary">
        {t('draftBuilder.source.title')}
      </h2>
      <div className="flex items-center gap-3">
        <IconTile icon={source ? CopyIcon : FilePlusIcon} />
        <p className="text-sm font-semibold text-text-primary">
          {source ? t('draftBuilder.source.copyOf', { version }) : t('draftBuilder.source.new')}
        </p>
      </div>
      <p className="text-[13px] leading-normal text-text-secondary">
        {source ? t('draftBuilder.source.copyBody', { version }) : t('draftBuilder.source.newBody')}
      </p>
    </Card>
  );
}
