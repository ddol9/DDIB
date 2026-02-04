package com.a406.ddib.swap.domain.swap.service;

import com.a406.ddib.swap.domain.swap.client.TicketingPerformanceSeatSnapshotProvider;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingPerformanceSeatSnapshotItem;
import com.a406.ddib.swap.domain.swap.client.dto.TicketingPerformanceSeatSnapshotResponse;
import com.a406.ddib.swap.domain.swap.entity.Swap;
import com.a406.ddib.swap.domain.swap.entity.SwapRequest;
import com.a406.ddib.swap.domain.swap.entity.SwapRequestStatus;
import com.a406.ddib.swap.domain.swap.entity.SwapStatus;
import com.a406.ddib.swap.domain.swap.repository.SwapRepository;
import com.a406.ddib.swap.domain.swap.repository.SwapRequestRepository;
import com.a406.ddib.swap.domain.swap.service.dto.SwapSeatInfo;
import com.a406.ddib.swap.domain.swap.service.dto.SwapSeatStatus;
import com.a406.ddib.swap.domain.swap.service.dto.SwapSeatStatusItem;
import com.a406.ddib.swap.domain.swap.service.dto.SwapSeatStatusResponse;
import com.a406.ddib.swap.global.exception.CommonErrorCode;
import com.a406.ddib.swap.global.exception.CustomException;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SwapSeatStatusService {

    private final SwapRepository swapRepository;
    private final SwapRequestRepository swapRequestRepository;
    private final TicketingPerformanceSeatSnapshotProvider performanceSeatSnapshotProvider;

    public SwapSeatStatusResponse getSeatStatus(Long swapId, Long ownerUserId, Long performanceOptionId) {
        Swap swap = swapRepository.findById(swapId)
                .orElseThrow(() -> new CustomException(CommonErrorCode.INVALID_REQUEST));

        if (!Objects.equals(swap.getOwnerUserId(), ownerUserId)) {
            throw new CustomException(CommonErrorCode.FORBIDDEN);
        }

        if (performanceOptionId != null && !Objects.equals(swap.getPerformanceOptionId(), performanceOptionId)) {
            throw new CustomException(CommonErrorCode.INVALID_REQUEST);
        }

        TicketingPerformanceSeatSnapshotResponse snapshot = performanceSeatSnapshotProvider
                .getPerformanceSeatSnapshot(swap.getPerformanceOptionId());

        Set<String> receivedKeys = getReceivedSeatKeys(swapId);
        Set<String> sentKeys = getSentSeatKeys(swap.getTicketId(), swap.getPerformanceOptionId());
        Set<String> openSwapKeys = getOpenSwapSeatKeys(swap.getPerformanceOptionId());

        String mySeatKey = toSeatKey(swap.getSeatLabel(), swap.getSeatNumber());
        Integer mySeatPrice = swap.getSeatPrice();

        List<SwapSeatStatusItem> items = snapshot.seats().stream()
                .map(seat -> new SwapSeatStatusItem(
                        seat.seatId(),
                        seat.seatLabel(),
                        seat.seatNumber(),
                        seat.seatType(),
                        seat.price(),
                        resolveStatus(seat, mySeatKey, mySeatPrice, receivedKeys, sentKeys, openSwapKeys)
                ))
                .toList();

        SwapSeatInfo mySeat = resolveMySeat(snapshot.seats(), swap);

        return new SwapSeatStatusResponse(
                swap.getSwapId(),
                resolvePerformanceId(snapshot, swap),
                swap.getPerformanceOptionId(),
                swap.getTicketId(),
                mySeat,
                items
        );
    }

    private Set<String> getReceivedSeatKeys(Long swapId) {
        List<SwapRequest> received = swapRequestRepository
                .findAllBySwap_SwapIdAndRequestStatus(swapId, SwapRequestStatus.PENDING);
        Set<String> keys = new HashSet<>();
        for (SwapRequest request : received) {
            String key = toSeatKey(request.getOfferSeatLabel(), request.getOfferSeatNumber());
            if (key != null) {
                keys.add(key);
            }
        }
        return keys;
    }

    private Set<String> getSentSeatKeys(Long offerTicketId, Long performanceOptionId) {
        List<SwapRequest> sent = swapRequestRepository
                .findAllByOfferTicketIdAndRequestStatusAndSwap_PerformanceOptionId(
                        offerTicketId,
                        SwapRequestStatus.PENDING,
                        performanceOptionId
                );
        Set<String> keys = new HashSet<>();
        for (SwapRequest request : sent) {
            Swap targetSwap = request.getSwap();
            String key = toSeatKey(targetSwap.getSeatLabel(), targetSwap.getSeatNumber());
            if (key != null) {
                keys.add(key);
            }
        }
        return keys;
    }

    private Set<String> getOpenSwapSeatKeys(Long performanceOptionId) {
        List<Swap> openSwaps = swapRepository
                .findAllByPerformanceOptionIdAndStatus(performanceOptionId, SwapStatus.OPEN);
        Set<String> keys = new HashSet<>();
        for (Swap swap : openSwaps) {
            String key = toSeatKey(swap.getSeatLabel(), swap.getSeatNumber());
            if (key != null) {
                keys.add(key);
            }
        }
        return keys;
    }

    private SwapSeatStatus resolveStatus(
            TicketingPerformanceSeatSnapshotItem seat,
            String mySeatKey,
            Integer mySeatPrice,
            Set<String> receivedKeys,
            Set<String> sentKeys,
            Set<String> openSwapKeys
    ) {
        String key = toSeatKey(seat.seatLabel(), seat.seatNumber());
        if (key != null && key.equals(mySeatKey)) {
            return SwapSeatStatus.ME;
        }
        if (key != null && receivedKeys.contains(key)) {
            return SwapSeatStatus.RECEIVED;
        }
        if (key != null && sentKeys.contains(key)) {
            return SwapSeatStatus.SENT;
        }
        if (isAvailable(seat, mySeatPrice, openSwapKeys, key, mySeatKey)) {
            return SwapSeatStatus.AVAILABLE;
        }
        return SwapSeatStatus.UNAVAILABLE;
    }

    private boolean isAvailable(
            TicketingPerformanceSeatSnapshotItem seat,
            Integer mySeatPrice,
            Set<String> openSwapKeys,
            String key,
            String mySeatKey
    ) {
        if (key == null || key.equals(mySeatKey)) {
            return false;
        }
        if (!seat.hasTicket()) {
            return false;
        }
        if (mySeatPrice == null || seat.price() == null || !Objects.equals(seat.price(), mySeatPrice)) {
            return false;
        }
        return openSwapKeys.contains(key);
    }

    private SwapSeatInfo resolveMySeat(List<TicketingPerformanceSeatSnapshotItem> seats, Swap swap) {
        String mySeatKey = toSeatKey(swap.getSeatLabel(), swap.getSeatNumber());
        for (TicketingPerformanceSeatSnapshotItem seat : seats) {
            String key = toSeatKey(seat.seatLabel(), seat.seatNumber());
            if (key != null && key.equals(mySeatKey)) {
                return new SwapSeatInfo(
                        seat.seatId(),
                        seat.seatLabel(),
                        seat.seatNumber(),
                        seat.seatType(),
                        seat.price()
                );
            }
        }
        return new SwapSeatInfo(
                null,
                swap.getSeatLabel(),
                swap.getSeatNumber(),
                swap.getSeatType(),
                swap.getSeatPrice()
        );
    }

    private Long resolvePerformanceId(TicketingPerformanceSeatSnapshotResponse snapshot, Swap swap) {
        if (snapshot != null && snapshot.performanceId() != null) {
            return snapshot.performanceId();
        }
        return swap.getPerformanceId();
    }

    private String toSeatKey(String seatLabel, Integer seatNumber) {
        if (seatLabel == null || seatNumber == null) {
            return null;
        }
        return seatLabel + "#" + seatNumber;
    }
}
