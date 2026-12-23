package com.loanservicing.devtools;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import java.util.stream.StreamSupport;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Exercises the running local-profile backend. Writes to a disposable seeded database. */
@EnabledIfSystemProperty(named = "loan.daily.smoke", matches = "true")
class DailySmokeTest {
    private static final String BASE = "http://127.0.0.1:8080/api/v1";
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper json = new ObjectMapper()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    @Test
    void gracePeriodPaymentAndDisbursement() throws Exception {
        String admin = login("admin@loan.local");
        String john = login("john@loan.local");
        String broker = login("broker@loan.local");
        JsonNode loans = get("/loans", john);
        assertTrue(loans.isArray());
        assertEquals(1, loans.size(), "Use a fresh seeded database");
        JsonNode loan = loans.get(0);
        long loanId = loan.required("id").longValue();
        LocalDate due = LocalDate.parse(loan.required("nextDueDate").asText());
        LocalDate grace = due.plusDays(loan.required("graceDays").intValue());
        BigDecimal expectedFee = money(loan, "monthlyPiPayment")
                .multiply(money(loan, "lateChargePercent"))
                .movePointLeft(2).setScale(2, RoundingMode.HALF_UP)
                .max(money(loan, "lateChargeMinimum"));

        JsonNode s = snapshot(admin);
        assertEquals(0, s.required("clock").required("offsetDays").intValue());
        assertTrue(s.required("clock").required("history").isEmpty());
        assertTrue(loan.required("charges").isEmpty());
        assertTrue(today(s).isBefore(due), "Fresh simulation required");
        pass("Fresh simulation");

        request("GET", "/dev/servicing-day", broker, null, 403, Map.of());
        request("POST", "/dev/clock/next-day?expectedToday=" + today(s),
                broker, Map.of(), 403, Map.of());
        LocalDate old = today(s);
        s = advance(admin, s);
        request("POST", "/dev/clock/next-day?expectedToday=" + old,
                admin, Map.of(), 422, Map.of());
        pass("Admin-only access and duplicate date protection");

        s = through(admin, s, due);
        assertState(s, loanId, "DUE_TODAY", BigDecimal.ZERO);
        pass("No late fee on due date");
        s = through(admin, s, grace);
        assertState(s, loanId, "IN_GRACE", BigDecimal.ZERO);
        pass("No late fee on last grace day");
        s = advance(admin, s);
        assertState(s, loanId, "GRACE_EXPIRED", expectedFee);
        assertMoney(BigDecimal.ZERO, money(row(s, loanId), "pendingLateFee"));
        LocalDate originalDue = LocalDate.parse(row(s, loanId).required("nextDueDate").asText());
        pass("Late fee assessed after grace expires");

        post("/dev/jobs/run-all", admin, Map.of());
        s = snapshot(admin);
        assertMoney(expectedFee, money(row(s, loanId), "assessedLateFeesOutstanding"));
        assertEquals(0, s.required("clock").required("history").get(0)
                .required("lateFeesAdded").intValue());
        s = advance(admin, s);
        assertMoney(expectedFee, money(row(s, loanId), "assessedLateFeesOutstanding"));
        pass("Repeated nightly runs do not duplicate late fees");

        BigDecimal amount = money(get("/loans/" + loanId + "/amount-due", john), "totalDue");
        long bank = get("/borrowers/me/bank-accounts", john).get(0).required("id").longValue();
        JsonNode payment = request("POST", "/payments", john,
                Map.of("loanId", loanId, "bankAccountId", bank, "amount", amount.toPlainString()),
                201, Map.of("Idempotency-Key", UUID.randomUUID().toString()));
        long paymentId = payment.required("id").longValue();
        s = snapshot(admin);
        assertTrue(LocalDate.parse(row(s, loanId).required("nextDueDate").asText()).isAfter(originalDue));
        assertMoney(BigDecimal.ZERO, money(row(s, loanId), "assessedLateFeesOutstanding"));
        pass("Payment clears late fee and advances due date");

        assertPayouts(admin, paymentId, "/disbursements", 2, "PENDING");
        assertPayouts(admin, paymentId, "/broker-disbursements", 1, "PENDING");
        pass("Two lender payouts and one broker payout pending");
        s = advance(admin, s);
        assertPayouts(admin, paymentId, "/disbursements", 2, "PAID");
        assertPayouts(admin, paymentId, "/broker-disbursements", 1, "PAID");
        assertMoney(BigDecimal.ZERO, money(row(s, loanId), "assessedLateFeesOutstanding"));
        pass("Nightly fake ACH paid all recipients; no repeated late fee");
        System.out.println("Daily HTTP smoke test finished. Test database and simulated clock have changed.");
    }

