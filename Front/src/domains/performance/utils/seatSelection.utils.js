export const ZONE_MAPPING = { VVIP: 'VIP', VIP: 'R', R: 'S' };
export const ZONE_ORDER = ['VIP', 'R', 'S'];

export const mapSeatTypeToZone = (seatType) => ZONE_MAPPING[seatType] || seatType || '';

export const getMappedSeatConfig = (seatConfig = []) => {
  const normalized = Array.isArray(seatConfig) ? seatConfig : [];
  return normalized.map((config) => ({
    ...config,
    seatType: mapSeatTypeToZone(config?.seatType),
  }));
};

export const sortSeatConfigByZone = (seatConfig = []) => {
  const normalized = Array.isArray(seatConfig) ? seatConfig : [];
  return [...normalized].sort((a, b) => {
    const aIndex = ZONE_ORDER.indexOf(a?.seatType);
    const bIndex = ZONE_ORDER.indexOf(b?.seatType);
    return (aIndex === -1 ? 999 : aIndex) - (bIndex === -1 ? 999 : bIndex);
  });
};

export const getSortedSeatConfig = (seatConfig = []) => sortSeatConfigByZone(getMappedSeatConfig(seatConfig));

export const formatTime = (seconds) => {
  if (seconds === null || seconds === undefined) return '--:--';
  const minutes = Math.floor(seconds / 60);
  const secs = seconds % 60;
  return `${String(minutes).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
};

export const getSeatColorClass = ({ seat, isSelected }) => {
  if (!seat) return 'bg-muted';

  if (isSelected || seat.status === 'mine') {
    return 'bg-indigo-500 hover:bg-indigo-600 text-white';
  }

  if (seat.status === 'sold' || seat.status === 'occupied') {
    return 'bg-gray-300 text-gray-500 cursor-not-allowed';
  }

  if (seat.zone === 'VIP') {
    return 'bg-red-200 hover:bg-red-300 text-red-800';
  }
  if (seat.zone === 'R') {
    return 'bg-blue-200 hover:bg-blue-300 text-blue-800';
  }
  if (seat.zone === 'S') {
    return 'bg-emerald-200 hover:bg-emerald-300 text-emerald-800';
  }

  return 'bg-gray-200 hover:bg-gray-300 text-gray-700';
};

