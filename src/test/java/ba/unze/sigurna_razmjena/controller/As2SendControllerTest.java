package ba.unze.sigurna_razmjena.controller;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.service.As2OutboundService;
import ba.unze.sigurna_razmjena.service.XmlValidacijaException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class As2SendControllerTest {

    @Test
    void posalji_predajeIzabraniDokumentUOpenAs2() throws Exception {
        As2OutboundService outboundService = mock(As2OutboundService.class);
        As2SendController controller = new As2SendController(outboundService);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        LocalDateTime vrijemeSlanja = LocalDateTime.of(2026, 12, 10, 10, 15, 30);
        Razmjena razmjena = new Razmjena("42-1", new Dokument(), StatusRazmjene.POSLANO, 1, vrijemeSlanja);
        when(outboundService.posalji(42L)).thenReturn(razmjena);

        mockMvc.perform(post("/api/dokumenti/42/posalji"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.trackingId").value("42-1"))
                .andExpect(jsonPath("$.status").value("POSLANO"))
                .andExpect(jsonPath("$.vrijemeSlanja").value(vrijemeSlanja.toString()));

        verify(outboundService).posalji(42L);
    }

    @Test
    void posalji_vraca400KadaPonovnaValidacijaNeProdje() throws Exception {
        As2OutboundService outboundService = mock(As2OutboundService.class);
        As2SendController controller = new As2SendController(outboundService);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        when(outboundService.posalji(99L))
                .thenThrow(new XmlValidacijaException("XML nije validan.", List.of("Greška u XSD-u")));

        mockMvc.perform(post("/api/dokumenti/99/posalji"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void posalji_vraca409KadaJeDokumentVecUObradi() throws Exception {
        As2OutboundService outboundService = mock(As2OutboundService.class);
        As2SendController controller = new As2SendController(outboundService);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        when(outboundService.posalji(42L))
                .thenThrow(new IllegalStateException("Dokument je već poslan."));

        mockMvc.perform(post("/api/dokumenti/42/posalji"))
                .andExpect(status().isConflict());
    }
}