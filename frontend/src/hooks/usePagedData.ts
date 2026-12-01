import { useCallback, useEffect, useState } from 'react';
import { getErrorMessage } from '../api/client';
import type { Page } from '../types';

/** Loads one page of data with loading / error state. `fetcher` must be a stable function. */
export function usePagedData<T>(fetcher: (page: number) => Promise<Page<T>>) {
  const [page, setPage] = useState(0);
  const [data, setData] = useState<Page<T> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const reload = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setData(await fetcher(page));
    } catch (e) {
      setError(getErrorMessage(e));
    } finally {
      setLoading(false);
    }
  }, [fetcher, page]);

  useEffect(() => {
    void reload();
  }, [reload]);

  return { data, page, setPage, loading, error, reload };
}
