package ba.unze.sigurna_razmjena.repository;

import ba.unze.sigurna_razmjena.model.Dokument;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DokumentRepository extends JpaRepository<Dokument, Long> {
    boolean existsByBrojDokumenta(String brojDokumenta);
    List<Dokument> findAllByOrderByVrijemeKreiranjaDesc();
}
