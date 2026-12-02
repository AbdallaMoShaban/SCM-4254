package com.scm.servicea.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CourseNotificationHandler extends TextWebSocketHandler {

    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, Set<WebSocketSession>> subscriptions = new ConcurrentHashMap<>();

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            JsonNode node = mapper.readTree(message.getPayload());
            String action = node.path("action").asText();
            String resourceId = node.path("resourceId").asText();

            if (!"subscribe".equalsIgnoreCase(action) || resourceId.isBlank()) {
                session.sendMessage(new TextMessage("{\"status\":\"error\",\"message\":\"Send {'action':'subscribe','resourceId':'4254-R1'}\"}"));
                return;
            }

            subscriptions.computeIfAbsent(resourceId, k -> ConcurrentHashMap.newKeySet()).add(session);
            session.sendMessage(new TextMessage("{\"status\":\"subscribed\",\"resourceId\":\"" + resourceId + "\"}"));
        } catch (Exception e) {
            session.sendMessage(new TextMessage("{\"status\":\"error\",\"message\":\"Invalid JSON\"}"));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        subscriptions.values().forEach(sessions -> sessions.remove(session));
    }

    public void broadcastEvent(String transactionId, String resourceId, String eventType, int remainingCapacity) {
        Set<WebSocketSession> sessions = subscriptions.get(resourceId);
        if (sessions == null || sessions.isEmpty()) return;

        String payload = String.format(
                "{\"transactionId\":\"%s\",\"resourceId\":\"%s\",\"eventType\":\"%s\",\"remainingCapacity\":%d}",
                transactionId, resourceId, eventType, remainingCapacity
        );

        for (WebSocketSession s : sessions) {
            if (s.isOpen()) {
                try {
                    s.sendMessage(new TextMessage(payload));
                } catch (Exception ignored) {}
            }
        }
    }
}