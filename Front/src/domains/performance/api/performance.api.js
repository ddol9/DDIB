import { httpClient } from '@/shared/api/httpClient';

export const getVenues = () => httpClient.getJson('/venues');

export const createVenue = (venueData) => httpClient.postJson('/venues', venueData);

export const getPerformances = () => httpClient.getJson('/performances');

export const getPerformanceDetail = (performanceId) => httpClient.getJson(`/performances/${performanceId}`);