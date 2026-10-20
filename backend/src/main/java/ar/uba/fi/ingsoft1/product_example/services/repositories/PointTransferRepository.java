package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.transfer.PointTransfer;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointTransferRepository extends JpaRepository<PointTransfer, Long> {
    List<PointTransfer> findByGroupIdOrderByCreatedAtDesc(Long groupId);
}
