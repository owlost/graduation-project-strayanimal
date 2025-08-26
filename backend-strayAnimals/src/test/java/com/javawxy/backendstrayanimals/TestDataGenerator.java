package com.javawxy.backendstrayanimals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.javawxy.backendstrayanimals.utils.Constants;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.boot.test.web.client.TestRestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CountDownLatch;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class TestDataGenerator {
    @LocalServerPort
    private int port;

    //use to dent http request
    @Autowired
    private TestRestTemplate restTemplate;

    //parse json response from server
    private final ObjectMapper mapper = new ObjectMapper();

    private String baseUrl(String path) {
        return "http://localhost:" + port + path;
    }

    /**
     * Prepare  volunteer users:
     * - Log in using a test phone number whitelist to obtain a token
     * - Call `become_volunteer` to upgrade to volunteer status
     * Return the list of tokens
     */
    private List<String> prepareVolunteerTokens() {

        List<String> phones = new ArrayList<>(Constants.TEST_PHONE_NUMBERS);
        int count = phones.size();

        List<String> tokens = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String phone = phones.get(i);
            try {
                // /user/login
                String loginUrl = baseUrl("/user/login");
                HttpHeaders headers = new HttpHeaders();
                //headers: the Content-Type : application/json
                headers.setContentType(MediaType.APPLICATION_JSON);
                // LoginDTO JSON: {"phoneNumber":"...","code":"123456"}
                String body = String.format("{\"phoneNumber\":\"%s\",\"code\":\"%s\"}", phone, Constants.TEST_CODE);
                //conbine body and header
                HttpEntity<String> req = new HttpEntity<>(body, headers);
                //send request!!! and get response
                ResponseEntity<String> resp = restTemplate.postForEntity(loginUrl, req, String.class);
                if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                    //if unsuccess or null
                    throw new RuntimeException("login  invalid" + phone + ", status=" + resp.getStatusCode());
                }
                //json string => jsonNode
                String token = mapper.readTree(resp.getBody()).path("data").asText();
                if (token == null || token.isEmpty()) {
                    throw new RuntimeException("empty token for phone=" + phone);
                }

                // 2) /user/become_volunteer with token
                String becomeUrl = baseUrl("/user/become_volunteer");
                HttpHeaders h2 = new HttpHeaders();
                h2.set("Authorization", token);
                // no body
                HttpEntity<Void> req2 = new HttpEntity<>(h2);
                ResponseEntity<String> resp2 = restTemplate.postForEntity(becomeUrl, req2, String.class);
                if (!resp2.getStatusCode().is2xxSuccessful()) {
                    throw new RuntimeException("become_volunteer http error for phone=" + phone + ", status=" + resp2.getStatusCode());
                }
                tokens.add(token);
            } catch (Exception e) {
                throw new RuntimeException("prepare volunteer failed for phone=" + phone, e);
            }
        }
        System.out.println("Prepared volunteer user count: " + tokens.size());
        return tokens;
    }

    /**
     * stress test: multiple users enroll in the same group activity
     * configure activityId and userCount
     */
    @Test
    void stressEnrollSameGroupActivity() throws InterruptedException {
        List<String> tokens = prepareVolunteerTokens();

        ExecutorService pool = Executors.newFixedThreadPool(50);
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneGate = new CountDownLatch(tokens.size());
        // result buckets -->use synchronized way
        List<String> successes = Collections.synchronizedList(new ArrayList<>());
        List<String> businessLogicFailures = Collections.synchronizedList(new ArrayList<>()); // e.g., slots full, duplicate signup
        List<String> serverErrors = Collections.synchronizedList(new ArrayList<>());          // HTTP 5xx
        List<String> otherExceptions = Collections.synchronizedList(new ArrayList<>());       // timeouts, HTTP 4xx, etc.

        String enrollUrl = baseUrl("/activity_signup/enrollActivity/" + 1);

        for (String token : tokens) {
            pool.submit(() -> {
                try {
                    startGate.await();
                    HttpHeaders headers = new HttpHeaders();
                    headers.set("Authorization", token);
                    HttpEntity<Void> req = new HttpEntity<>(headers);
                    ResponseEntity<String> resp = restTemplate.postForEntity(enrollUrl, req, String.class);

                    // Response classification
                    if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                        JsonNode root = mapper.readTree(resp.getBody());
                        if (root.path("success").asBoolean(false)) {
                            successes.add(token);
                        } else {
                            businessLogicFailures.add(root.path("errorMsg").asText("unknown business error"));
                        }
                    } else if (resp.getStatusCode().is5xxServerError()) {
                        serverErrors.add("HTTP " + resp.getStatusCode());
                    } else {
                        otherExceptions.add("HTTP " + resp.getStatusCode());
                    }
                } catch (Exception e) {
                    otherExceptions.add(e.getMessage());
                } finally {
                    doneGate.countDown();
                }
            });
        }
//count time
        long start = System.currentTimeMillis();
        //start
        startGate.countDown();
        doneGate.await(60, TimeUnit.SECONDS);
        long cost = System.currentTimeMillis() - start;

        pool.shutdownNow();

        System.out.println("Concurrent enroll finished, cost(ms): " + cost);
        System.out.println("----------------------------------");
        System.out.println("Total requests: " + 50);
        System.out.println("Success count: " + successes.size());
        int totalFailures = 50 - successes.size();
        System.out.println("Total failures: " + totalFailures);
        System.out.println("  - Business logic failures (e.g., slots full): " + businessLogicFailures.size());
        System.out.println("  - Server errors (5xx): " + serverErrors.size());
        System.out.println("  - Other exceptions (timeouts/client errors/etc.): " + otherExceptions.size());
        System.out.println("----------------------------------");
    }
}
