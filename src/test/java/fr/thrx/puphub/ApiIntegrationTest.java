package fr.thrx.puphub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

// Without VAPID keys, as on an installation that never configured notifications.
@SpringBootTest(properties = {
        "app.push.vapid.public-key=", "app.push.vapid.private-key=", "app.push.vapid.subject="})
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, ApiIntegrationTest.FixedClock.class})
class ApiIntegrationTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedClock {
        @Bean
        @Primary
        Clock testClock() {
            // Sunday 27 December 2026, 13:00 in Paris, as in the mockups.
            return Clock.fixed(Instant.parse("2026-12-27T12:00:00Z"), ZoneId.of("Europe/Paris"));
        }
    }

    @Autowired
    private MockMvc anonymousMvc;

    @Autowired
    private WebApplicationContext context;

    /** Sends the authentication header of a fresh account with every request. */
    private MockMvc mockMvc;

    private String base;

    /** Account of the puppy created before each test. */
    private String owner;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void createPuppy() throws Exception {
        owner = "user-" + UUID.randomUUID();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .defaultRequest(get("/").header("Remote-User", owner))
                .build();
        String body = send(post("/api/v1/puppies"), """
                {"name":"Milo","birthDate":"2026-08-14","arrivalDate":"2026-10-14"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.age.months").value(4))
                .andExpect(jsonPath("$.age.days").value(13))
                .andReturn().getResponse().getContentAsString();
        base = "/api/v1/puppies/" + JsonPath.<Integer>read(body, "$.id");
    }

    @Test
    void dayIsGeneratedFromRemindersAndWalkTicksItsStep() throws Exception {
        mockMvc.perform(get(base + "/days/2026-12-27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(9))
                .andExpect(jsonPath("$.steps[0].titleCode").value("BREAKFAST"))
                .andExpect(jsonPath("$.steps[1].titleCode").value("MORNING_WALK"))
                .andExpect(jsonPath("$.doneCount").value(0));

        send(post(base + "/walks"), """
                {"startedAt":"2026-12-27T12:40:00","durationMinutes":30,"location":"Parc des Berges"}""")
                .andExpect(status().isCreated());

        mockMvc.perform(get(base + "/days/2026-12-27"))
                .andExpect(jsonPath("$.doneCount").value(1));

        String step = """
                {"title":"Exercice","category":"EXERCISE","status":"TODO","plannedTime":"10:00"}""";
        String added = send(post(base + "/days/2026-12-28/steps"), step)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String stepPath = base + "/days/steps/" + JsonPath.<Integer>read(added, "$.id");
        send(put(stepPath), step.replace("TODO", "DONE")).andExpect(jsonPath("$.status").value("DONE"));
        mockMvc.perform(delete(stepPath)).andExpect(status().isNoContent());

        send(put(base + "/reminder-settings"), """
                {"walkTimes":["09:00"],"mealTimes":[],"walkReminderMinutesBefore":10,"solitudeTime":"16:00",
                 "quietHoursEnabled":true,"quietStart":"22:00","quietEnd":"07:00"}""")
                .andExpect(status().isOk());

        mockMvc.perform(get(base + "/reminder-settings"))
                .andExpect(jsonPath("$.walkTimes.length()").value(1))
                .andExpect(jsonPath("$.mealTimes.length()").value(0))
                .andExpect(jsonPath("$.walkReminderMinutesBefore").value(10));
        send(put(base), """
                {"name":"  Rex ","birthDate":"2026-08-14"}""")
                .andExpect(jsonPath("$.name").value("Rex"));
        mockMvc.perform(get(base))
                .andExpect(jsonPath("$.name").value("Rex"))
                .andExpect(jsonPath("$.arrivalDate").doesNotExist());

        // The done walk is kept; only pending generated steps are rebuilt.
        mockMvc.perform(get(base + "/days/2026-12-27"))
                .andExpect(jsonPath("$.totalCount").value(3))
                .andExpect(jsonPath("$.doneCount").value(1));
        mockMvc.perform(get(base + "/days/2026-12-26"))
                .andExpect(jsonPath("$.totalCount").value(0));
    }

    @Test
    void streaksAndTrainingUnlockAchievements() throws Exception {
        for (int day = 19; day <= 26; day++) {
            send(post(base + "/needs"), """
                    {"type":"PEE","occurredAt":"2026-12-%dT08:00:00","outdoor":true}"""
                    .formatted(day)).andExpect(status().isCreated());
        }
        send(post(base + "/exercises"), """
                {"aloneMinutes":36,"success":true}""").andExpect(status().isCreated());

        mockMvc.perform(get(base + "/achievements"))
                .andExpect(jsonPath("$.totalCount").value(13))
                .andExpect(jsonPath("$.unlockedCount").value(3))
                .andExpect(jsonPath("$.achievements[?(@.code=='ALONE' && @.targetMinutes==60)].progressPercent").value(60))
                .andExpect(jsonPath("$.achievements[?(@.code=='ALONE' && @.targetMinutes==120)].status").value("LOCKED"))
                .andExpect(jsonPath("$.achievements[?(@.code=='ALONE' && @.targetMinutes==120)].targetMinutes").value(120))
                .andExpect(jsonPath("$.achievements[?(@.code=='ALONE' && @.targetMinutes==120)].requiredMinutes").value(60));

        send(post(base + "/achievements/ALONE/acknowledge?targetMinutes=30"), null).andExpect(status().isNoContent());
        mockMvc.perform(get(base + "/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newAchievements.length()").value(2))
                .andExpect(jsonPath("$.solitude.reachedMinutes").value(30))
                .andExpect(jsonPath("$.solitude.nextMinutes").value(60))
                .andExpect(jsonPath("$.cleanliness.dryNightsLastWeek").value(7));

        // With no solitude step left, the object stays in the answer with empty values.
        String stepList = mockMvc.perform(get(base + "/solitude-steps"))
                .andReturn().getResponse().getContentAsString();
        for (Integer stepId : JsonPath.<java.util.List<Integer>>read(stepList, "$[*].id")) {
            mockMvc.perform(delete(base + "/solitude-steps/" + stepId)).andExpect(status().isNoContent());
        }
        mockMvc.perform(get(base + "/dashboard"))
                .andExpect(jsonPath("$.solitude").isMap())
                .andExpect(jsonPath("$.cleanliness.totalToday").value(0))
                .andExpect(jsonPath("$.walks.thisWeek").value(0));

        // An accident breaks the current streak but keeps what was already earned.
        send(post(base + "/needs"), """
                {"type":"PEE","occurredAt":"2026-12-27T10:00:00","outdoor":false}""");
        mockMvc.perform(get(base + "/achievements"))
                .andExpect(jsonPath("$.achievements[?(@.code=='HOUSE_TRAINED_DAY')].status").value("UNLOCKED"))
                .andExpect(jsonPath("$.achievements[?(@.code=='HOUSE_TRAINED_NIGHT')].status").value("UNLOCKED"));
    }

    @Test
    void otherResourcesWorkAndAreScopedToTheirPuppy() throws Exception {
        String body = send(post(base + "/checklist"), """
                {"label":"Panier","checked":false}""")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int itemId = JsonPath.read(body, "$.id");
        send(put(base + "/checklist/" + itemId), """
                {"label":"Panier","checked":true}""").andExpect(jsonPath("$.checked").value(true));
        mockMvc.perform(delete("/api/v1/puppies/999999/checklist/" + itemId)).andExpect(status().isNotFound());

        send(put(base + "/goals"), """
                {"nightStreakGoal":5,"dayStreakGoal":6}""").andExpect(status().isOk());
        mockMvc.perform(get(base + "/goals"))
                .andExpect(jsonPath("$.nightStreakGoal").value(5))
                .andExpect(jsonPath("$.dayStreakGoal").value(6));

        mockMvc.perform(get(base + "/commands")).andExpect(jsonPath("$.length()").value(6));
        send(post(base + "/commands"), """
                {"name":"assis"}""").andExpect(status().isConflict());
        send(post(base + "/exercises"), """
                {"success":true}""").andExpect(status().isBadRequest());

        mockMvc.perform(multipart(HttpMethod.PUT, base + "/photo")
                        .file(new MockMultipartFile("file", "milo.png", "image/png", new byte[] {1, 2, 3})))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(base + "/photo")).andExpect(status().isOk());

        mockMvc.perform(delete(base)).andExpect(status().isNoContent());
        mockMvc.perform(get(base)).andExpect(status().isNotFound());
    }

    @Test
    void newPuppyHasTheDefaultChecklistAndAnUpdateKeepsTheCategory() throws Exception {
        String body = mockMvc.perform(get(base + "/checklist"))
                .andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$[*].label", contains(
                        "Panier + coussin",
                        "Gamelles (1 pour l'eau, 1 pour la nourriture)",
                        "Jouets",
                        "Laisse courte",
                        "Longe",
                        "Collier",
                        "Harnais",
                        "Cage de transport (optionnel)",
                        "Croquettes",
                        "Sécuriser les fils qui pendent")))
                .andExpect(jsonPath("$[?(@.checked == true)]").isEmpty())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<String> categories = JsonPath.read(body, "$[*].category");
        assertThat(categories.subList(0, 9)).containsOnly("EQUIPMENT");
        assertThat(categories.subList(9, 10)).containsOnly("PREPARATION");

        String item = base + "/checklist/" + JsonPath.<Integer>read(body, "$[0].id");
        send(put(item), """
                {"label":"Panier","checked":true}""")
                .andExpect(jsonPath("$.category").value("EQUIPMENT"));
        send(put(item), """
                {"label":"Panier","checked":true,"category":"PREPARATION"}""")
                .andExpect(jsonPath("$.category").value("PREPARATION"));

        send(post(base + "/checklist"), """
                {"label":"Os","checked":false}""")
                .andExpect(jsonPath("$.category").value("PREPARATION"));
        send(post(base + "/checklist"), """
                {"label":"Brosse","checked":false,"category":"EQUIPMENT"}""")
                .andExpect(jsonPath("$.category").value("EQUIPMENT"));
    }

    @Test
    void exerciseCanBeUpdatedEvenWhenItsCommandIsArchived() throws Exception {
        String commands = mockMvc.perform(get(base + "/commands"))
                .andReturn().getResponse().getContentAsString();
        int sit = JsonPath.read(commands, "$[0].id");
        int down = JsonPath.read(commands, "$[1].id");
        String session = """
                {"commandId":%d,"success":%b,"note":"%s"}""";
        String created = send(post(base + "/exercises"), session.formatted(sit, false, "distrait"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String path = base + "/exercises/" + JsonPath.<Integer>read(created, "$.id");

        // The omitted date keeps the recorded one; everything else is replaced.
        send(put(path), """
                {"aloneMinutes":45,"success":true}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aloneMinutes").value(45))
                .andExpect(jsonPath("$.commandId").isEmpty())
                .andExpect(jsonPath("$.note").isEmpty())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.occurredAt").value("2026-12-27T13:00:00"));
        mockMvc.perform(get(base + "/achievements"))
                .andExpect(jsonPath("$.achievements[?(@.code=='ALONE' && @.targetMinutes==30)].status")
                        .value("UNLOCKED"));

        send(put(path), session.formatted(sit, true, "bien"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commandName").value("Assis"));
        mockMvc.perform(delete(base + "/commands/" + sit)).andExpect(status().isNoContent());
        send(put(path), session.formatted(sit, false, "corrigé"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commandName").value("Assis"))
                .andExpect(jsonPath("$.note").value("corrigé"));
        send(put(path), session.formatted(down, true, "")).andExpect(status().isOk());
        send(put(path), session.formatted(sit, true, "")).andExpect(status().isNotFound());

        send(put(path), """
                {"success":true}""").andExpect(status().isBadRequest());
        send(put(base + "/exercises/999999"), session.formatted(down, true, ""))
                .andExpect(status().isNotFound());
    }

    @Test
    void nightsAreDryWithoutAccidentWhileDaysNeedARecordedNeed() throws Exception {
        String night = "$.achievements[?(@.code=='HOUSE_TRAINED_NIGHT')]";
        String day = "$.achievements[?(@.code=='HOUSE_TRAINED_DAY')]";
        String need = """
                {"type":"PEE","occurredAt":"2026-12-%s:00","outdoor":%s}""";

        mockMvc.perform(get(base + "/achievements"))
                .andExpect(jsonPath(night + ".status").value("NOT_STARTED"));

        // An accident three nights ago only leaves the three nights since then.
        send(post(base + "/needs"), need.formatted("23T23:30", false)).andExpect(status().isCreated());
        mockMvc.perform(get(base + "/achievements"))
                .andExpect(jsonPath(night + ".progressPercent").value(42))
                .andExpect(jsonPath(day + ".progressPercent").value(0));

        // One need a week ago starts the follow-up: the nights count, the empty days do not.
        createPuppy();
        send(post(base + "/needs"), need.formatted("20T08:00", true)).andExpect(status().isCreated());
        mockMvc.perform(get(base + "/achievements"))
                .andExpect(jsonPath(night + ".status").value("UNLOCKED"))
                .andExpect(jsonPath(day + ".status").value("NOT_STARTED"));
    }

    @Test
    void needsCanBeCorrectedAndDeleted() throws Exception {
        String need = """
                {"type":"%s","occurredAt":"2026-12-27T%s:00","outdoor":%s,"location":"%s","note":"%s"}""";
        String created = send(post(base + "/needs"), need.formatted("PEE", "08:00", false, "Salon", "tapis"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String path = base + "/needs/" + JsonPath.<Integer>read(created, "$.id");

        send(put(path), need.formatted("POO", "09:15", true, "Jardin", "erreur de saisie"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("POO"))
                .andExpect(jsonPath("$.occurredAt").value("2026-12-27T09:15:00"))
                .andExpect(jsonPath("$.outdoor").value(true));
        mockMvc.perform(get(base + "/needs"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].location").value("Jardin"))
                .andExpect(jsonPath("$[0].note").value("erreur de saisie"));

        send(put(path), """
                {"type":"PEE"}""").andExpect(status().isBadRequest());
        send(put(base + "/needs/999999"), need.formatted("PEE", "08:00", true, "", ""))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete(path)).andExpect(status().isNoContent());
        mockMvc.perform(get(base + "/needs")).andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(delete(path)).andExpect(status().isNotFound());
    }

    @Test
    void walksCanBeCorrectedAndDeleted() throws Exception {
        String walk = """
                {"startedAt":"2026-12-27T%s:00","durationMinutes":%d,"location":"%s","note":"%s"}""";
        String created = send(post(base + "/walks"), walk.formatted("12:40", 30, "Parc", "calme"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String path = base + "/walks/" + JsonPath.<Integer>read(created, "$.id");

        send(put(path), walk.formatted("11:05", 45, "Forêt", "rappel réussi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startedAt").value("2026-12-27T11:05:00"))
                .andExpect(jsonPath("$.durationMinutes").value(45));
        mockMvc.perform(get(base + "/walks"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].location").value("Forêt"))
                .andExpect(jsonPath("$[0].note").value("rappel réussi"));

        send(put(path), walk.formatted("11:05", 0, "Forêt", "")).andExpect(status().isBadRequest());
        send(put(base + "/walks/999999"), walk.formatted("11:05", 45, "", ""))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete(path)).andExpect(status().isNoContent());
        mockMvc.perform(get(base + "/walks")).andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(delete(path)).andExpect(status().isNotFound());
    }

    @Test
    void accountsOnlyReachTheirOwnSinglePuppy() throws Exception {
        String puppy = """
                {"name":"Rex","birthDate":"2026-08-14"}""";
        anonymousMvc.perform(get(base)).andExpect(status().isUnauthorized());
        anonymousMvc.perform(get(base).header("Remote-User", " ")).andExpect(status().isUnauthorized());

        send(post("/api/v1/puppies"), puppy).andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/puppies")).andExpect(jsonPath("$.name").value("Milo"));

        String stranger = "stranger-" + UUID.randomUUID();
        anonymousMvc.perform(get("/api/v1/puppies").header("Remote-User", stranger))
                .andExpect(status().isNotFound());
        for (String path : new String[] {"", "/photo", "/dashboard", "/needs", "/walks", "/exercises", "/commands",
                "/solitude-steps", "/days/2026-12-27", "/reminder-settings", "/achievements", "/goals",
                "/checklist"}) {
            anonymousMvc.perform(get(base + path).header("Remote-User", stranger))
                    .andExpect(status().isForbidden());
        }
        anonymousMvc.perform(delete(base).header("Remote-User", stranger)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/puppies/999999")).andExpect(status().isNotFound());
        mockMvc.perform(get(base)).andExpect(status().isOk());

        // Preflight requests carry no credentials and must still succeed.
        anonymousMvc.perform(options(base)
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    void anInvitedAccountSharesThePuppyAndItsEntriesKeepTheirAuthor() throws Exception {
        String guest = "guest-" + UUID.randomUUID();
        String code = invite();
        assertThat(code).matches("[A-Z0-9]{3}-[A-Z0-9]{3}");

        // Typed without the dash and in lower case.
        accept(guest, code.replace("-", "").toLowerCase())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Milo"))
                .andExpect(jsonPath("$.role").value("MEMBER"));
        anonymousMvc.perform(get("/api/v1/puppies").header("Remote-User", guest))
                .andExpect(jsonPath("$.name").value("Milo"));
        mockMvc.perform(get(base)).andExpect(jsonPath("$.role").value("OWNER"));

        // A code only works once.
        accept("other-" + UUID.randomUUID(), code).andExpect(status().isNotFound());

        anonymousMvc.perform(post(base + "/walks").header("Remote-User", guest)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"startedAt":"2026-12-27T12:40:00","durationMinutes":30}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdBy").value(guest));
        send(post(base + "/needs"), """
                {"type":"PEE","occurredAt":"2026-12-27T08:00:00","outdoor":true}""")
                .andExpect(jsonPath("$.createdBy").value(owner));
        send(post(base + "/exercises"), """
                {"aloneMinutes":10,"success":true}""")
                .andExpect(jsonPath("$.createdBy").value(owner));
        anonymousMvc.perform(get(base + "/dashboard").header("Remote-User", guest))
                .andExpect(jsonPath("$.puppy.role").value("MEMBER"))
                .andExpect(jsonPath("$.latestWalk.createdBy").value(guest));

        mockMvc.perform(get(base + "/members"))
                .andExpect(jsonPath("$[*].username", containsInAnyOrder(owner, guest)));

        // A member can neither invite, delete the puppy nor remove someone else.
        anonymousMvc.perform(post(base + "/invitations").header("Remote-User", guest))
                .andExpect(status().isForbidden());
        anonymousMvc.perform(delete(base).header("Remote-User", guest)).andExpect(status().isForbidden());
        anonymousMvc.perform(delete(base + "/members/" + owner).header("Remote-User", guest))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(base + "/members/" + owner)).andExpect(status().isConflict());

        anonymousMvc.perform(delete(base + "/members/" + guest).header("Remote-User", guest))
                .andExpect(status().isNoContent());
        anonymousMvc.perform(get(base).header("Remote-User", guest)).andExpect(status().isForbidden());
        mockMvc.perform(delete(base + "/members/" + guest)).andExpect(status().isNotFound());
        // What the former member recorded stays.
        mockMvc.perform(get(base + "/walks")).andExpect(jsonPath("$[0].createdBy").value(guest));
    }

    @Test
    void invitationCodesExpireAreReplacedAndCannotBeGuessedForever() throws Exception {
        String guest = "guest-" + UUID.randomUUID();
        String replaced = invite();
        String current = invite();
        accept(guest, replaced).andExpect(status().isNotFound());

        jdbc.update("UPDATE puppy_invitation SET expires_at = TIMESTAMP '2026-12-27 12:59:00' WHERE code = ?", current);
        accept(guest, current).andExpect(status().isNotFound());

        // An account that already has a puppy keeps it, and the code stays usable.
        String code = invite();
        accept(owner, code).andExpect(status().isConflict());

        for (int attempt = 0; attempt < 3; attempt++) {
            accept(guest, "nope").andExpect(status().isNotFound());
        }
        accept(guest, code).andExpect(status().isTooManyRequests());
        accept("patient-" + UUID.randomUUID(), code).andExpect(status().isOk());
    }

    @Test
    void pushRoutesSayThatNotificationsAreNotConfigured() throws Exception {
        String detail = "Push notifications are not configured on this server";
        mockMvc.perform(get("/api/v1/push/public-key"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value(detail));
        mockMvc.perform(get("/api/v1/push/preferences")).andExpect(status().isServiceUnavailable());
        send(post("/api/v1/push/subscriptions"), """
                {"endpoint":"https://push.example.org/x","keys":{"p256dh":"B%s","auth":"%s"}}"""
                .formatted("A".repeat(86), "A".repeat(22)))
                .andExpect(status().isServiceUnavailable());
        send(delete("/api/v1/push/subscriptions"), """
                {"endpoint":"https://push.example.org/x"}""")
                .andExpect(status().isServiceUnavailable());
    }

    private String invite() throws Exception {
        String body = send(post(base + "/invitations"), null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expiresAt").value("2027-01-03T13:00:00"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.code");
    }

    private ResultActions accept(String username, String code) throws Exception {
        return anonymousMvc.perform(post("/api/v1/invitations/accept")
                .header("Remote-User", username)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"%s\"}".formatted(code)));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }
}
