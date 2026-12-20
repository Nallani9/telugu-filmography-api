package com.nallani.teluguheros;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nallani.teluguheros.repository.AAFilmRepository;
import com.nallani.teluguheros.repository.NTRFilmRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:films;MODE=PostgreSQL",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@Transactional
class TeluguHerosApplicationTests {
    @TempDir static Path folder;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired AAFilmRepository aa;
    @Autowired NTRFilmRepository ntr;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("filmography.import-dir", folder::toString);
    }

    private ResultActions save(Path path, String hero) throws Exception {
        return mvc.perform(post("/save").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsBytes(Map.of("filePath", path.toString(), "hero", hero))));
    }

    @Test
    void eachImportHasItsOwnOutputAndKeepsBlankRoles() throws Exception {
        Path first = Files.writeString(folder.resolve("One.txt"), "2004\tArya\tArya\n2005\tBunny\t\tNotes\n");
        Path second = Files.writeString(folder.resolve("Two.txt"), "2002\tAadi\tAadi Keshava Reddy\n");
        save(first, "AlluArjun").andExpect(status().isOk());
        save(second, "jrntr").andExpect(status().isOk());
        assertThat(aa.count()).isEqualTo(2);
        assertThat(ntr.count()).isOne();
        assertThat(Files.readAllLines(folder.resolve("TwoObject.txt"))).hasSize(1);
        assertThat(aa.findAll()).extracting("roleName").containsExactlyInAnyOrder("ARYA", null);
    }

    @Test
    void badInputsDoNotReportSuccessfulImports() throws Exception {
        save(folder.resolve("missing.txt"), "mahesh").andExpect(status().isNotFound());
        Path input = Files.writeString(folder.resolve("Bad.txt"), "2000\tTitle\n");
        save(input, "unknown").andExpect(status().isBadRequest());
        assertThat(folder.resolve("BadObject.txt")).doesNotExist();
    }

    @Test
    void missingMovieReturnsNotFound() throws Exception {
        mvc.perform(post("/aaupdate").contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":42,\"critic\":\"good\"}")).andExpect(status().isNotFound());
    }
}
