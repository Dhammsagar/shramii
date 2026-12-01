package com.shramii.service;

import com.shramii.dto.LocationMessage;
import com.shramii.dto.LocationUpdate;
import com.shramii.entity.LocationPing;
import com.shramii.exception.ApiException;
import com.shramii.repository.LocationPingRepository;
import com.shramii.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LocationService {

    /** Optimization: do not write a new ping if the agent moved less than this. */
    static final double MIN_DISTANCE_METERS = 10.0;
    private static final double EARTH_RADIUS_METERS = 6_371_000;

    private final OrderService orderService;
    private final LocationPingRepository pingRepository;
    private final SimpMessagingTemplate messagingTemplate;

    /** Last SAVED position per order: [lat, lng]. */
    private final Map<Long, double[]> lastSaved = new ConcurrentHashMap<>();

    public LocationService(OrderService orderService, LocationPingRepository pingRepository,
                           SimpMessagingTemplate messagingTemplate) {
        this.orderService = orderService;
        this.pingRepository = pingRepository;
        this.messagingTemplate = messagingTemplate;
    }

    /** Called for every STOMP message on /app/location. Returns true if a DB write happened. */
    public boolean handleAgentLocation(AuthUser agent, LocationMessage message) {
        validate(message);
        orderService.checkAgentCanShare(agent, message.orderId());

        Instant now = Instant.now();
        LocationUpdate update = new LocationUpdate(message.orderId(), message.lat(), message.lng(), now);
        messagingTemplate.convertAndSend("/topic/order/" + message.orderId(), update);

        return saveIfMoved(agent.id(), message, now);
    }

    public Optional<LocationUpdate> latest(AuthUser user, Long orderId) {
        orderService.checkCanTrack(user, orderId);
        return pingRepository.findFirstByOrderIdOrderByCreatedAtDesc(orderId)
                .map(p -> new LocationUpdate(p.getOrderId(), p.getLat(), p.getLng(), p.getCreatedAt()));
    }

    boolean saveIfMoved(Long agentId, LocationMessage message, Instant now) {
        double[] previous = lastSaved.get(message.orderId());
        if (previous != null
                && distanceMeters(previous[0], previous[1], message.lat(), message.lng()) < MIN_DISTANCE_METERS) {
            return false;
        }
        pingRepository.save(new LocationPing(message.orderId(), agentId, message.lat(), message.lng(), now));
        lastSaved.put(message.orderId(), new double[]{message.lat(), message.lng()});
        return true;
    }

    /** Haversine formula: distance between two GPS points in metres. */
    static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_RADIUS_METERS * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private void validate(LocationMessage m) {
        if (m == null || m.orderId() == null || m.lat() == null || m.lng() == null
                || m.lat() < -90 || m.lat() > 90 || m.lng() < -180 || m.lng() > 180) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid location message");
        }
    }
}
