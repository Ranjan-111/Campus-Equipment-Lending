package edu.sst.campusequipmentlending;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.campusequipmentlending.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:lab02;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class CampusEquipmentLendingApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EquipmentItemRepository items;
    @Autowired LendingDeskProfileRepository profiles;

    @BeforeEach
    void reset() {
        items.deleteAll();
        profiles.deleteAll();
    }

    private static final String PROFILE = """
            {"name":"Media Lab Lending Desk","email":"media-desk@example.test",
             "summary":"Camera and audio equipment","tags":["media"]}
            """;

    private JsonNode send(MockHttpServletRequestBuilder request, String body, int status) throws Exception {
        if (body != null) request.contentType(APPLICATION_JSON).content(body);
        MvcResult result = mvc.perform(request).andExpect(status().is(status)).andReturn();
        String response = result.getResponse().getContentAsString();
        return response.isBlank() ? json.nullNode() : json.readTree(response);
    }

    private long profile() throws Exception {
        return send(post("/api/profiles"), PROFILE, 201).get("id").asLong();
    }

    private String item(long owner) {
        return """
                {"name":"Camera CAM-014","description":"Mirrorless camera kit with battery and bag",
                 "tags":["camera"],"ownerId":%d}
                """.formatted(owner);
    }

    @Test void emptyListsAndNoMatchesAreArrays() throws Exception {
        for (String resource : new String[]{"profiles", "listings"}) {
            assertThat(send(get("/api/" + resource), null, 200).isArray()).isTrue();
            assertThat(send(get("/api/" + resource), null, 200).size()).isZero();
            assertThat(send(get("/api/" + resource + "/search?tag=unknown"), null, 200).size()).isZero();
        }
    }

    @Test void profileCrudUsesDtosAndPreservesIds() throws Exception {
        long id = profile();
        String path = "/api/profiles/" + id;
        mvc.perform(get(path)).andExpect(jsonPath("$.name").value("Media Lab Lending Desk"))
                .andExpect(jsonPath("$.email").value("media-desk@example.test"))
                .andExpect(jsonPath("$.tags[0]").value("media"))
                .andExpect(jsonPath("$.listings").doesNotExist());
        assertThat(send(get("/api/profiles"), null, 200).size()).isEqualTo(1);
        JsonNode replaced = send(put(path), """
                {"name":"Engineering Desk","email":"engineering@example.test",
                 "summary":"Toolkits","tags":["Tools"]}
                """, 200);
        assertThat(replaced.get("id").asLong()).isEqualTo(id);
        JsonNode patched = send(patch(path), "{\"name\":\"New desk name\"}", 200);
        assertThat(patched.get("name").asText()).isEqualTo("New desk name");
        assertThat(patched.get("email")).isEqualTo(replaced.get("email"));
        assertThat(patched.get("summary")).isEqualTo(replaced.get("summary"));
        assertThat(patched.get("tags")).isEqualTo(replaced.get("tags"));
    }

    @Test void equipmentCrudUsesDtosAndCanReassignOwner() throws Exception {
        long owner = profile();
        long id = send(post("/api/listings"), item(owner), 201).get("id").asLong();
        String path = "/api/listings/" + id;
        mvc.perform(get(path)).andExpect(jsonPath("$.ownerId").value(owner))
                .andExpect(jsonPath("$.owner").doesNotExist());
        assertThat(send(get("/api/listings"), null, 200).size()).isEqualTo(1);
        JsonNode replaced = send(put(path), item(owner).replace("CAM-014", "CAM-015"), 200);
        assertThat(replaced.get("id").asLong()).isEqualTo(id);
        JsonNode patched = send(patch(path), "{\"description\":\"Updated kit\"}", 200);
        assertThat(patched.get("description").asText()).isEqualTo("Updated kit");
        assertThat(patched.get("name")).isEqualTo(replaced.get("name"));
        assertThat(patched.get("tags")).isEqualTo(replaced.get("tags"));
        assertThat(patched.get("ownerId")).isEqualTo(replaced.get("ownerId"));
        long other = send(post("/api/profiles"), PROFILE.replace("media-desk@", "other@"), 201).get("id").asLong();
        send(patch(path), "{\"ownerId\":" + other + "}", 200);
        assertThat(send(get("/api/listings/by-owner/" + owner), null, 200).size()).isZero();
        assertThat(send(get("/api/listings/by-owner/" + other), null, 200).size()).isEqualTo(1);
    }

    @Test void searchesMatchCompleteTagsIgnoringCaseAndDeduplicate() throws Exception {
        long owner = send(post("/api/profiles"), PROFILE.replace("[\"media\"]", "[\"Media\",\"MEDIA\"]"), 201).get("id").asLong();
        send(post("/api/listings"), item(owner).replace("[\"camera\"]", "[\"Camera\",\"CAMERA\"]"), 201);
        assertThat(send(get("/api/profiles/search?tag=mEdIa"), null, 200).size()).isEqualTo(1);
        assertThat(send(get("/api/listings/search?tag=cAmErA"), null, 200).size()).isEqualTo(1);
        assertThat(send(get("/api/profiles/search?tag=med"), null, 200).size()).isZero();
        assertThat(send(get("/api/listings/search?tag=cam"), null, 200).size()).isZero();
        assertThat(send(get("/api/listings/by-owner/" + owner), null, 200).size()).isEqualTo(1);
    }

    @Test void duplicateEmailIsCaseInsensitiveOnCreatePutAndPatch() throws Exception {
        long id = profile();
        send(post("/api/profiles"), PROFILE.replace("media-desk@", "MEDIA-DESK@"), 409);
        long second = send(post("/api/profiles"), PROFILE.replace("media-desk@", "second@"), 201).get("id").asLong();
        send(put("/api/profiles/" + second), PROFILE, 409);
        send(patch("/api/profiles/" + second), "{\"email\":\"MEDIA-DESK@example.test\"}", 409);
        send(put("/api/profiles/" + id), PROFILE, 200);
        assertThat(send(get("/api/profiles/" + second), null, 200).get("email").asText()).isEqualTo("second@example.test");
    }

    @Test void missingRecordsAndOwnersReturn404() throws Exception {
        for (String resource : new String[]{"profiles", "listings"}) {
            send(get("/api/" + resource + "/99999"), null, 404);
            send(patch("/api/" + resource + "/99999"), "{}", 404);
            send(put("/api/" + resource + "/99999"), resource.equals("profiles") ? PROFILE : item(99999), 404);
        }
        send(get("/api/listings/by-owner/99999"), null, 404);
        send(post("/api/listings"), item(99999), 404);
        long owner = profile();
        assertThat(send(get("/api/listings/by-owner/" + owner), null, 200).size()).isZero();
        long id = send(post("/api/listings"), item(owner), 201).get("id").asLong();
        send(patch("/api/listings/" + id), "{\"ownerId\":99999}", 404);
        send(put("/api/listings/" + id), item(99999), 404);
        assertThat(send(get("/api/listings/" + id), null, 200).get("ownerId").asLong()).isEqualTo(owner);
    }

    @Test void nullPatchAndEmptyPatchPreserveState() throws Exception {
        long owner = profile();
        long id = send(post("/api/listings"), item(owner), 201).get("id").asLong();
        for (String path : new String[]{"/api/profiles/" + owner, "/api/listings/" + id}) {
            JsonNode before = send(get(path), null, 200);
            assertThat(send(patch(path), "{}", 200)).isEqualTo(before);
            String nulls = path.contains("profiles")
                    ? "{\"name\":null,\"email\":null,\"summary\":null,\"tags\":null}"
                    : "{\"name\":null,\"description\":null,\"tags\":null,\"ownerId\":null}";
            assertThat(send(patch(path), nulls, 200)).isEqualTo(before);
        }
    }

    @Test void invalidFieldsAndPartialPutsReturn400() throws Exception {
        long owner = profile();
        long id = send(post("/api/listings"), item(owner), 201).get("id").asLong();
        for (String resource : new String[]{"profiles", "listings"}) {
            String path = "/api/" + resource;
            long recordId = resource.equals("profiles") ? owner : id;
            send(post(path), "{}", 400);
            send(put(path + "/" + recordId), "{\"name\":\"Only name\"}", 400);
            for (String body : new String[]{"{\"name\":\" \"}", "{\"tags\":[]}", "{\"tags\":[\" \" ]}", "{\"tags\":[null]}", "{\"unknown\":1}", "{\"id\":42}"}) {
                send(patch(path + "/" + recordId), body, 400);
            }
            send(get(path + "/search").param("tag", " "), null, 400);
            send(get(path + "/search"), null, 400);
            send(get(path + "/0"), null, 400);
            send(get(path + "/bad-id"), null, 400);
        }
        send(patch("/api/profiles/" + owner), "{\"email\":\"bad-email\"}", 400);
        send(patch("/api/listings/" + id), "{\"ownerId\":0}", 400);
        send(get("/api/listings/by-owner/0"), null, 400);
    }

    @Test void creationProvidesLocationHeaders() throws Exception {
        mvc.perform(post("/api/profiles").contentType(APPLICATION_JSON).content(PROFILE))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"));
        long owner = profiles.findAll().get(0).getId();
        mvc.perform(post("/api/listings").contentType(APPLICATION_JSON).content(item(owner)))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"));
    }
}
