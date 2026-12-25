package ba.unze.sigurna_razmjena.dto;

import ba.unze.sigurna_razmjena.model.TipDokumenta;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;

public class DokumentForm {

    @NotNull(message = "Tip dokumenta je obavezan.")
    private TipDokumenta tip = TipDokumenta.NARUDZBA;

    @NotBlank(message = "Broj dokumenta je obavezan.")
    @Size(max = 50, message = "Broj dokumenta može imati najviše 50 znakova.")
    @Pattern(regexp = "^[A-Za-z0-9 ._/-]+$",
            message = "Broj dokumenta smije sadržavati samo slova, brojeve, razmak, tačku, crticu, kosu crtu i donju crtu.")
    private String brojDokumenta;

    @NotNull(message = "Datum dokumenta je obavezan.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate datumDokumenta = LocalDate.now();

    @NotNull(message = "Pošiljalac je obavezan.")
    private Long posiljalacId;

    @NotNull(message = "Primalac je obavezan.")
    private Long primalacId;

    @NotBlank(message = "Valuta je obavezna.")
    @Pattern(regexp = "^[A-Z]{3}$", message = "Valuta mora imati tačno 3 velika slova (npr. BAM, EUR).")
    private String valuta = "BAM";

    @NotEmpty(message = "Dokument mora imati najmanje jednu stavku.")
    @Valid
    private List<StavkaForm> stavke = new ArrayList<>();

    public TipDokumenta getTip() { return tip; }
    public void setTip(TipDokumenta tip) { this.tip = tip; }

    public String getBrojDokumenta() { return brojDokumenta; }
    public void setBrojDokumenta(String brojDokumenta) { this.brojDokumenta = brojDokumenta; }

    public LocalDate getDatumDokumenta() { return datumDokumenta; }
    public void setDatumDokumenta(LocalDate datumDokumenta) { this.datumDokumenta = datumDokumenta; }

    public Long getPosiljalacId() { return posiljalacId; }
    public void setPosiljalacId(Long posiljalacId) { this.posiljalacId = posiljalacId; }

    public Long getPrimalacId() { return primalacId; }
    public void setPrimalacId(Long primalacId) { this.primalacId = primalacId; }

    public String getValuta() { return valuta; }
    public void setValuta(String valuta) { this.valuta = valuta; }

    public List<StavkaForm> getStavke() { return stavke; }
    public void setStavke(List<StavkaForm> stavke) { this.stavke = stavke; }
}