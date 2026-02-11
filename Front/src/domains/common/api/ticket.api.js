import { httpClient } from '@/shared/api/httpClient';
import { getAccessToken } from '@/shared/storage/authStorage';

const buildAuthHeaders = () => {
    const headers = {};
    const accessToken = getAccessToken();
    if (accessToken) {
        headers.Authorization = `Bearer ${accessToken}`;
    }
    return headers;
};

export const getMyReservations = async ({ type = 'ALL', cursor = null, size = 10 } = {}) => {
    const query = new URLSearchParams();
    query.set('type', type);
    query.set('size', size);
    if (cursor !== null) {
        query.set('cursor', cursor);
    }

    const response = await httpClient.get(`/reservations/my?${query.toString()}`, {
        headers: buildAuthHeaders(),
    });

    if (!response.ok) {
        throw new Error('예매 내역 조회에 실패했습니다.');
    }

    return response.json();
};

export const getTicketDetail = async (reservationId) => {
    const response = await httpClient.get(`/reservations/my/${reservationId}`, {
        headers: buildAuthHeaders(),
    });

    if (!response.ok) {
        throw new Error('티켓 상세 조회에 실패했습니다.');
    }

    return response.json();
};
