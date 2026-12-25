package ba.unze.sigurna_razmjena.dto;

import ba.unze.sigurna_razmjena.model.TipDokumenta;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DokumentFormValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void validnaFormaNemaGresaka() {
        DokumentForm form = kreirajValidnuFormu();
        Set<ConstraintViolation<DokumentForm>> greske = validator.validate(form);
        assertTrue(greske.isEmpty());
    }

    @Test
    void odbijaPraznaObaveznaPoljaIBezStavki() {
        DokumentForm form = new DokumentForm();
        form.setTip(null);
        form.setBrojDokumenta("   ");
        form.setDatumDokumenta(null);
        form.setPosiljalacId(null);
        form.setPrimalacId(null);
        form.setValuta("bm");
        form.setStavke(List.of());

        Set<ConstraintViolation<DokumentForm>> greske = validator.validate(form);
        assertTrue(greske.size() >= 6);
    }

    @Test
    void odbijaNeispravnuKolicinuICijenuStavke() {
        DokumentForm form = kreirajValidnuFormu();
        form.setStavke(List.of(new StavkaForm("Papir", 0, new BigDecimal("-5.00"))));

        Set<ConstraintViolation<DokumentForm>> greske = validator.validate(form);
        assertEquals(2, greske.size());
    }

    @Test
    void odbijaNedozvoljeneZnakoveUBrojuDokumenta() {
        DokumentForm form = kreirajValidnuFormu();
        form.setBrojDokumenta("NAR<2026>#01");

        Set<ConstraintViolation<DokumentForm>> greske = validator.validate(form);
        assertFalse(greske.isEmpty());
    }

    @Test
    void odbijaPrevelikuKolicinuICijenu() {
        DokumentForm form = kreirajValidnuFormu();
        form.setStavke(List.of(new StavkaForm("Server", 1_000_001, new BigDecimal("100000000.00"))));

        Set<ConstraintViolation<DokumentForm>> greske = validator.validate(form);
        assertTrue(greske.size() >= 2);
    }

    private DokumentForm kreirajValidnuFormu() {
        DokumentForm form = new DokumentForm();
        form.setTip(TipDokumenta.NARUDZBA);
        form.setBrojDokumenta("NAR-2026-2001");
        form.setDatumDokumenta(LocalDate.of(2026, 12, 6));
        form.setPosiljalacId(1L);
        form.setPrimalacId(2L);
        form.setValuta("BAM");
        form.setStavke(List.of(new StavkaForm("Papir A4", 3, new BigDecimal("10.00"))));
        return form;
    }
}