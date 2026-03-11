package com.microservicios.pagos.controller;

import com.microservicios.pagos.model.Pago;
import com.microservicios.pagos.repository.PagoRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@RestController
@RequestMapping("/pagos")
public class PagosController {

    private static final Logger logger = LoggerFactory.getLogger(PagosController.class);

    @Autowired
    private PagoRepository repository;

    @GetMapping
    public List<Pago> getPagos() {
        logger.info("Obteniendo todos los pagos");
        return repository.findAll();
    }

    @PostMapping("/procesar")
    public Pago procesarPago(@RequestBody Pago pago) {
        logger.info("Procesando pago para la orden: " + pago.getOrdenId());
        pago.setStatus("PROCESADO");
        return repository.save(pago);
    }

    @GetMapping("/{id}")
    public Pago getPago(@PathVariable String id) {
        logger.info("Obteniendo pago con id: " + id);
        return repository.findById(id).orElse(null);
    }

    @GetMapping("/orden/{id}")
    public Pago getPagoPorOrden(@PathVariable String id) {
        logger.info("Obteniendo pago para la orden con id: " + id);
        return repository.findByOrdenId(id).orElse(null);
    }

    @PutMapping("/{id}/reembolso")
    public Pago procesarReembolso(@PathVariable String id) {
        logger.info("Procesando reembolso para el pago con id: " + id);
        return repository.findById(id).map(p -> {
            p.setStatus("REEMBOLSADO");
            return repository.save(p);
        }).orElse(null);
    }
}
