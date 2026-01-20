package com.a406.ddib.ticketing.domain.queue.model.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface QueueRepository extends JpaRepository<Long, Long> {

}