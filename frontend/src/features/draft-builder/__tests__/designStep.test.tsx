import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Link, Route, Routes } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../services', () => ({
  getDraftService: vi.fn(),
  saveDraftService: vi.fn(),
  discardDraftService: vi.fn(),
  checkHtmlService: vi.fn(),
}));
vi.mock('@/lib/utils/downloadTextFile', () => ({ downloadTextFile: vi.fn() }));

import { ERROR_CODE } from '@/constants/errorCodes';
import { HTML_CHECK_RULE } from '@/constants/htmlCheckRules';
import type { AdminRole } from '@/constants/permissions';
import { ROUTES } from '@/constants/routes';
import { ApiError } from '@/lib/http';
import { downloadTextFile } from '@/lib/utils/downloadTextFile';
import { resetAllStores, useSessionStore } from '@/stores';
import { renderWithProviders } from '@/test-utils/render';
import DraftBuilderPage from '../index';
import { HTML_MAX_BYTES } from '../readHtmlFile';
import { checkHtmlService, getDraftService, saveDraftService } from '../services';
import type { ICheckHtmlResponse, ICheckIssue, IDraft } from '../types';
import { draftResponse } from './draftFixture';

const NEW_HTML =
  '<html xmlns:th="http://www.thymeleaf.org"><p th:text="${customerName}">x</p></html>';

function checkResponse(...issues: Pick<ICheckIssue, 'rule' | 'location' | 'message'>[]) {
  const response: ICheckHtmlResponse = {
    message: 'HTML checked',
    statusCode: 200,
    data: {
      pass: issues.length === 0,
      issues: issues.map((issue) => ({ severity: 'ERROR', step: 'HTML', ...issue })),
    },
  };
  return response;
}

function openDesign(changes: Partial<IDraft> = {}, role: AdminRole = 'MAKER') {
  useSessionStore
    .getState()
    .signIn({ username: 'u', displayName: 'U', roles: [role], passwordChangeRequired: false });
  vi.mocked(getDraftService).mockResolvedValueOnce(draftResponse(changes));
  return renderWithProviders(
    <>
      <Link to={ROUTES.home}>menu</Link>
      <Routes>
        <Route path={ROUTES.home} element={<p>dashboard page</p>} />
        <Route path={ROUTES.draftBuilder} element={<DraftBuilderPage />} />
      </Routes>
    </>,
    { route: '/drafts/draft-1/design' },
  );
}

async function pick(file: File) {
  // applyAccept off: a user can bypass the browser's file filter
  const user = userEvent.setup({ applyAccept: false });
  await user.upload(await screen.findByTestId('file-input'), file);
  return user;
}
const htmlFile = (html = NEW_HTML, name = 'new-design.html') => new File([html], name);

