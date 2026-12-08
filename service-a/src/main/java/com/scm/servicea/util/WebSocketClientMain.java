package com.scm.servicea.util;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.Scanner;
import java.util.concurrent.CompletionStage;

public class WebSocketClientMain {

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("Usage: pass JWT token as first argument, and optional resourceId as second (default: 4254-R1)");
            System.exit(1);
        }

        String token = args[0];
        String resourceId = args.length > 1 ? args[1] : "4254-R1";
        String wsUrl = "ws://localhost:8080/ws/courses?token=" + token;

        WebSocket.Listener listener = new WebSocket.Listener() {
            @Override
            public void onOpen(WebSocket webSocket) {
                System.out.println("[CONNECTED] Persistent WebSocket session opened.");
                webSocket.request(1);
            }

            @Override
            public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                System.out.println("[EVENT RECEIVED] " + data);
                webSocket.request(1);
                return null;
            }

            @Override
            public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                System.out.println("[CLOSED] Status: " + statusCode + ", Reason: " + reason);
                return null;
            }

            @Override
            public void onError(WebSocket webSocket, Throwable error) {
                System.err.println("[ERROR] " + error.getMessage());
            }
        };

        WebSocket ws = HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .buildAsync(URI.create(wsUrl), listener)
                .join();

        // 1. Test invalid JSON validation error first (Task 4a)
        ws.sendText("{\"action\":\"invalid\"}", true).join();
        Thread.sleep(500);

        // 2. Subscribe to target resource (Task 4a)
        String subscribeJson = String.format("{\"action\":\"subscribe\",\"resourceId\":\"%s\"}", resourceId);
        ws.sendText(subscribeJson, true).join();

        System.out.println("Listening for live REST events on " + resourceId + "... Press ENTER to exit.");
        new Scanner(System.in).nextLine();
        ws.sendClose(WebSocket.NORMAL_CLOSURE, "Client exit").join();
    }
}