package ba.unze.sigurna_razmjena.repository;

import ba.unze.sigurna_razmjena.model.PrimljeniDokument;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrimljeniDokumentRepository extends JpaRepository<PrimljeniDokument, Long> {
    boolean existsByFileKey(String fileKey);
    List<PrimljeniDokument> findAllByOrderByVrijemePrijemaDesc();
}
