package com.incubyte.eventbooking.security;

import com.incubyte.eventbooking.entity.User;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    public String generateToken(User user) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public String extractEmail(String token) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isTokenValid(String token, String expectedEmail) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}