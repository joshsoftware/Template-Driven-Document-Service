import { zodResolver } from '@hookform/resolvers/zod';
import { LockIcon } from 'lucide-react';
import { useId, type ReactElement } from 'react';
import { useForm, useWatch } from 'react-hook-form';
import { useTranslation } from 'react-i18next';
import { useNavigate } from 'react-router-dom';
import { Card } from '@/components/common/Card';
import { describedByOf, formControlClassName } from '@/components/common/formControl';
import { FormField } from '@/components/common/FormField';
import { FormTextarea } from '@/components/common/FormTextarea';
import { LEAVE_WITHOUT_ASKING } from '@/hooks/useUnsavedChangesGuard';
import { useSaveDraft } from '../hooks/useSaveDraft';
import type { IDraft } from '../types';
import { DESCRIPTION_MAX_LENGTH, detailsSchema, type IDetailsFormValues } from '../utils';
import { BuilderLayout } from './BuilderLayout';
import { DraftSourceCard } from './DraftSourceCard';

interface DetailsStepProps {
  draft: IDraft;
  canEdit: boolean;
  onReload: () => Promise<unknown>;
}

export function DetailsStep({ draft, canEdit, onReload }: DetailsStepProps): ReactElement {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const templateIdInputId = useId();
  const { mutate, isPending, error, reset: clearSaveError } = useSaveDraft(draft);
  const {
    control,
    handleSubmit,
    formState,
    reset: resetForm,
  } = useForm<IDetailsFormValues>({
    resolver: zodResolver(detailsSchema),
    // Follows the draft when a reload brings a different description
    values: { description: draft.description ?? '' },
    mode: 'onChange',
  });
  const description = useWatch({ control, name: 'description' });
  const isDescriptionEmpty = description.trim() === '';

  const save = (nextPath?: string): void => {
    void handleSubmit((values) =>
      mutate(
        { description: values.description.trim() || null },
        {
          onSuccess: ({ data }) => {
            // Needed when only spaces changed: the stored text is the same, so values stays the same
            resetForm({ description: data.description ?? '' });
            if (nextPath) navigate(nextPath, { state: LEAVE_WITHOUT_ASKING });
          },
        },
      ),
    )();
  };

  const templateIdHint = draft.sourceVersion
    ? t('draftBuilder.details.templateIdHintCopy', { version: draft.sourceVersion.version })
    : t('draftBuilder.details.templateIdHint');

  return (
    <BuilderLayout
      draft={draft}
      step="details"
      canEdit={canEdit}
      hasUnsavedChanges={formState.isDirty}
      isSaving={isPending}
      saveError={error}
      onSave={save}
      onReload={() => void onReload().then(clearSaveError)}
    >
      <div className="flex flex-wrap items-start gap-5">
        <Card
          aria-labelledby="template-details"
          className="flex flex-[999_1_480px] flex-col gap-4 p-6"
        >
          <div>
            <h2 id="template-details" className="text-lg font-semibold text-text-primary">
              {t('draftBuilder.details.title')}
            </h2>
            <p className="mt-1 text-sm text-text-tertiary">{t('draftBuilder.details.subtitle')}</p>
          </div>
          <div className="grid gap-x-5 sm:grid-cols-2">
            <FormField
              controlId={templateIdInputId}
              label={t('draftBuilder.details.templateId')}
              hint={templateIdHint}
            >
              <div className="relative">
                <input
                  id={templateIdInputId}
                  value={draft.templateId}
                  readOnly
                  aria-describedby={describedByOf(templateIdInputId, templateIdHint)}
                  className={formControlClassName(false, 'pr-10 font-mono text-[12.5px]')}
                />
                <LockIcon
                  aria-hidden
                  size={17}
                  className="absolute right-3 top-3.5 text-text-tertiary"
                />
              </div>
            </FormField>
            {draft.expectedVersion !== undefined && (
              <div>
                <p className="mb-1.5 text-[13px] font-semibold text-text-secondary">
                  {t('draftBuilder.details.versionWhenPublished')}
                </p>
                <p className="flex min-h-11 items-center gap-2.5 text-sm text-text-tertiary">
                  <strong className="text-lg text-text-primary">v{draft.expectedVersion}</strong>
                  {draft.expectedVersion > 1 && t('draftBuilder.details.otherVersionsStay')}
                </p>
              </div>
            )}
          </div>
          <FormTextarea
            control={control}
            name="description"
            label={t('draftBuilder.details.description')}
            hint={t(
              isDescriptionEmpty
                ? 'draftBuilder.details.descriptionNeeded'
                : 'draftBuilder.details.descriptionHint',
            )}
            characterLimit={DESCRIPTION_MAX_LENGTH}
            isDisabled={!canEdit || isPending}
          />
        </Card>
        <aside className="min-w-0 max-w-full flex-[1_1_280px] lg:max-w-[400px]">
          <DraftSourceCard source={draft.sourceVersion} />
        </aside>
      </div>
    </BuilderLayout>
  );
}
