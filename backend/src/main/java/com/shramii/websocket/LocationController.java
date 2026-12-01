package com.shramii.websocket;

import com.shramii.dto.ErrorResponse;
import com.shramii.dto.LocationMessage;
import com.shramii.exception.ApiException;
import com.shramii.service.LocationService;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    /** Agent sends {orderId, lat, lng} to /app/location every 3 seconds. */
    @MessageMapping("/location")
    public void receiveLocation(@Payload LocationMessage message, Principal principal) {
        locationService.handleAgentLocation(StompAuthInterceptor.toAuthUser(principal), message);
    }

    /** Errors go back only to the sender on /user/queue/errors. */
    @MessageExceptionHandler(ApiException.class)
    @SendToUser("/queue/errors")
    public ErrorResponse handleError(ApiException ex) {
        return ErrorResponse.of(ex.getStatus().value(), ex.getStatus().getReasonPhrase(), ex.getMessage());
    }
}