    private String login(String email) throws Exception {
        return post("/auth/get_auth_token", null,
                Map.of("username", email, "password", "password")).required("token").asText();
    }

    private JsonNode snapshot(String admin) throws Exception {
        return get("/dev/servicing-day", admin);
    }

    private LocalDate today(JsonNode snapshot) {
        return LocalDate.parse(snapshot.required("clock").required("today").asText());
    }

    private JsonNode row(JsonNode snapshot, long loanId) {
        return StreamSupport.stream(snapshot.required("loans").spliterator(), false)
                .filter(n -> n.required("loanId").longValue() == loanId)
                .findFirst().orElseThrow(() -> new AssertionError("Loan missing: " + loanId));
    }

    private JsonNode advance(String admin, JsonNode before) throws Exception {
        LocalDate previous = today(before);
        JsonNode result = post("/dev/clock/next-day?expectedToday=" + previous, admin, Map.of());
        JsonNode after = snapshot(admin);
        assertEquals(previous.plusDays(1), today(after));
        assertEquals(today(after).toString(), result.required("today").asText());
        return after;
    }

    private JsonNode through(String admin, JsonNode s, LocalDate target) throws Exception {
        while (today(s).isBefore(target)) s = advance(admin, s);
        assertEquals(target, today(s));
        return s;
    }

    private void assertState(JsonNode s, long loanId, String state, BigDecimal fee) {
        JsonNode r = row(s, loanId);
        assertEquals(state, r.required("paymentState").asText());
        assertMoney(fee, money(r, "assessedLateFeesOutstanding"));
    }

    private void assertPayouts(String admin, long paymentId, String path, int count, String status)
            throws Exception {
        List<JsonNode> payouts = StreamSupport.stream(get(path, admin).spliterator(), false)
                .filter(n -> n.required("paymentId").longValue() == paymentId).toList();
        assertEquals(count, payouts.size(), path);
        for (JsonNode payout : payouts) assertEquals(status, payout.required("status").asText());
    }

    private BigDecimal money(JsonNode node, String field) {
        return new BigDecimal(node.required(field).asText());
    }

    private void assertMoney(BigDecimal expected, BigDecimal actual) {
        assertEquals(0, expected.compareTo(actual), "Expected " + expected + ", actual " + actual);
    }

    private JsonNode get(String path, String token) throws Exception {
        return request("GET", path, token, null, 200, Map.of());
    }

    private JsonNode post(String path, String token, Object body) throws Exception {
        return request("POST", path, token, body, 200, Map.of());
    }

    private JsonNode request(String method, String path, String token, Object body,
                             int expected, Map<String, String> headers) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create(BASE + path))
                .timeout(Duration.ofSeconds(30)).header("Content-Type", "application/json");
        if (token != null) builder.header("Authorization", "Bearer " + token);
        headers.forEach(builder::header);
        builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        var response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        // Avoid printing credentials, tokens or financial response bodies in test logs.
        assertEquals(expected, response.statusCode(), method + " " + path);
        if (expected >= 400 || response.body().isBlank()) return json.nullNode();
        return json.readTree(response.body());
    }

    private void pass(String label) {
        System.out.println("PASS " + label);
    }
}
