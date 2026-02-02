import { useCallback, useEffect, useState } from 'react';
import { getPerformanceDetail } from '../api/performance.api';

export function usePerformanceDetail(performanceId) {
  const [performance, setPerformance] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const fetchPerformance = useCallback(async () => {
    if (!performanceId) {
      return;
    }
    setLoading(true);
    setError(null);
    try {
      const data = await getPerformanceDetail(performanceId);
      setPerformance(data || null);
    } catch (fetchError) {
      setError(fetchError);
      setPerformance(null);
    } finally {
      setLoading(false);
    }
  }, [performanceId]);

  useEffect(() => {
    fetchPerformance();
  }, [fetchPerformance]);

  return {
    performance,
    loading,
    error,
    refresh: fetchPerformance,
  };
}