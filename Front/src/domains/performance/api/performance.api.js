import { httpClient } from '@/shared/api/httpClient';

// export const getVenues = () => httpClient.getJson('/venues');

// export const createVenue = (venueData) => httpClient.postJson('/venues', venueData);

export const getPerformances = () => httpClient.getJson('/ticketing/performances');

export const getPerformanceDetail = (performanceId) => httpClient.getJson(`/api/ticketing/performances/${performanceId}`);