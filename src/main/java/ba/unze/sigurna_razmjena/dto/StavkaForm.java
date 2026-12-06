package ba.unze.sigurna_razmjena.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class StavkaForm {

    @NotBlank(message = "Naziv stavke je obavezan.")
    @Size(max = 255, message = "Naziv stavke može imati najviše 255 znakova.")
    private String naziv;

    @NotNull(message = "Količina je obavezna.")
    @Min(value = 1, message = "Količina mora biti najmanje 1.")
    private Integer kolicina = 1;

    @NotNull(message = "Jedinična cijena je obavezna.")
    @DecimalMin(value = "0.01", message = "Jedinična cijena mora biti veća od 0.")
    @Digits(integer = 10, fraction = 2, message = "Cijena može imati najviše 2 decimale.")
    private BigDecimal jedinicnaCijena;

    public StavkaForm() {
    }

    public StavkaForm(String naziv, Integer kolicina, BigDecimal jedinicnaCijena) {
        this.naziv = naziv;
        this.kolicina = kolicina;
        this.jedinicnaCijena = jedinicnaCijena;
    }

    public String getNaziv() { return naziv; }
    public void setNaziv(String naziv) { this.naziv = naziv; }

    public Integer getKolicina() { return kolicina; }
    public void setKolicina(Integer kolicina) { this.kolicina = kolicina; }

    public BigDecimal getJedinicnaCijena() { return jedinicnaCijena; }
    public void setJedinicnaCijena(BigDecimal jedinicnaCijena) { this.jedinicnaCijena = jedinicnaCijena; }
}