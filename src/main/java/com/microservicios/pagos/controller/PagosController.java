package com.microservicios.pagos.controller;

import com.microservicios.pagos.model.Pago;
import com.microservicios.pagos.repository.PagoRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;

@RestController
@RequestMapping("/pagos")
public class PagosController {

    private static final Logger logger = LoggerFactory.getLogger(PagosController.class);

    @Autowired private PagoRepository repository;
    @Autowired private KafkaTemplate<String, String> kafkaTemplate;

    private final ObjectMapper mapper = new ObjectMapper();

    @GetMapping
    public List<Pago> getPagos() { return repository.findAll(); }

    @GetMapping("/{id}")
    public Pago getPago(@PathVariable String id) {
        return repository.findById(id).orElse(null);
    }

    @GetMapping("/orden/{id}")
    public Pago getPagoPorOrden(@PathVariable String id) {
        return repository.findByOrdenId(id).orElse(null);
    }

    /**
     * POST /pagos → Crear pago → publica en payment_received_events (Paso 1)
     * Si falla → publica en payments_retry_jobs (flujo anterior)
     */
    @PostMapping("/procesar")
    public Pago procesarPago(@RequestBody Pago pago) {
        logger.info("Procesando pago para la orden: " + pago.getOrdenId());
        try {
            if ("FAIL".equals(pago.getStatus())) {
                throw new RuntimeException("Error simulado en pago");
            }
            pago.setStatus("PROCESADO");
            Pago saved = repository.save(pago);

            // ✅ Publicar en payment_received_events (Paso 1 del flujo de pagos)
            try {
                String payload = mapper.writeValueAsString(saved);
                kafkaTemplate.send("payment_received_events", payload);
                logger.info("Publicado en payment_received_events para ordenId=" + saved.getOrdenId());
            } catch (Exception ex) {
                logger.error("Error publicando en payment_received_events: " + ex.getMessage());
            }

            return saved;
        } catch (Exception e) {
            logger.error("Fallo al procesar pago. Enviando a payments_retry_jobs", e);
            try {
                String payload = mapper.writeValueAsString(pago);
                kafkaTemplate.send("payments_retry_jobs", payload);
            } catch (Exception ex) {
                logger.error("Fallo al enviar a Kafka", ex);
            }
            throw new RuntimeException("Error al procesar pago, encolado para reintento.");
        }
    }

    @PutMapping("/{id}/reembolso")
    public Pago procesarReembolso(@PathVariable String id) {
        return repository.findById(id).map(p -> {
            p.setStatus("REEMBOLSADO");
            return repository.save(p);
        }).orElse(null);
    }
}
