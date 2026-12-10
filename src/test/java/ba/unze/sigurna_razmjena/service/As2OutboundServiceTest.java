package ba.unze.sigurna_razmjena.service;

import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.repository.DokumentRepository;
import ba.unze.sigurna_razmjena.repository.RazmjenaRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class As2OutboundServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void posalji_piseOdabraniXmlUTempOutboxIPostavljaStatusPoslano() throws Exception {
        DokumentRepository dokumentRepository = mock(DokumentRepository.class);
        RazmjenaRepository razmjenaRepository = mock(RazmjenaRepository.class);
        Dokument dokument = new Dokument();
        dokument.setId(57L);
        dokument.setXmlSadrzaj("<Dokument><BrojDokumenta>TEST-57</BrojDokumenta></Dokument>");
        dokument.setStatus(StatusRazmjene.KREIRANO);
        when(dokumentRepository.findById(57L)).thenReturn(Optional.of(dokument));
        when(razmjenaRepository.existsByStatus(StatusRazmjene.POSLANO)).thenReturn(false);
        when(razmjenaRepository.countByDokument_Id(57L)).thenReturn(0L);
        when(razmjenaRepository.save(any(Razmjena.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        As2OutboundService service = new As2OutboundService(
                dokumentRepository, razmjenaRepository, tempDir.toString());

        Razmjena razmjena = service.posalji(57L);

        Path poslaniXml = tempDir.resolve("PartnerA-PartnerB-57-1.xml");
        assertTrue(Files.exists(poslaniXml));
        assertEquals(dokument.getXmlSadrzaj(), Files.readString(poslaniXml));
        assertFalse(Files.exists(tempDir.resolve("PartnerA-PartnerB-57-1.xml.part")));
        assertEquals(StatusRazmjene.POSLANO, dokument.getStatus());
        assertEquals("57-1", razmjena.getTrackingId());
    }
}
