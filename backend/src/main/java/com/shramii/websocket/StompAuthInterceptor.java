package com.shramii.websocket;

import com.shramii.security.AuthUser;
import com.shramii.security.JwtService;
import com.shramii.service.OrderService;
import io.jsonwebtoken.JwtException;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.security.Principal;

/**
 * CONNECT:   validates the JWT sent in the STOMP "Authorization" header.
 * SUBSCRIBE: only the order's customer (or an admin) can subscribe to /topic/order/{id}.
 */
@Component
public class StompAuthInterceptor implements ChannelInterceptor {

    private static final String ORDER_TOPIC_PREFIX = "/topic/order/";
    private static final String ERROR_QUEUE = "/user/queue/errors";

    private final JwtService jwtService;
    private final OrderService orderService;

    public StompAuthInterceptor(JwtService jwtService, OrderService orderService) {
        this.jwtService = jwtService;
        this.orderService = orderService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        if (accessor.getCommand() == StompCommand.CONNECT) {
            authenticate(accessor);
        } else if (accessor.getCommand() == StompCommand.SUBSCRIBE) {
            authorizeSubscription(accessor);
        }
        return message;
    }

    private void authenticate(StompHeaderAccessor accessor) {
        String header = accessor.getFirstNativeHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new MessagingException("Missing token");
        }
        try {
            AuthUser user = jwtService.parse(header.substring(7));
            accessor.setUser(new UsernamePasswordAuthenticationToken(user, null, user.authorities()));
        } catch (JwtException | IllegalArgumentException e) {
            throw new MessagingException("Invalid or expired token");
        }
    }

    private void authorizeSubscription(StompHeaderAccessor accessor) {
        AuthUser user = toAuthUser(accessor.getUser());
        String destination = accessor.getDestination();
        if (ERROR_QUEUE.equals(destination)) {
            return; // private error queue of the current session
        }
        if (destination == null || !destination.startsWith(ORDER_TOPIC_PREFIX)) {
            throw new MessagingException("Unknown destination");
        }
        try {
            Long orderId = Long.valueOf(destination.substring(ORDER_TOPIC_PREFIX.length()));
            orderService.checkCanTrack(user, orderId);
        } catch (NumberFormatException e) {
            throw new MessagingException("Invalid order id");
        }
    }

    public static AuthUser toAuthUser(Principal principal) {
        if (principal instanceof Authentication auth && auth.getPrincipal() instanceof AuthUser user) {
            return user;
        }
        throw new MessagingException("Not authenticated");
    }
}
