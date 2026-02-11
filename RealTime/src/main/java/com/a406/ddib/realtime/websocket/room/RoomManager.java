package com.a406.ddib.realtime.websocket.room;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class RoomManager {

    private final Map<String, Set<String>> roomSessions = new ConcurrentHashMap<>();
    private final Map<String, String> sessionToRoom = new ConcurrentHashMap<>();
    private final Map<String, Long> sessionToUser = new ConcurrentHashMap<>();
    private final Map<Long, Long> optionToPerformance = new ConcurrentHashMap<>();

    public void joinRoom(Long performanceId, Long optionId, String sessionId, Long userId) {
        String roomKey = buildRoomKey(performanceId, optionId);

        roomSessions.computeIfAbsent(roomKey, k -> ConcurrentHashMap.newKeySet()).add(sessionId);
        sessionToRoom.put(sessionId, roomKey);
        sessionToUser.put(sessionId, userId);
        optionToPerformance.put(optionId, performanceId);

        log.info("Session {} joined room {} (userId: {})", sessionId, roomKey, userId);
    }

    public void leaveRoom(String sessionId) {
        String roomKey = sessionToRoom.remove(sessionId);
        Long userId = sessionToUser.remove(sessionId);

        if (roomKey != null) {
            Set<String> sessions = roomSessions.get(roomKey);
            if (sessions != null) {
                sessions.remove(sessionId);
                if (sessions.isEmpty()) {
                    roomSessions.remove(roomKey);
                    Long[] parsed = parseRoomKey(roomKey);
                    optionToPerformance.remove(parsed[1]);
                }
            }
            log.info("Session {} left room {} (userId: {})", sessionId, roomKey, userId);
        }
    }

    public String getRoomKey(String sessionId) {
        return sessionToRoom.get(sessionId);
    }

    public Long getUserId(String sessionId) {
        return sessionToUser.get(sessionId);
    }

    public Set<String> getSessionsInRoom(Long performanceId, Long optionId) {
        String roomKey = buildRoomKey(performanceId, optionId);
        return roomSessions.getOrDefault(roomKey, Set.of());
    }

    public int getRoomSize(Long performanceId, Long optionId) {
        String roomKey = buildRoomKey(performanceId, optionId);
        Set<String> sessions = roomSessions.get(roomKey);
        return sessions != null ? sessions.size() : 0;
    }

    public boolean isInRoom(String sessionId) {
        return sessionToRoom.containsKey(sessionId);
    }

    public Long resolvePerformanceId(Long optionId) {
        return optionToPerformance.get(optionId);
    }

    public static String buildRoomKey(Long performanceId, Long optionId) {
        return performanceId + ":" + optionId;
    }

    public static Long[] parseRoomKey(String roomKey) {
        String[] parts = roomKey.split(":");
        return new Long[]{Long.parseLong(parts[0]), Long.parseLong(parts[1])};
    }
}
