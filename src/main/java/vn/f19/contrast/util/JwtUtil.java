package vn.f19.contrast.util;

import java.util.Base64;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class JwtUtil {
    
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * Extract the user ID from a JWT token
     * 
     * @param token The JWT token
     * @param realm The Keycloak realm
     * @return The user ID or null if not found
     */
    public static String extractUserId(String token, String realm) {
        try {
            // Split the token
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return null;
            }
            
            // Decode the payload
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]));
            
            // Parse JSON
            JsonNode payloadJson = objectMapper.readTree(payload);
            
            // Extract sub claim which contains the user ID
            if (payloadJson.has("sub")) {
                return payloadJson.get("sub").asText();
            }
            
            return null;
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * Extract the username from a JWT token
     * 
     * @param token The JWT token
     * @return The username or null if not found
     */
    public static String extractUsername(String token) {
        try {
            Map<String, Object> claims = extractClaims(token);
            return (String) claims.get("preferred_username");
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * Extract all claims from a JWT token
     * 
     * @param token The JWT token
     * @return A map of claims
     * @throws Exception If the token cannot be parsed
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> extractClaims(String token) throws Exception {
        String[] chunks = token.split("\\.");
        if (chunks.length < 2) {
            throw new IllegalArgumentException("Invalid token format");
        }
        
        Base64.Decoder decoder = Base64.getUrlDecoder();
        String payload = new String(decoder.decode(chunks[1]));
        
        return objectMapper.readValue(payload, Map.class);
    }
} 