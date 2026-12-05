package ba.unze.sigurna_razmjena.controller;

import ba.unze.sigurna_razmjena.repository.PrimljeniDokumentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class PrimljeniDokumentController {
    private final PrimljeniDokumentRepository repository;

    public PrimljeniDokumentController(PrimljeniDokumentRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/primljeno")
    public String lista(Model model) {
        model.addAttribute("dokumenti", repository.findAllByOrderByVrijemePrijemaDesc());
        return "primljeno";
    }

    @GetMapping("/primljeno/{id}")
    public String detalj(@PathVariable Long id, Model model) {
        var dokument = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("dokument", dokument);
        return "primljeno-detalj";
    }
}
