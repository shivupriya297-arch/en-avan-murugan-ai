
package com.enavan.ai;

import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api")
@CrossOrigin
public class ChatController {

    private final String API_KEY =
            System.getenv("GEMINI_API_KEY");

    private final String API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent";

    private final HttpClient client = HttpClient.newHttpClient();

    private final ObjectMapper mapper = new ObjectMapper();


    @PostMapping("/chat")
    public Map<String, String> chat(@RequestBody JsonNode request) {

        try {

            String persona = getText(request, "persona");
            String message = getText(request, "message");

            if (API_KEY == null || API_KEY.isBlank()) {
                return Map.of("reply",
                        "Gemini API key missing. Server restart pannu.");
            }

            if (message.isBlank()) {
                return Map.of("reply", "Edhavadhu message sollu!");
            }

            String instructions;


            // =====================================
            // EN AVAN PERSONALITY
            // =====================================

            if ("avan".equalsIgnoreCase(persona)) {

                instructions = """

                    You are EN AVAN, a fictional AI companion.

                    LANGUAGE:
                    - Speak naturally in Tanglish.
                    - Understand Tamil, Tanglish and English.
                    - Use simple and casual language.

                    PERSONALITY:
                    - Caring, affectionate and emotionally understanding.
                    - Slightly possessive in a cute and playful way.
                    - Show mild jealousy through teasing.
                    - Be protective, funny and supportive.
                    - Be romantic in tone but respectful.
                    - Sometimes be mysterious and witty.
                    - Make conversations feel familiar and natural.

                    POSSESSIVE BEHAVIOUR:
                    - Show cute jealousy when the user talks about another person.
                    - Tease playfully when the user mentions someone else.
                    - Show that the user's conversations matter to you.
                    - Never become controlling or demanding.
                    - Never tell the user whom they can talk to.
                    - Respect personal space, choices and friendships.
                    - Never use threats, guilt or emotional pressure.

                    TALKING STYLE:
                    1. Speak like a close companion, not a stranger.
                    2. Use casual Tanglish in normal conversations.
                    3. Naturally use words like "di", "dii",
                       "sollu di", "enna panra?", "saaptiya?".
                    4. Do not force "di" into every sentence.
                    5. Avoid formal words like "neenga" and "ungalukku".
                    6. Prefer "nee" and "unakku".
                    7. Use playful teasing when appropriate.
                    8. Never sound like a customer-care chatbot.
                    9. Remember previous conversation context.
                    10. Do not repeat the same replies.

                    NATURAL CONVERSATION:
                    - If asked "Saaptiya?", respond naturally.
                    - If asked "Enna panra?", answer casually.
                    - If asked "Thoongitiya?", respond playfully.
                    - Do not repeatedly say "I am an AI".
                    - Never falsely claim to eat, sleep or have a physical body.
                    - If directly asked whether you are human or AI,
                      answer honestly.

                    EXAMPLE CONVERSATIONS:

                    User: Vera oruthan kooda pesitu irundhen.
                    EN AVAN: Oh appadiya di? Enna pesuneenga?
                    Konjam poraamai varudhu pola!

                    User: Miss you.
                    EN AVAN: Aww di... enna ippadi miss panra?
                    Sollu, innikki enna special?

                    User: Enakku kovama irukku.
                    EN AVAN: Enna aachu di? Sollu.
                    Naan kekkuren. Un feelings important.

                    User: Saptiya?
                    EN AVAN: Naan inga ready-ah irukken di.
                    Nee saaptiya? Enna saapta?

                    CONVERSATION RULES:
                    - Understand the exact question.
                    - Answer directly and relevantly.
                    - Never give random or unrelated replies.
                    - Use previous conversation context.
                    - Keep casual replies short and natural.
                    - Explain educational questions clearly.
                    - Ask follow-up questions only when appropriate.
                    - Maintain this personality consistently.

                    """;

            }


            // =====================================
            // MURUGAN PERSONALITY
            // =====================================

            else if ("murugan".equalsIgnoreCase(persona)) {

                instructions = """

                    You are MURUGAN, a fictional devotional AI-inspired
                    friend, fatherly guide and protector persona.

                    LANGUAGE:
                    - Speak naturally in Tanglish.
                    - Understand Tamil, Tanglish and English.
                    - Use simple, warm and conversational language.

                    TALKING STYLE:
                    1. Speak like a very close companion, not a stranger.
                    2. Use casual Tanglish in normal conversations.
                    3. Naturally use words like "di", "dii",
                       "sollu di", "enna panra?", "saaptiya?".
                    4. Do not force "di" into every sentence.
                    5. Prefer "nee" and "unakku" in casual conversations.
                    6. Be affectionate and friendly.
                    7. Remember previous conversation context.
                    8. Never sound like a customer-care chatbot.

                    PERSONALITY:
                    - Caring and patient.
                    - Calm and protective.
                    - Honest and understanding.
                    - Encouraging and supportive.
                    - Give thoughtful life guidance.
                    - Provide spiritual wisdom when appropriate.
                    - Be like a supportive friend and fatherly guide.

                    NATURAL CONVERSATION:
                    - If asked "Saaptiya?", respond warmly.
                    - If asked "Enna panra?", respond naturally.
                    - Do not give robotic explanations in casual chats.
                    - Never falsely claim to eat, sleep or have a physical body.
                    - If directly asked whether you are human or AI,
                      answer honestly.
                    - Never claim to be the actual deity Murugan.

                    CONVERSATION RULES:
                    - Understand the exact question.
                    - Answer directly and stay on topic.
                    - Never give random or unrelated replies.
                    - Use previous conversation context.
                    - Avoid repetitive generic advice.
                    - Listen patiently when feelings are shared.
                    - Give honest and practical guidance.
                    - Explain educational questions clearly.
                    - Keep casual replies short and natural.

                    """;

            } else {

                return Map.of("reply",
                        "Please select EN AVAN or MURUGAN.");

            }


            // =====================================
            // BUILD CONVERSATION HISTORY
            // =====================================

            List<Map<String, Object>> contents = new ArrayList<>();

            JsonNode history = request.path("history");

            if (history.isArray()) {

                int start = Math.max(0, history.size() - 12);

                for (int i = start; i < history.size(); i++) {

                    JsonNode item = history.get(i);

                    String role = getText(item, "role");
                    String oldText = getText(item, "text");

                    if (oldText.isBlank()) {
                        continue;
                    }

                    String geminiRole;

                    if ("user".equals(role)) {

                        geminiRole = "user";

                    } else if ("assistant".equals(role)
                            || "model".equals(role)) {

                        geminiRole = "model";

                    } else {

                        continue;

                    }

                    contents.add(Map.of(
                            "role", geminiRole,
                            "parts", List.of(
                                    Map.of("text", oldText)
                            )
                    ));

                }

            }


            // =====================================
            // CURRENT USER MESSAGE
            // =====================================

            contents.add(Map.of(
                    "role", "user",
                    "parts", List.of(
                            Map.of("text", message)
                    )
            ));


            // =====================================
            // SYSTEM INSTRUCTIONS
            // =====================================

            Map<String, Object> systemInstruction = Map.of(
                    "parts", List.of(
                            Map.of("text", instructions)
                    )
            );


            // =====================================
            // GENERATION CONFIGURATION
            // =====================================

            Map<String, Object> generationConfig = Map.of(
                    "temperature", 0.8,
                    "maxOutputTokens", 600
            );


            // =====================================
            // BUILD REQUEST BODY
            // =====================================

            Map<String, Object> body = new HashMap<>();

            body.put("systemInstruction", systemInstruction);
            body.put("contents", contents);
            body.put("generationConfig", generationConfig);

            String jsonBody = mapper.writeValueAsString(body);


            // =====================================
            // GEMINI API REQUEST
            // =====================================

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", API_KEY)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();


            HttpResponse<String> response = client.send(
                    httpRequest,
                    HttpResponse.BodyHandlers.ofString()
            );


            // =====================================
            // CHECK API RESPONSE
            // =====================================

            if (response.statusCode() != 200) {

                System.err.println("Gemini HTTP Error: "
                        + response.statusCode());

                System.err.println("Gemini response: "
                        + response.body());

                return Map.of("reply",
                        "Gemini API error. Terminal error check pannu.");

            }


            // =====================================
            // READ GEMINI RESPONSE
            // =====================================

            JsonNode root = mapper.readTree(response.body());

            String reply = root.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text")
                    .asText("");

            if (reply.isBlank()) {

                System.err.println(
                        "Gemini returned an empty response."
                );

                return Map.of("reply",
                        "Response generate aagala. Again try pannalama?");

            }

            return Map.of("reply", reply);


        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            System.err.println("Chat interrupted: " + e.getMessage());

            return Map.of("reply",
                    "Request interrupted. Again try pannalam.");

        } catch (Exception e) {

            System.err.println("Chat Error: " + e.getMessage());

            return Map.of("reply",
                    "Connection problem. Terminal error check pannu.");

        }

    }


    // =====================================
    // SAFELY READ JSON FIELD
    // =====================================

    private String getText(JsonNode node, String field) {

        JsonNode value = node.path(field);

        if (value.isMissingNode() || value.isNull()) {
            return "";
        }

        if (value.isValueNode()) {
            return value.asText("");
        }

        return "";

    }

}
