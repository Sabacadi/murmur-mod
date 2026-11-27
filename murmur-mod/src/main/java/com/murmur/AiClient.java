package com.murmur;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Cliente minimo para APIs compatibles con OpenAI. Se llama SIEMPRE fuera del hilo del servidor. */
public class AiClient {

    /** msgs: pares {rol, contenido}. Devuelve null si falla (el mod usa frases de respaldo). */
    public static String chat(String url, String key, String model, List<String[]> msgs) {
        if (key == null || key.trim().isEmpty()) return null;
        HttpURLConnection c = null;
        try {
            JsonObject body = new JsonObject();
            body.addProperty("model", model);
            body.addProperty("max_tokens", 120);
            body.addProperty("temperature", 0.9);
            JsonArray arr = new JsonArray();
            for (String[] m : msgs) {
                JsonObject o = new JsonObject();
                o.addProperty("role", m[0]);
                o.addProperty("content", m[1]);
                arr.add(o);
            }
            body.add("messages", arr);

            c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestMethod("POST");
            c.setRequestProperty("Content-Type", "application/json");
            c.setRequestProperty("Authorization", "Bearer " + key.trim());
            c.setConnectTimeout(8000);
            c.setReadTimeout(20000);
            c.setDoOutput(true);
            try (OutputStream os = c.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            if (c.getResponseCode() != 200) return null;

            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
            }
            JsonObject root = new JsonParser().parse(sb.toString()).getAsJsonObject();
            String text = root.getAsJsonArray("choices").get(0).getAsJsonObject()
                    .getAsJsonObject("message").get("content").getAsString().trim();
            if (text.length() > 240) text = text.substring(0, 240);
            return text.isEmpty() ? null : text;
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }
}
