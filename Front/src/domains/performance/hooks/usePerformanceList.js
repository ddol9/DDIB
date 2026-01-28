import { useCallback, useEffect, useState } from 'react';
import { getPerformances } from '../api/performance.api';

export function usePerformanceList() {
  const [performances, setPerformances] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const fetchPerformances = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await getPerformances();
      setPerformances(Array.isArray(data) ? data : []);
    } catch (fetchError) {
      setError(fetchError);
      setPerformances([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchPerformances();
  }, [fetchPerformances]);

  return {
    performances,
    loading,
    error,
    refresh: fetchPerformances,
  };
}