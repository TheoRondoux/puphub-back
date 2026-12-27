package com.puphub.backend.config;

import com.puphub.backend.service.PuppyService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Identifies the account from the header set by the reverse proxy after Authelia has authenticated the
 * request, and keeps each account on its own puppy. The header is trusted as is: the API must only be
 * reachable through that proxy.
 */
@Component
public class AuthenticationInterceptor implements HandlerInterceptor {

    /** Request attribute holding the authenticated username. */
    public static final String USERNAME = "puphub.username";

    private static final int MAX_USERNAME_LENGTH = 255;

    private final PuppyService puppyService;
    private final String userHeader;

    public AuthenticationInterceptor(PuppyService puppyService,
                                     @Value("${app.auth.user-header}") String userHeader) {
        this.puppyService = puppyService;
        this.userHeader = userHeader;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // CORS preflight requests carry no credentials and reach no controller.
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        String username = request.getHeader(userHeader);
        if (username == null || username.isBlank() || username.length() > MAX_USERNAME_LENGTH) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        request.setAttribute(USERNAME, username);

        // Every route under a puppy is checked here, so controllers cannot forget to.
        Map<?, ?> pathVariables = (Map<?, ?>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (pathVariables != null && pathVariables.get("puppyId") instanceof String puppyId) {
            puppyService.requireOwned(parseId(puppyId), username);
        }
        return true;
    }

    private Long parseId(String puppyId) {
        try {
            return Long.valueOf(puppyId);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Puppy not found");
        }
    }
}
