package com.microservicios.pagos.repository;

import com.microservicios.pagos.model.Pago;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

public interface PagoRepository extends MongoRepository<Pago, String> {
    Optional<Pago> findByOrdenId(String ordenId);
}
