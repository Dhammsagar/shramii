package com.shramii.service;

import com.shramii.dto.LocationMessage;
import com.shramii.repository.LocationPingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** Proves the "skip ping when agent has not moved" optimization. */
@ExtendWith(MockitoExtension.class)
class LocationServiceTest {

    @Mock OrderService orderService;
    @Mock LocationPingRepository pingRepository;
    @Mock SimpMessagingTemplate messagingTemplate;
    @InjectMocks LocationService locationService;

    @Test
    void stationaryAgentIsWrittenOnlyOnce() {
        int writes = 0;
        for (int i = 0; i < 10; i++) {
            if (locationService.saveIfMoved(2L, new LocationMessage(10L, 18.5204, 73.8567), Instant.now())) {
                writes++;
            }
        }
        System.out.println("[MEASUREMENT] stationary agent: 10 pings received, DB writes = " + writes);
        assertThat(writes).isEqualTo(1);
        verify(pingRepository, times(1)).save(any());
    }

    @Test
    void movingAgentIsWrittenEveryTime() {
        int writes = 0;
        for (int i = 0; i < 10; i++) {
            // each step is ~55 m north
            if (locationService.saveIfMoved(2L, new LocationMessage(10L, 18.5204 + i * 0.0005, 73.8567), Instant.now())) {
                writes++;
            }
        }
        assertThat(writes).isEqualTo(10);
    }

    @Test
    void distanceIsCalculatedInMetres() {
        double d = LocationService.distanceMeters(18.5204, 73.8567, 18.5214, 73.8567);
        assertThat(d).isBetween(110.0, 112.0); // 0.001 deg latitude ~ 111 m
    }
}
