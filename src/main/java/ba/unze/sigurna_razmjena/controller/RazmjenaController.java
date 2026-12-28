package ba.unze.sigurna_razmjena.controller;

import ba.unze.sigurna_razmjena.model.Razmjena;
import ba.unze.sigurna_razmjena.model.StatusRazmjene;
import ba.unze.sigurna_razmjena.model.TipDokumenta;
import ba.unze.sigurna_razmjena.repository.RazmjenaRepository;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class RazmjenaController {
    private final RazmjenaRepository repository;

    public RazmjenaController(RazmjenaRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/razmjene")
    public String lista(@RequestParam(required = false) StatusRazmjene status,
                        @RequestParam(required = false) TipDokumenta tip,
                        @RequestParam(required = false) String partner,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate od,
                        @RequestParam(name = "do", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate doDatuma,
                        Model model) {
        pripremiPodatke(status, tip, partner, od, doDatuma, model);
        return "razmjene";
    }

    @GetMapping("/razmjene/tabela")
    public String osvjeziTabelu(@RequestParam(required = false) StatusRazmjene status,
                                @RequestParam(required = false) TipDokumenta tip,
                                @RequestParam(required = false) String partner,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate od,
                                @RequestParam(name = "do", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate doDatuma,
                                Model model) {
        pripremiPodatke(status, tip, partner, od, doDatuma, model);
        return "razmjene :: tabela";
    }

    private void pripremiPodatke(StatusRazmjene status, TipDokumenta tip, String partner,
                                 LocalDate od, LocalDate doDatuma, Model model) {
        boolean neispravanPeriod = od != null && doDatuma != null && od.isAfter(doDatuma);
        List<Razmjena> razmjene = neispravanPeriod ? List.of() : repository.pretrazi(status, tip,
                partner == null || partner.isBlank() ? null : partner.trim(),
                od == null ? null : od.atStartOfDay(),
                doDatuma == null ? null : doDatuma.plusDays(1).atStartOfDay());
        Map<StatusRazmjene, Long> statistika = new EnumMap<>(StatusRazmjene.class);
        for (StatusRazmjene s : StatusRazmjene.values()) statistika.put(s, 0L);
        repository.brojPoStatusu().forEach(red -> statistika.put((StatusRazmjene) red[0], (Long) red[1]));
        if (neispravanPeriod) model.addAttribute("greskaFiltera", "Datum od mora biti prije ili jednak datumu do.");
        model.addAttribute("razmjene", razmjene);
        model.addAttribute("statistika", statistika);
        model.addAttribute("statusi", StatusRazmjene.values());
        model.addAttribute("tipovi", TipDokumenta.values());
        model.addAttribute("status", status);
        model.addAttribute("tip", tip);
        model.addAttribute("partner", partner);
        model.addAttribute("od", od);
        model.addAttribute("doDatuma", doDatuma);
    }
}
