import type { ReactElement, ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { cn } from '@/lib/utils/cn';

export interface DataTableColumn<TRow> {
  id: string;
  header: string;
  renderCell: (row: TRow) => ReactNode;
  // The column that names the row; its cells become row headers
  isRowHeader?: boolean;
  // Keeps the header for screen readers only, such as over an actions column
  isHeaderHidden?: boolean;
  // Width and alignment, applied to the header and its cells
  className?: string;
}

interface DataTableProps<TRow> {
  ariaLabel: string;
  columns: readonly DataTableColumn<TRow>[];
  rows: readonly TRow[];
  getRowKey: (row: TRow) => string;
  emptyMessage: string;
  isLoading?: boolean;
  // Minimum width before the table scrolls sideways, such as min-w-[760px]
  tableClassName?: string;
}

export function DataTable<TRow>({
  ariaLabel,
  columns,
  rows,
  getRowKey,
  emptyMessage,
  isLoading = false,
  tableClassName,
}: DataTableProps<TRow>): ReactElement {
  const { t } = useTranslation();
  const placeholder = isLoading ? t('common.loading') : emptyMessage;
  return (
    <div className="overflow-x-auto">
      <table
        aria-label={ariaLabel}
        aria-busy={isLoading}
        className={cn('w-full border-collapse text-left text-sm', tableClassName)}
      >
        <thead>
          <tr className="border-y border-border-divider bg-surface-2">
            {columns.map((column) => (
              <th
                key={column.id}
                scope="col"
                className={cn(
                  'whitespace-nowrap px-5 py-2.5 text-xs font-semibold text-text-tertiary',
                  column.className,
                )}
              >
                <span className={column.isHeaderHidden ? 'sr-only' : undefined}>
                  {column.header}
                </span>
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {isLoading || rows.length === 0 ? (
            <tr>
              <td colSpan={columns.length} className="px-5 py-10 text-center text-text-tertiary">
                {placeholder}
              </td>
            </tr>
          ) : (
            rows.map((row) => (
              <tr
                key={getRowKey(row)}
                className="border-b border-border-divider last:border-b-0 hover:bg-row-hover"
              >
                {columns.map((column) => {
                  const Cell = column.isRowHeader ? 'th' : 'td';
                  return (
                    <Cell
                      key={column.id}
                      scope={column.isRowHeader ? 'row' : undefined}
                      className={cn(
                        'px-5 py-3 align-middle font-normal text-text-secondary',
                        column.className,
                      )}
                    >
                      {column.renderCell(row)}
                    </Cell>
                  );
                })}
              </tr>
            ))
          )}
        </tbody>
      </table>
    </div>
  );
}
