import { UploadIcon } from 'lucide-react';
import { useState, type ReactElement } from 'react';
import { Trans, useTranslation } from 'react-i18next';
import { useNavigate } from 'react-router-dom';
import { Banner } from '@/components/common/Banner';
import { Button } from '@/components/common/Button';
import { Card } from '@/components/common/Card';
import { FilePickerButton } from '@/components/common/FilePickerButton';
import { FileCard } from '@/components/templates/FileCard';
import { LEAVE_WITHOUT_ASKING } from '@/hooks/useUnsavedChangesGuard';
import { downloadTextFile } from '@/lib/utils/downloadTextFile';
import { formatFileSize } from '@/lib/utils/formatFileSize';
import { useCheckHtml } from '../hooks/useCheckHtml';
import { useSaveDraft } from '../hooks/useSaveDraft';
import { HTML_FILE_ACCEPT, readHtmlFile } from '../readHtmlFile';
import type { IDraft } from '../types';
import { BuilderLayout } from './BuilderLayout';
import { DesignChecksCard } from './DesignChecksCard';
import { DesignFieldsCard } from './DesignFieldsCard';

interface DesignStepProps {
  draft: IDraft;
  canEdit: boolean;
  onReload: () => Promise<unknown>;
}

interface ChosenFile {
  id: string;
  name: string;
  html: string;
}

export function DesignStep({ draft, canEdit, onReload }: DesignStepProps): ReactElement {
  const { t } = useTranslation();
  const navigate = useNavigate();
  // Picked but not saved yet; until then the draft keeps its old design
  const [chosenFile, setChosenFile] = useState<ChosenFile | null>(null);
  const [fileErrorKey, setFileErrorKey] = useState<string | null>(null);
  const { mutate, isPending, error: saveError, reset: clearSaveError } = useSaveDraft(draft);

  const templateHtml = chosenFile?.html ?? draft.templateHtml;
  // The backend stores no file name
  const fileName = chosenFile?.name ?? `${draft.templateId}.html`;
  const checks = useCheckHtml(
    chosenFile?.id ?? `${draft.draftId}:${draft.lockVersion}`,
    templateHtml,
  );

  const pickFile = async (file: File): Promise<void> => {
    const result = await readHtmlFile(file);
    if ('errorKey' in result) {
      setFileErrorKey(result.errorKey);
      return;
    }
    setFileErrorKey(null);
    setChosenFile({ id: crypto.randomUUID(), name: file.name, html: result.html });
  };

  const save = (nextPath?: string): void =>
    mutate(chosenFile ? { templateHtml: chosenFile.html } : {}, {
      onSuccess: () => {
        setChosenFile(null);
        if (nextPath) navigate(nextPath, { state: LEAVE_WITHOUT_ASKING });
      },
    });

  const reload = (): void =>
    void onReload().then(() => {
      setChosenFile(null);
      clearSaveError();
    });

  const picker = (label: string): ReactElement => (
    <FilePickerButton
      accept={HTML_FILE_ACCEPT}
      variant="secondary"
      disabled={isPending}
      onPick={(file) => void pickFile(file)}
    >
      <UploadIcon aria-hidden size={16} />
      {label}
    </FilePickerButton>
  );

  return (
    <BuilderLayout
      draft={draft}
      step="design"
      canEdit={canEdit}
      hasUnsavedChanges={chosenFile !== null}
      isSaving={isPending}
      saveError={saveError}
      onSave={save}
      onReload={reload}
    >
      <div className="flex flex-wrap items-start gap-5">
        <div className="flex min-w-0 flex-[999_1_480px] flex-col gap-5">
          <Card aria-labelledby="design-file" className="flex flex-col gap-4 p-6">
            <div>
              <h2 id="design-file" className="text-lg font-semibold text-text-primary">
                {t('draftBuilder.design.title')}
              </h2>
              <p className="mt-1 text-sm text-text-tertiary">
                <Trans
                  i18nKey="draftBuilder.design.subtitle"
                  values={{ example: '${customerName}' }}
                  components={{ code: <code className="font-mono text-[12.5px]" /> }}
                />
              </p>
            </div>
            {fileErrorKey && <Banner tone="danger">{t(fileErrorKey)}</Banner>}
            {templateHtml ? (
              <FileCard
                fileName={fileName}
                details={[
                  formatFileSize(new Blob([templateHtml]).size),
                  chosenFile && t('draftBuilder.design.notSaved'),
                ]
                  .filter(Boolean)
                  .join(' · ')}
                actions={
                  <>
                    {canEdit && picker(t('draftBuilder.design.replace'))}
                    <Button
                      variant="secondary"
                      onClick={() => downloadTextFile(fileName, templateHtml, 'text/html')}
                    >
                      {t('draftBuilder.design.download')}
                    </Button>
                  </>
                }
              />
            ) : (
              <div className="flex flex-col items-center gap-3 rounded-control border border-dashed border-border-strong px-4 py-8 text-center text-sm text-text-tertiary">
                <p>{t('draftBuilder.design.empty')}</p>
                {canEdit && picker(t('draftBuilder.design.choose'))}
              </div>
            )}
            {canEdit && (
              <p className="text-[12.5px] text-text-tertiary">
                {t(
                  templateHtml
                    ? 'draftBuilder.design.replaceHint'
                    : 'draftBuilder.design.chooseHint',
                )}
              </p>
            )}
          </Card>
          {templateHtml && (
            <DesignChecksCard
              result={checks.data}
              error={checks.error}
              onRetry={() => void checks.refetch()}
            />
          )}
        </div>
        {templateHtml && (
          <aside className="min-w-0 max-w-full flex-[1_1_280px] lg:max-w-[400px]">
            <DesignFieldsCard templateHtml={templateHtml} />
          </aside>
        )}
      </div>
    </BuilderLayout>
  );
}
