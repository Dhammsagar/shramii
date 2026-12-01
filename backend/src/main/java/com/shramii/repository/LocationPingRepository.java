package com.shramii.repository;

import com.shramii.entity.LocationPing;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface LocationPingRepository extends MongoRepository<LocationPing, String> {

    Optional<LocationPing> findFirstByOrderIdOrderByCreatedAtDesc(Long orderId);
}
