package fr.thrx.puphub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.interaso.webpush.VapidKeys;
import com.jayway.jsonpath.JsonPath;
import fr.thrx.puphub.model.PushSubscription;
import fr.thrx.puphub.service.HostResolver;
import fr.thrx.puphub.service.PushSender;
import fr.thrx.puphub.service.ReminderDispatcher;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Subscriptions and reminders, with a clock moved by hand and a recorded delivery instead of push services. */
// The scheduled task is off: each test runs the dispatch itself.
@SpringBootTest(properties = "app.push.cron=-")
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, PushIntegrationTest.Fakes.class})
class PushIntegrationTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final VapidKeys KEYS = VapidKeys.generate();

    @DynamicPropertySource
    static void vapid(DynamicPropertyRegistry registry) {
        registry.add("app.push.vapid.public-key", () -> base64(KEYS.getApplicationServerKey()));
        registry.add("app.push.vapid.private-key", () -> base64(KEYS.getPrivateKey().getS().toByteArray()));
        registry.add("app.push.vapid.subject", () -> "mailto:test@example.org");
    }

    static class MutableClock extends Clock {
        private volatile Instant instant = Instant.EPOCH;

        /** Local time in Paris. */
        void set(String moment) {
            instant = LocalDateTime.parse(moment).atZone(PARIS).toInstant();
        }

        @Override
        public Instant instant() {
            return instant;
        }

        @Override
        public ZoneId getZone() {
            return PARIS;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant, zone);
        }
    }

    record Delivery(String endpoint, String payload) {
    }

    static class FakeSender implements PushSender {
        final List<Delivery> deliveries = Collections.synchronizedList(new ArrayList<>());
        final Map<String, Outcome> outcomes = new ConcurrentHashMap<>();

        @Override
        public Outcome send(PushSubscription subscription, byte[] payload) {
            if (subscription.getEndpoint().endsWith("/broken")) {
                throw new IllegalStateException("broken");
            }
            deliveries.add(new Delivery(subscription.getEndpoint(), new String(payload, StandardCharsets.UTF_8)));
            return outcomes.getOrDefault(subscription.getEndpoint(), Outcome.SENT);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Fakes {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock();
        }

        @Bean
        @Primary
        FakeSender fakeSender() {
            return new FakeSender();
        }

        /** IP literals are read as they are; names under .test have the address their first label says. */
        @Bean
        @Primary
        HostResolver fakeResolver() {
            return host -> {
                if (host.equals("private.test")) {
                    return new InetAddress[] {InetAddress.getByName("192.168.1.10")};
                }
                if (host.equals("unknown.test")) {
                    throw new UnknownHostException(host);
                }
                if (host.endsWith(".test")) {
                    return new InetAddress[] {InetAddress.getByName("93.184.216.34")};
                }
                return InetAddress.getAllByName(host);
            };
        }
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private MutableClock clock;
    @Autowired
    private FakeSender sender;
    @Autowired
    private ReminderDispatcher dispatcher;
    @Autowired
    private JdbcTemplate jdbc;

    private String owner;
    private String base;

    @BeforeEach
    void createSubscribedPuppy() throws Exception {
        jdbc.update("DELETE FROM puppy");
        sender.deliveries.clear();
        sender.outcomes.clear();
        clock.set("2027-03-10T06:00:00");
        owner = "user-" + UUID.randomUUID();
        String body = send(owner, post("/api/v1/puppies"), """
                {"name":"Milo","birthDate":"2026-12-01"}""")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        base = "/api/v1/puppies/" + JsonPath.<Integer>read(body, "$.id");
        subscribe(owner, endpoint("owner")).andExpect(status().isNoContent());
    }

    @Test
    void walksAreAnnouncedAheadAndMealsAndSolitudeOnTimeWithoutAnyoneOpeningTheApp() throws Exception {
        assertThat(at("2027-03-10T07:29:00")).isEmpty();
        assertThat(at("2027-03-10T07:30:00")).singleElement().satisfies(delivery -> assertThat(delivery.payload())
                .isEqualTo("""
                        {"type":"MEAL","titleCode":"BREAKFAST","title":null,"date":"2027-03-10",\
                        "plannedTime":"07:30:00","puppyName":"Milo"}"""));
        assertThat(at("2027-03-10T07:49:00")).isEmpty();
        assertThat(at("2027-03-10T07:50:00")).singleElement()
                .satisfies(delivery -> assertThat(delivery.payload())
                        .contains("\"type\":\"WALK\"", "MORNING_WALK", "08:00:00"));
        assertThat(at("2027-03-10T16:00:00")).singleElement()
                .satisfies(delivery -> assertThat(delivery.payload()).contains("SOLITUDE_SESSION"));
        // The next day too.
        assertThat(at("2027-03-11T07:30:00")).hasSize(1);
    }

    @Test
    void handWrittenStepsAreRemindedByTheirTitleAndOtherCategoriesAreNot() throws Exception {
        send(owner, post(base + "/days/2027-03-10/steps"), """
                {"title":"Friandise","category":"MEAL","status":"TODO","plannedTime":"10:00"}""")
                .andExpect(status().isCreated());
        send(owner, post(base + "/days/2027-03-10/steps"), """
                {"title":"Brossage","category":"OTHER","status":"TODO","plannedTime":"10:00"}""")
                .andExpect(status().isCreated());

        assertThat(at("2027-03-10T10:00:00")).singleElement()
                .satisfies(delivery -> assertThat(delivery.payload()).contains("\"title\":\"Friandise\""));
    }

    @Test
    void aReminderLeavesOnceEvenWhenTheStepsAreRebuilt() throws Exception {
        assertThat(at("2027-03-10T07:30:00")).hasSize(1);
        assertThat(at("2027-03-10T07:30:00")).isEmpty();
        // Saving the settings replaces the pending steps by new rows.
        settings("""
                "walkTimes":["08:00"],"mealTimes":["07:30"],"walkReminderMinutesBefore":10,
                "solitudeTime":"16:00",
                "quietHoursEnabled":true,"quietStart":"22:00","quietEnd":"07:00\"""");
        assertThat(at("2027-03-10T07:31:00")).isEmpty();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sent_reminder", Integer.class)).isEqualTo(1);
    }

    @Test
    void lateRemindersAreDroppedAfterAnOutage() {
        // Down since 06:00: at 12:23 only the announcement of the 12:30 walk is recent enough.
        assertThat(at("2027-03-10T12:23:00")).singleElement()
                .satisfies(delivery -> assertThat(delivery.payload()).contains("12:30:00"));
        assertThat(at("2027-03-11T12:02:00")).singleElement()
                .satisfies(delivery -> assertThat(delivery.payload()).contains("LUNCH"));
        assertThat(at("2027-03-11T18:36:00")).isEmpty();
    }

    @Test
    void aStepAlreadyDoneIsNotReminded() throws Exception {
        send(owner, post(base + "/walks"), """
                {"startedAt":"2027-03-10T07:40:00","durationMinutes":20}""").andExpect(status().isCreated());

        assertThat(at("2027-03-10T07:50:00")).isEmpty();
    }

    @Test
    void quietHoursCoverTheNightAcrossMidnight() throws Exception {
        String night = """
                "walkTimes":["00:05","07:05","22:05"],"mealTimes":["07:00","22:00"],"walkReminderMinutesBefore":10,"solitudeTime":"16:00","quietStart":"22:00","quietEnd":"07:00","quietHoursEnabled":""";
        settings(night + "true");

        // Announced before the night starts, although the walk itself falls inside it.
        assertThat(at("2027-03-10T21:55:00")).hasSize(1);
        assertThat(at("2027-03-10T22:00:00")).isEmpty();
        assertThat(at("2027-03-10T23:55:00")).isEmpty();
        assertThat(at("2027-03-11T06:55:00")).isEmpty();
        // The end is not quiet, and what fell in the night is not caught up then.
        assertThat(at("2027-03-11T07:00:00")).singleElement()
                .satisfies(delivery -> assertThat(delivery.payload()).contains("07:00:00"));

        settings(night + "false");
        assertThat(at("2027-03-11T23:55:00")).singleElement().satisfies(delivery -> assertThat(delivery.payload())
                .contains("\"date\":\"2027-03-12\"", "\"plannedTime\":\"00:05:00\""));
    }

    @Test
    void everySubscribedMemberIsRemindedUntilRemoved() throws Exception {
        String guest = join();
        subscribe(guest, endpoint("guest")).andExpect(status().isNoContent());
        subscribe(guest, endpoint("guest-phone")).andExpect(status().isNoContent());

        assertThat(at("2027-03-10T07:30:00")).extracting(Delivery::endpoint)
                .containsExactlyInAnyOrder(endpoint("owner"), endpoint("guest"), endpoint("guest-phone"));

        send(owner, delete(base + "/members/" + guest), null).andExpect(status().isNoContent());
        assertThat(at("2027-03-10T12:00:00")).extracting(Delivery::endpoint).containsExactly(endpoint("owner"));
    }

    @Test
    void eachAccountChoosesItsOwnRemindersForAllItsDevices() throws Exception {
        String guest = join();
        subscribe(guest, endpoint("guest")).andExpect(status().isNoContent());
        send(guest, get("/api/v1/push/preferences"), null)
                .andExpect(jsonPath("$.walkReminderEnabled").value(true))
                .andExpect(jsonPath("$.mealReminderEnabled").value(true))
                .andExpect(jsonPath("$.solitudeReminderEnabled").value(true));

        send(guest, put("/api/v1/push/preferences"), """
                {"walkReminderEnabled":true,"mealReminderEnabled":false,"solitudeReminderEnabled":false}""")
                .andExpect(jsonPath("$.mealReminderEnabled").value(false));
        // A new device, or the same one subscribing again, keeps the choice.
        subscribe(guest, endpoint("guest-phone")).andExpect(status().isNoContent());

        assertThat(at("2027-03-10T07:30:00")).extracting(Delivery::endpoint).containsExactly(endpoint("owner"));
        assertThat(at("2027-03-10T07:50:00")).extracting(Delivery::endpoint)
                .containsExactlyInAnyOrder(endpoint("owner"), endpoint("guest"), endpoint("guest-phone"));
        assertThat(at("2027-03-10T16:00:00")).extracting(Delivery::endpoint).containsExactly(endpoint("owner"));

        send(owner, put("/api/v1/push/preferences"), """
                {"walkReminderEnabled":false,"mealReminderEnabled":true,"solitudeReminderEnabled":true}""")
                .andExpect(status().isOk());
        assertThat(at("2027-03-10T17:00:00")).isEmpty();
        assertThat(at("2027-03-10T16:50:00")).extracting(Delivery::endpoint)
                .containsExactlyInAnyOrder(endpoint("guest"), endpoint("guest-phone"));

        send(guest, put("/api/v1/push/preferences"), "{}").andExpect(status().isBadRequest());
        send("stranger-" + UUID.randomUUID(), get("/api/v1/push/preferences"), null)
                .andExpect(status().isNotFound());
    }

    @Test
    void expiredSubscriptionsAreDeletedAndFailuresDoNotStopTheOthers() throws Exception {
        subscribe(owner, endpoint("gone")).andExpect(status().isNoContent());
        subscribe(owner, endpoint("failing")).andExpect(status().isNoContent());
        subscribe(owner, endpoint("broken")).andExpect(status().isNoContent());
        sender.outcomes.put(endpoint("gone"), PushSender.Outcome.GONE);
        sender.outcomes.put(endpoint("failing"), PushSender.Outcome.FAILED);

        assertThat(at("2027-03-10T07:30:00")).extracting(Delivery::endpoint)
                .containsExactlyInAnyOrder(endpoint("owner"), endpoint("gone"), endpoint("failing"));
        assertThat(subscriptions()).containsExactlyInAnyOrder(
                endpoint("owner"), endpoint("failing"), endpoint("broken"));
    }

    @Test
    void nothingIsSentBeforeTheArrivalDayAndChangingTheDateAppliesAtOnce() throws Exception {
        arrival("2027-03-12");
        settings("""
                "walkTimes":["00:05"],"mealTimes":["07:30"],"walkReminderMinutesBefore":10,
                "solitudeTime":"16:00",
                "quietHoursEnabled":false,"quietStart":"22:00","quietEnd":"07:00\"""");
        // The eve, including for the walk of just after midnight.
        assertThat(at("2027-03-11T07:30:00")).isEmpty();
        assertThat(at("2027-03-11T23:55:00")).isEmpty();
        // The arrival day itself.
        assertThat(at("2027-03-12T07:30:00")).hasSize(1);

        arrival("2027-03-20");
        assertThat(at("2027-03-13T07:30:00")).isEmpty();
        arrival("2027-03-14");
        assertThat(at("2027-03-14T07:30:00")).hasSize(1);
    }

    @Test
    void quietHoursApplyOnTheArrivalDay() throws Exception {
        arrival("2027-03-12");

        assertThat(at("2027-03-12T00:00:00")).isEmpty();
        assertThat(at("2027-03-12T07:30:00")).hasSize(1);
    }

    @Test
    void aPuppyWithoutArrivalDateIsRemindedNormally() {
        // The one created for each test only has a birth date.
        assertThat(at("2027-03-10T07:30:00")).hasSize(1);
    }

    @Test
    void publicKeyAndSubscriptionsBelongToTheAccount() throws Exception {
        send(owner, get("/api/v1/push/public-key"), null)
                .andExpect(jsonPath("$.publicKey").value(base64(KEYS.getApplicationServerKey())));

        // Subscribing again updates the row, even from another account.
        String guest = join();
        subscribe(owner, endpoint("owner")).andExpect(status().isNoContent());
        subscribe(guest, endpoint("owner")).andExpect(status().isNoContent());
        assertThat(jdbc.queryForList("SELECT username FROM push_subscription", String.class)).containsExactly(guest);

        String body = "{\"endpoint\":\"%s\"}".formatted(endpoint("owner"));
        send(owner, delete("/api/v1/push/subscriptions"), body).andExpect(status().isNotFound());
        assertThat(subscriptions()).hasSize(1);
        send(guest, delete("/api/v1/push/subscriptions"), body).andExpect(status().isNoContent());
        assertThat(subscriptions()).isEmpty();

        String stranger = "stranger-" + UUID.randomUUID();
        send(stranger, get("/api/v1/push/public-key"), null).andExpect(status().isNotFound());
        subscribe(stranger, endpoint("stranger")).andExpect(status().isNotFound());
        send(stranger, delete("/api/v1/push/subscriptions"), body).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/push/public-key")).andExpect(status().isUnauthorized());
    }

    @Test
    void onlyPublicHttpsEndpointsAndWellFormedKeysAreAccepted() throws Exception {
        for (String refused : new String[] {
                "http://push.test/x", "ftp://push.test/x", "push.test/x", "https://user@push.test/x",
                "https://private.test/x", "https://unknown.test/x", "https://127.0.0.1/x", "https://0.0.0.0/x",
                "https://10.0.0.5/x", "https://172.16.3.4/x", "https://192.168.0.1/x", "https://169.254.169.254/x",
                "https://100.64.0.1/x", "https://[::1]/x", "https://[fe80::1]/x", "https://[fd00::1]/x",
                "https://[::ffff:127.0.0.1]/x", "https://[64:ff9b::7f00:1]/x", "https://[2002:7f00:1::]/x"}) {
            subscribe(owner, refused).andExpect(status().isBadRequest());
        }
        subscribe(owner, "https://93.184.216.34/x").andExpect(status().isNoContent());
        subscribe(owner, "https://[2606:4700::1111]/x").andExpect(status().isNoContent());

        send(owner, post("/api/v1/push/subscriptions"), """
                {"endpoint":"https://push.test/x","keys":{"p256dh":"short","auth":"short"}}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['keys.p256dh']").exists())
                .andExpect(jsonPath("$.errors['keys.auth']").exists());
        send(owner, post("/api/v1/push/subscriptions"), """
                {"endpoint":"https://push.test/x"}""").andExpect(status().isBadRequest());
    }

    /** Runs the scheduled task at this time and returns what it sent. */
    private List<Delivery> at(String moment) {
        clock.set(moment);
        sender.deliveries.clear();
        dispatcher.dispatch();
        return List.copyOf(sender.deliveries);
    }

    private List<String> subscriptions() {
        return jdbc.queryForList("SELECT endpoint FROM push_subscription", String.class);
    }

    private static String endpoint(String name) {
        return "https://push.test/send/" + name;
    }

    private static String base64(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** The body is what PushSubscription.toJSON() gives in a browser. */
    private ResultActions subscribe(String username, String endpoint) throws Exception {
        return send(username, post("/api/v1/push/subscriptions"), """
                {"endpoint":"%s","expirationTime":null,"keys":{"p256dh":"%s","auth":"%s"}}"""
                .formatted(endpoint, base64(KEYS.getApplicationServerKey()), base64(new byte[16])));
    }

    private String join() throws Exception {
        String guest = "guest-" + UUID.randomUUID();
        String invitation = send(owner, post(base + "/invitations"), null)
                .andReturn().getResponse().getContentAsString();
        send(guest, post("/api/v1/invitations/accept"),
                "{\"code\":\"%s\"}".formatted(JsonPath.<String>read(invitation, "$.code")))
                .andExpect(status().isOk());
        return guest;
    }

    private void arrival(String date) throws Exception {
        send(owner, put(base), """
                {"name":"Milo","birthDate":"2026-12-01","arrivalDate":"%s"}""".formatted(date))
                .andExpect(status().isOk());
    }

    private void settings(String members) throws Exception {
        send(owner, put(base + "/reminder-settings"), "{" + members + "}").andExpect(status().isOk());
    }

    private ResultActions send(String username, MockHttpServletRequestBuilder request, String json) throws Exception {
        request.header("Remote-User", username);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }
}
