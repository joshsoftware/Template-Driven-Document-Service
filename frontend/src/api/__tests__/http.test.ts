import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../axiosInstance', () => ({ default: { post: vi.fn() } }));

import axiosInstance from '../axiosInstance';
import { POST_FILE } from '../http';

const mockedPost = vi.mocked(axiosInstance.post);

describe('POST_FILE', () => {
  beforeEach(() => vi.clearAllMocks());

  it('asks for a file and returns it', async () => {
    const pdf = new Blob(['%PDF'], { type: 'application/pdf' });
    mockedPost.mockResolvedValueOnce({ data: pdf });

    await expect(POST_FILE('/preview', { payload: {} })).resolves.toBe(pdf);
    expect(mockedPost).toHaveBeenCalledWith(
      '/preview',
      { payload: {} },
      expect.objectContaining({ responseType: 'blob' }),
    );
  });
});
