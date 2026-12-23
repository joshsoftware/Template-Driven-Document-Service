import { useCallback } from 'react';
import { useBeforeUnload, useBlocker, type Blocker } from 'react-router-dom';

// Pass as navigate's state to leave without asking, such as right after a save
export const LEAVE_WITHOUT_ASKING = Object.freeze({ canLeave: true });

function canLeave(state: unknown): boolean {
  return (state as { canLeave?: boolean } | null)?.canLeave === true;
}

// Stops links, Back and closing the tab while there are unsaved changes. Needs a data router (see App)
export function useUnsavedChangesGuard(hasUnsavedChanges: boolean): Blocker {
  useBeforeUnload(
    useCallback(
      (event) => {
        if (hasUnsavedChanges) event.preventDefault();
      },
      [hasUnsavedChanges],
    ),
  );
  return useBlocker(
    ({ currentLocation, nextLocation }) =>
      hasUnsavedChanges &&
      currentLocation.pathname !== nextLocation.pathname &&
      !canLeave(nextLocation.state),
  );
}
