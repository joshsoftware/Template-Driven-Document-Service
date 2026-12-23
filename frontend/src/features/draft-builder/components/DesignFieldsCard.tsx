import { useMemo, type ReactElement } from 'react';
import { useTranslation } from 'react-i18next';
import { Card } from '@/components/common/Card';
import { fieldsInDesign } from '../fieldsInDesign';

export function DesignFieldsCard({ templateHtml }: { templateHtml: string }): ReactElement {
  const { t } = useTranslation();
  const fields = useMemo(() => fieldsInDesign(templateHtml), [templateHtml]);
  return (
    <Card aria-labelledby="design-fields" className="flex flex-col gap-3 p-5">
      <div className="flex items-baseline justify-between gap-2">
        <h2 id="design-fields" className="text-[15px] font-semibold text-text-primary">
          {t('draftBuilder.design.fields.title')}
        </h2>
        {fields && <span className="text-[13px] text-text-tertiary">{fields.length}</span>}
      </div>
      <p className="text-[13px] leading-normal text-text-tertiary">
        {t(
          fields === null
            ? 'draftBuilder.design.fields.unreadable'
            : fields.length === 0
              ? 'draftBuilder.design.fields.none'
              : 'draftBuilder.design.fields.body',
        )}
      </p>
      {fields && fields.length > 0 && (
        <ul aria-labelledby="design-fields" className="flex flex-wrap gap-1.5">
          {fields.map((field) => (
            <li
              key={field}
              className="break-all rounded-sm bg-surface-1 px-2.5 py-1 font-mono text-[12.5px] text-text-primary"
            >
              {field}
            </li>
          ))}
        </ul>
      )}
    </Card>
  );
}
