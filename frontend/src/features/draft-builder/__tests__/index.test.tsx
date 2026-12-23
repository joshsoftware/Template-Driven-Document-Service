import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../services', () => ({
  getDraftService: vi.fn(),
  saveDraftService: vi.fn(),
  discardDraftService: vi.fn(),
  checkHtmlService: vi.fn(),
}));

import { ERROR_CODE } from '@/constants/errorCodes';
import type { AdminRole } from '@/constants/permissions';
import { ROUTES } from '@/constants/routes';
import { ApiError } from '@/lib/http';
import { resetAllStores, useSessionStore } from '@/stores';
import { renderWithProviders } from '@/test-utils/render';
import DraftBuilderPage from '../index';
import {
  checkHtmlService,
  discardDraftService,
  getDraftService,
  saveDraftService,
} from '../services';
import type { IDraft } from '../types';
import { draftResponse } from './draftFixture';

function openDraft(changes: Partial<IDraft> = {}, role: AdminRole = 'MAKER', path = 'details') {
  useSessionStore
    .getState()
    .signIn({ username: 'u', displayName: 'U', roles: [role], passwordChangeRequired: false });
  vi.mocked(getDraftService).mockResolvedValueOnce(draftResponse(changes));
  return renderWithProviders(
    <Routes>
      <Route path={ROUTES.home} element={<p>dashboard page</p>} />
      <Route path={ROUTES.draftBuilder} element={<DraftBuilderPage />} />
    </Routes>,
    { route: `/drafts/draft-1/${path}` },
  );
}

const descriptionBox = () => screen.findByRole('textbox', { name: 'Description' });
const conflict = new ApiError('HTTP 409', {
  kind: 'conflict',
  errorCode: ERROR_CODE.DRAFT_CHANGED,
});

