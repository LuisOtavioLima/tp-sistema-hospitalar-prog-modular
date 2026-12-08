package br.pucminas.sistema_hospitalar.controller;

import br.pucminas.sistema_hospitalar.dto.IndicadoresResponse;
import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import br.pucminas.sistema_hospitalar.service.IndicadoresService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/indicadores")
@CrossOrigin(origins = {"http://localhost:5500", "http://127.0.0.1:5500", "http://localhost:5501", "http://127.0.0.1:5501"})
public class IndicadoresController {
    private final IndicadoresService service;

    public IndicadoresController(IndicadoresService service) { this.service = service; }

    @GetMapping
    public ResponseEntity<IndicadoresResponse> consultar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new RegraNegocioException("A data final do período não pode ser anterior à data inicial");
        }
        return ResponseEntity.ok(service.calcular(inicio, fim));
    }
}
