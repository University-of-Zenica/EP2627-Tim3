package ba.unze.sigurna_razmjena.controller;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.repository.DokumentRepository;
import ba.unze.sigurna_razmjena.repository.RazmjenaRepository;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:filter-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.task.scheduling.enabled=false"
})
@Transactional
class RazmjenaControllerTest {
    @Autowired WebApplicationContext context;
    @Autowired DokumentRepository dokumenti;
    @Autowired RazmjenaRepository razmjene;

    @Test
    void pregledFiltriraPoStatusuPartneruTipuIDatumu() throws Exception {
        Dokument dokument = dokumenti.findAll().getFirst();
        razmjene.save(new Razmjena("filter-1", dokument, StatusRazmjene.GRESKA, 1,
                LocalDateTime.of(2026, 12, 3, 10, 0)));
        razmjene.save(new Razmjena("filter-2", dokument, StatusRazmjene.GRESKA, 2,
                LocalDateTime.of(2026, 12, 4, 10, 0)));
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mvc.perform(get("/razmjene")
                        .param("status", "GRESKA")
                        .param("tip", dokument.getTip().name())
                        .param("partner", dokument.getPosiljalac().getAs2Id())
                        .param("od", "2026-12-03")
                        .param("do", "2026-12-03"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("razmjene", hasSize(1)))
                .andExpect(model().attribute("statistika", hasEntry(StatusRazmjene.GRESKA, 2L)));
    }
}