describe('DraftBuilderPage design step', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    vi.mocked(checkHtmlService).mockResolvedValue(checkResponse());
  });
  afterEach(() => resetAllStores());

  it('checks the saved design and lists all seven checks', async () => {
    openDesign();
    expect(await screen.findByText('No scripts')).toBeInTheDocument();
    expect(checkHtmlService).toHaveBeenCalledWith({ templateHtml: '<html></html>' });
    const checks = screen.getByRole('region', { name: 'Design checks' });
    expect(within(checks).getAllByRole('listitem')).toHaveLength(7);
    expect(screen.getByText('savingsStatement.html')).toBeInTheDocument();
  });

  it('asks for a file when the draft has no design', async () => {
    openDesign({ templateHtml: undefined });
    expect(await screen.findByRole('button', { name: 'Choose HTML file' })).toBeInTheDocument();
    expect(checkHtmlService).not.toHaveBeenCalled();
  });

  it('checks a chosen file at once, but stores it only on save', async () => {
    openDesign();
    const user = await pick(htmlFile());
    expect(await screen.findByText('new-design.html')).toBeInTheDocument();
    expect(screen.getByText('customerName')).toBeInTheDocument();
    await waitFor(() =>
      expect(checkHtmlService).toHaveBeenLastCalledWith({ templateHtml: NEW_HTML }),
    );
    expect(screen.getByText('Unsaved changes')).toBeInTheDocument();
    expect(saveDraftService).not.toHaveBeenCalled();

    vi.mocked(saveDraftService).mockResolvedValueOnce(
      draftResponse({ templateHtml: NEW_HTML, lockVersion: 4 }),
    );
    await user.click(screen.getByRole('button', { name: 'Save draft' }));
    expect(await screen.findByText(/^Saved /)).toBeInTheDocument();
    expect(saveDraftService).toHaveBeenCalledWith('draft-1', {
      description: 'Monthly statement',
      templateHtml: NEW_HTML,
      mapping: { fields: [] },
      contract: { type: 'object' },
      lockVersion: 3,
    });
  });

  it('shows every problem under its check', async () => {
    const rule = HTML_CHECK_RULE.EXTERNAL_URL;
    vi.mocked(checkHtmlService).mockResolvedValue(
      checkResponse(
        { rule, location: '/html/img@src', message: 'logo.png is not a data: URI' },
        { rule, location: '/html/link', message: 'put the CSS in a style element' },
        { rule: 'BRAND_NEW_RULE', location: '/html', message: 'something new' },
      ),
    );
    openDesign();
    expect(await screen.findByText('3 problems')).toBeInTheDocument();
    expect(screen.getByText(/logo\.png is not/)).toBeInTheDocument();
    expect(screen.getByText(/put the CSS/)).toBeInTheDocument();
    expect(screen.getByText('BRAND_NEW_RULE')).toBeInTheDocument();
    expect(screen.getByText(/can't go for approval/)).toBeInTheDocument();
  });

  it('does not show checks that never ran as passed', async () => {
    const rule = HTML_CHECK_RULE.NOT_WELL_FORMED;
    vi.mocked(checkHtmlService).mockResolvedValue(
      checkResponse({ rule, location: 'line 4, column 2', message: 'missing end tag' }),
    );
    openDesign();
    expect(await screen.findByText('1 problem')).toBeInTheDocument();
    expect(screen.queryByText('No scripts')).not.toBeInTheDocument();
    expect(screen.getByText(/The other checks run once/)).toBeInTheDocument();
  });

  it.each([
    ['another file type', new File(['x'], 'design.pdf'), 'Choose an .html file.'],
    ['an empty file', htmlFile('  '), 'The file is empty.'],
    ['a file that is too large', htmlFile('a'.repeat(HTML_MAX_BYTES + 1)), /over 512 KB/],
    ['another encoding', new File([new Uint8Array([0xe9])], 'a.html'), /UTF-8/],
  ])('refuses %s and keeps the current design', async (_case, file, message) => {
    openDesign();
    await pick(file);
    expect(await screen.findByText(message)).toBeInTheDocument();
    expect(screen.getByText('savingsStatement.html')).toBeInTheDocument();
    expect(screen.queryByText('Unsaved changes')).not.toBeInTheDocument();
  });

  it('asks before leaving with an unsaved file', async () => {
    openDesign();
    const user = await pick(htmlFile());
    await screen.findByText('new-design.html');

    await user.click(screen.getByRole('link', { name: 'menu' }));
    const dialog = await screen.findByRole('dialog', { name: 'Leave without saving?' });
    await user.click(within(dialog).getByRole('button', { name: 'Cancel' }));
    expect(screen.getByText('new-design.html')).toBeInTheDocument();

    await user.click(screen.getByRole('link', { name: 'menu' }));
    await user.click(await screen.findByRole('button', { name: 'Leave without saving' }));
    expect(await screen.findByText('dashboard page')).toBeInTheDocument();
  });

  it('drops the chosen file when loading the latest version after a conflict', async () => {
    openDesign();
    const user = await pick(htmlFile());
    await screen.findByText('new-design.html');
    vi.mocked(saveDraftService).mockRejectedValueOnce(
      new ApiError('HTTP 409', { kind: 'conflict', errorCode: ERROR_CODE.DRAFT_CHANGED }),
    );
    await user.click(screen.getByRole('button', { name: 'Save draft' }));
    vi.mocked(getDraftService).mockResolvedValueOnce(draftResponse({ lockVersion: 9 }));
    await user.click(await screen.findByRole('button', { name: 'Load latest version' }));
    expect(await screen.findByText('savingsStatement.html')).toBeInTheDocument();
    expect(screen.queryByText('Unsaved changes')).not.toBeInTheDocument();
  });

  it('downloads the design, also for a reviewer who cannot replace it', async () => {
    openDesign({}, 'CHECKER');
    await userEvent.click(await screen.findByRole('button', { name: 'Download' }));
    expect(downloadTextFile).toHaveBeenCalledWith(
      'savingsStatement.html',
      '<html></html>',
      'text/html',
    );
    expect(screen.queryByRole('button', { name: 'Replace file' })).not.toBeInTheDocument();
  });

  it('offers to retry when the check could not run', async () => {
    vi.mocked(checkHtmlService).mockReset();
    vi.mocked(checkHtmlService)
      .mockRejectedValueOnce(new ApiError('HTTP 500', { kind: 'server_error', status: 500 }))
      .mockResolvedValueOnce(checkResponse());
    openDesign();
    await userEvent.click(await screen.findByRole('button', { name: 'Try again' }));
    expect(await screen.findByText('No scripts')).toBeInTheDocument();
  });
});
