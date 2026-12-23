import { zodResolver } from '@hookform/resolvers/zod';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { ReactElement } from 'react';
import { useForm } from 'react-hook-form';
import { describe, expect, it, vi } from 'vitest';
import { z } from 'zod';
import { FormInput } from '../FormInput';
import { FormSelect } from '../FormSelect';
import { FormTextarea } from '../FormTextarea';

const schema = z.object({
  templateId: z.string(),
  description: z.string().max(5, 'errors.validation'),
  dateFormat: z.string(),
});
type FormValues = z.infer<typeof schema>;

function TestForm({ onSubmit }: { onSubmit: (values: FormValues) => void }): ReactElement {
  const { control, handleSubmit } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { templateId: 'savings', description: '', dateFormat: 'yyyyMMdd' },
  });
  return (
    <form onSubmit={handleSubmit((values) => onSubmit(values))}>
      <FormInput control={control} name="templateId" label="Template ID" isReadOnly />
      <FormTextarea
        control={control}
        name="description"
        label="Description"
        hint="Shown to the reviewer"
        characterLimit={5}
      />
      <FormSelect
        control={control}
        name="dateFormat"
        label="Dates"
        options={[
          { value: 'yyyyMMdd', label: '20240410' },
          { value: 'dd-MM-yyyy', label: '10-04-2024' },
        ]}
      />
      <button type="submit">Save</button>
    </form>
  );
}

describe('form fields', () => {
  it('submits what the user entered', async () => {
    const onSubmit = vi.fn();
    const user = userEvent.setup();
    render(<TestForm onSubmit={onSubmit} />);

    await user.type(screen.getByLabelText('Template ID'), 'x');
    await user.type(screen.getByLabelText('Description'), 'Bank');
    await user.selectOptions(screen.getByLabelText('Dates'), 'dd-MM-yyyy');
    expect(screen.getByText('4 / 5')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Save' }));

    // The read-only field kept its value
    expect(onSubmit).toHaveBeenCalledWith({
      templateId: 'savings',
      description: 'Bank',
      dateFormat: 'dd-MM-yyyy',
    });
  });

  it('shows the translated error and links hint and error to the field', async () => {
    const onSubmit = vi.fn();
    const user = userEvent.setup();
    render(<TestForm onSubmit={onSubmit} />);

    const description = screen.getByLabelText('Description');
    await user.type(description, 'Too long');
    await user.click(screen.getByRole('button', { name: 'Save' }));

    expect(await screen.findByText(/Some details are not valid/)).toBeInTheDocument();
    expect(description).toBeInvalid();
    expect(description).toHaveAccessibleDescription(/Shown to the reviewer.*not valid/);
    expect(onSubmit).not.toHaveBeenCalled();
  });
});
