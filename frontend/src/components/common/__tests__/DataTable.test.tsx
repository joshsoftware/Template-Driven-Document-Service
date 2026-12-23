import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { DataTable, type DataTableColumn } from '../DataTable';

interface FieldRow {
  path: string;
  fieldType: string;
}

const COLUMNS: DataTableColumn<FieldRow>[] = [
  { id: 'path', header: 'Field', renderCell: (row) => row.path, isRowHeader: true },
  { id: 'fieldType', header: 'Type', renderCell: (row) => row.fieldType },
];

function renderTable(rows: FieldRow[], isLoading = false) {
  render(
    <DataTable
      ariaLabel="Fields"
      columns={COLUMNS}
      rows={rows}
      getRowKey={(row) => row.path}
      emptyMessage="No fields found"
      isLoading={isLoading}
    />,
  );
}

describe('DataTable', () => {
  it('names each row by its header cell', () => {
    renderTable([{ path: 'customerName', fieldType: 'Value' }]);
    expect(screen.getByRole('table', { name: 'Fields' })).toBeInTheDocument();
    expect(screen.getByRole('rowheader', { name: 'customerName' })).toBeInTheDocument();
    expect(screen.getByRole('cell', { name: 'Value' })).toBeInTheDocument();
  });

  it('shows the empty message', () => {
    renderTable([]);
    expect(screen.getByText('No fields found')).toBeInTheDocument();
  });

  it('shows loading instead of the empty message', () => {
    renderTable([], true);
    expect(screen.getByText('Loading…')).toBeInTheDocument();
    expect(screen.queryByText('No fields found')).not.toBeInTheDocument();
  });
});