describe('DraftBuilderPage details step', () => {
  beforeEach(() => vi.resetAllMocks());
  afterEach(() => resetAllStores());

  it('shows the draft, its stage and where it came from', async () => {
    openDraft();
    expect(await descriptionBox()).toHaveValue('Monthly statement');
    expect(screen.getByRole('textbox', { name: 'Template ID' })).toHaveAttribute('readonly');
    expect(screen.getByText('Draft · becomes v4')).toBeInTheDocument();
    expect(screen.getByText('Copy of v3')).toBeInTheDocument();
    expect(screen.getByText('Saved 18 Dec 2026, 10:42')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /Details/ })).toHaveAttribute('aria-current', 'step');
  });

  it('opens Details for a step that has no page', async () => {
    openDraft({}, 'MAKER', 'data-files');
    expect(await descriptionBox()).toBeInTheDocument();
  });

  it('saves the description with the other parts, then uses the new lockVersion', async () => {
    const user = userEvent.setup();
    openDraft();
    vi.mocked(saveDraftService).mockResolvedValue(
      draftResponse({ description: 'New text', lockVersion: 4 }),
    );
    await user.clear(await descriptionBox());
    await user.type(await descriptionBox(), 'New text ');
    expect(screen.getByText('Unsaved changes')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Save draft' }));

    expect(await screen.findByText(/^Saved /)).toBeInTheDocument();
    expect(saveDraftService).toHaveBeenCalledWith('draft-1', {
      description: 'New text',
      templateHtml: '<html></html>',
      mapping: { fields: [] },
      contract: { type: 'object' },
      lockVersion: 3,
    });

    await user.click(screen.getByRole('button', { name: 'Save draft' }));
    await waitFor(() => expect(saveDraftService).toHaveBeenCalledTimes(2));
    expect(vi.mocked(saveDraftService).mock.calls[1]?.[1].lockVersion).toBe(4);
  });

  it('has no unsaved changes after saving only extra spaces', async () => {
    const user = userEvent.setup();
    openDraft();
    vi.mocked(saveDraftService).mockResolvedValueOnce(draftResponse({ lockVersion: 4 }));
    await user.type(await descriptionBox(), '  ');
    await user.click(screen.getByRole('button', { name: 'Save draft' }));
    await waitFor(() => expect(screen.queryByText('Unsaved changes')).not.toBeInTheDocument());
    expect(await descriptionBox()).toHaveValue('Monthly statement');
  });

  it('does not save a description over 500 characters', async () => {
    const user = userEvent.setup();
    openDraft({ description: 'a'.repeat(500) });
    await user.type(await descriptionBox(), 'b');
    await user.click(screen.getByRole('button', { name: 'Save draft' }));
    expect(await screen.findByText('Keep it to 500 characters.')).toBeInTheDocument();
    expect(saveDraftService).not.toHaveBeenCalled();
  });

  it('keeps the text when someone else changed the draft, and loads theirs on request', async () => {
    const user = userEvent.setup();
    openDraft();
    vi.mocked(saveDraftService).mockRejectedValueOnce(conflict);
    await user.type(await descriptionBox(), ' mine');
    await user.click(screen.getByRole('button', { name: 'Save draft' }));

    expect(await screen.findByText(/Someone else changed this draft/)).toBeInTheDocument();
    expect(await descriptionBox()).toHaveValue('Monthly statement mine');

    vi.mocked(getDraftService).mockResolvedValueOnce(
      draftResponse({ description: 'Theirs', lockVersion: 9 }),
    );
    await user.click(screen.getByRole('button', { name: 'Load latest version' }));
    await waitFor(async () => expect(await descriptionBox()).toHaveValue('Theirs'));
    expect(screen.queryByText(/Someone else changed this draft/)).not.toBeInTheDocument();
  });

  it('goes to the Design step after Save and continue, without asking', async () => {
    const user = userEvent.setup();
    openDraft();
    vi.mocked(checkHtmlService).mockReturnValue(new Promise(() => {}));
    vi.mocked(saveDraftService).mockResolvedValueOnce(
      draftResponse({ description: 'New text', lockVersion: 4 }),
    );
    await user.clear(await descriptionBox());
    await user.type(await descriptionBox(), 'New text');
    await user.click(screen.getByRole('button', { name: 'Save and continue' }));
    expect(await screen.findByRole('heading', { name: 'Design file' })).toBeInTheDocument();
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('discards only after confirming, then leaves the builder', async () => {
    const user = userEvent.setup();
    openDraft();
    vi.mocked(discardDraftService).mockResolvedValueOnce({
      message: 'ok',
      statusCode: 200,
      data: null,
    });
    await user.click(await screen.findByRole('button', { name: 'Discard draft' }));
    expect(discardDraftService).not.toHaveBeenCalled();
    await screen.findByRole('dialog');
    await user.click(screen.getByRole('button', { name: 'Discard draft' }));
    expect(await screen.findByText('dashboard page')).toBeInTheDocument();
  });

  it.each([
    ['a reviewer', {}, 'CHECKER' as const, /Only template authors/],
    ['a sent draft', { stage: 'IN_REVIEW' as const }, 'MAKER' as const, /sent for approval/],
  ])('is read-only for %s', async (_case, changes, role, message) => {
    openDraft(changes, role);
    expect(await descriptionBox()).toBeDisabled();
    expect(screen.getByText(message)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Save draft' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Discard draft' })).not.toBeInTheDocument();
  });

  it('says when the draft does not exist', async () => {
    vi.mocked(getDraftService).mockReset();
    vi.mocked(getDraftService).mockRejectedValueOnce(
      new ApiError('HTTP 404', { kind: 'not_found', errorCode: ERROR_CODE.DRAFT_NOT_FOUND }),
    );
    renderWithProviders(
      <Routes>
        <Route path={ROUTES.draftBuilder} element={<DraftBuilderPage />} />
      </Routes>,
      { route: '/drafts/nope/details' },
    );
    expect(await screen.findByText(/This draft doesn't exist/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Try again' })).not.toBeInTheDocument();
  });
});
