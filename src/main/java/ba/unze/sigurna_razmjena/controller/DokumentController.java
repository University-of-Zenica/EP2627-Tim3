package ba.unze.sigurna_razmjena.controller;

import ba.unze.sigurna_razmjena.dto.DokumentForm;
import ba.unze.sigurna_razmjena.dto.StavkaForm;
import ba.unze.sigurna_razmjena.model.Dokument;
import ba.unze.sigurna_razmjena.model.Partner;
import ba.unze.sigurna_razmjena.model.TipDokumenta;
import ba.unze.sigurna_razmjena.repository.PartnerRepository;
import ba.unze.sigurna_razmjena.service.DokumentService;
import ba.unze.sigurna_razmjena.service.XmlValidacijaException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/dokumenti")
public class DokumentController {

    private final DokumentService dokumentService;
    private final PartnerRepository partnerRepository;

    public DokumentController(DokumentService dokumentService, PartnerRepository partnerRepository) {
        this.dokumentService = dokumentService;
        this.partnerRepository = partnerRepository;
    }

    @GetMapping
    public String lista(Model model) {
        model.addAttribute("dokumenti", dokumentService.sviDokumenti());
        return "dokumenti";
    }

    @GetMapping("/novi")
    public String prikaziFormu(Model model) {
        List<Partner> partneri = partnerRepository.findAll();
        DokumentForm form = new DokumentForm();
        form.getStavke().add(new StavkaForm());

        partneri.stream().filter(Partner::isJeLokalni).findFirst()
                .ifPresent(p -> form.setPosiljalacId(p.getId()));
        partneri.stream().filter(p -> !p.isJeLokalni()).findFirst()
                .ifPresent(p -> form.setPrimalacId(p.getId()));

        model.addAttribute("dokumentForm", form);
        popuniReferentnePodatke(model, partneri);
        return "dokument-forma";
    }

    @PostMapping("/novi")
    public String kreiraj(@Valid @ModelAttribute("dokumentForm") DokumentForm form,
                          BindingResult bindingResult,
                          Model model,
                          RedirectAttributes redirectAttributes) {

        if (form.getValuta() != null) {
            form.setValuta(form.getValuta().trim().toUpperCase());
        }

        if (form.getPosiljalacId() != null && form.getPosiljalacId().equals(form.getPrimalacId())) {
            bindingResult.rejectValue("primalacId", "isti.partner",
                    "Primalac mora biti različit od pošiljaoca.");
        }

        if (!bindingResult.hasFieldErrors("brojDokumenta")
                && dokumentService.postojiBrojDokumenta(form.getBrojDokumenta())) {
            bindingResult.rejectValue("brojDokumenta", "duplikat.broj",
                    "Dokument s ovim brojem već postoji.");
        }

        if (bindingResult.hasErrors()) {
            if (form.getStavke() == null || form.getStavke().isEmpty()) {
                form.setStavke(new java.util.ArrayList<>(List.of(new StavkaForm())));
            }
            popuniReferentnePodatke(model, partnerRepository.findAll());
            return "dokument-forma";
        }

        try {
            Dokument sacuvani = dokumentService.kreirajDokument(form);
            redirectAttributes.addFlashAttribute("porukaUspjeha",
                    "Dokument " + sacuvani.getBrojDokumenta()
                            + " je uspješno kreiran i prošao je XSD validaciju.");
            return "redirect:/dokumenti/" + sacuvani.getId();
        } catch (XmlValidacijaException | IllegalArgumentException ex) {
            bindingResult.reject("greska.kreiranja", ex.getMessage());
            popuniReferentnePodatke(model, partnerRepository.findAll());
            return "dokument-forma";
        }
    }

    @GetMapping("/{id}")
    public String detalj(@PathVariable Long id, Model model) {
        Dokument dokument = dokumentService.nadjiPoId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dokument nije pronađen."));
        model.addAttribute("dokument", dokument);
        model.addAttribute("statusnaHistorija", dokumentService.historijaStatusa(id));
        return "dokument-detalj";
    }

    @GetMapping(value = "/{id}/xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> preuzmiXml(@PathVariable Long id) {
        Dokument dokument = dokumentService.nadjiPoId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dokument nije pronađen."));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .body(dokument.getXmlSadrzaj());
    }

    @GetMapping(value = "/{id}/xml/preuzmi", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> preuzmiXmlDatoteku(@PathVariable Long id) {
        Dokument dokument = dokumentService.nadjiPoId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dokument nije pronađen."));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_XML)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("dokument-" + id + ".xml").build().toString())
                .body(dokument.getXmlSadrzaj());
    }

    private void popuniReferentnePodatke(Model model, List<Partner> partneri) {
        model.addAttribute("partneri", partneri);
        model.addAttribute("tipovi", TipDokumenta.values());
    }
}
