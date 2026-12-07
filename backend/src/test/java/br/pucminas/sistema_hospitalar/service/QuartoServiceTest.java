package br.pucminas.sistema_hospitalar.service;

import br.pucminas.sistema_hospitalar.dto.QuartoRequest;
import br.pucminas.sistema_hospitalar.exception.RegraNegocioException;
import br.pucminas.sistema_hospitalar.model.Quarto;
import br.pucminas.sistema_hospitalar.model.TipoQuarto;
import br.pucminas.sistema_hospitalar.repository.QuartoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Testa os filtros com Predicate e a ordenação dos quartos, sem subir o Spring
class QuartoServiceTest {

    private QuartoService service;

    @BeforeEach
    void preparar() {
        service = new QuartoService(new QuartoRepository());
        // cadastrados fora de ordem de propósito, para testar a ordenação
        service.criar(new QuartoRequest(201, 2, 2, TipoQuarto.UTI));
        service.criar(new QuartoRequest(102, 1, 1, TipoQuarto.APARTAMENTO));
        service.criar(new QuartoRequest(101, 1, 3, TipoQuarto.ENFERMARIA));
    }

    private List<Integer> numeros(List<Quarto> quartos) {
        return quartos.stream().map(Quarto::getNumeroIdentificacao).toList();
    }

    @Test
    void semFiltroListaTodosOrdenadosPorAndarENumero() {
        assertEquals(List.of(101, 102, 201), numeros(service.listar(null, null, null)));
    }

    @Test
    void filtraPorDisponibilidade() {
        Quarto quarto102 = service.listar(null, null, TipoQuarto.APARTAMENTO).get(0);
        quarto102.adicionarPaciente(); // capacidade 1: agora está lotado

        assertEquals(List.of(101, 201), numeros(service.listar(true, null, null)));
        assertEquals(List.of(102), numeros(service.listar(false, null, null)));
    }

    @Test
    void filtrosSeSomam() {
        assertEquals(List.of(101, 102), numeros(service.listar(true, 1, null)));
        assertEquals(List.of(101), numeros(service.listar(true, 1, TipoQuarto.ENFERMARIA)));
        assertTrue(service.listar(null, 3, null).isEmpty());
    }

    @Test
    void naoAceitaNumeroDeQuartoRepetido() {
        assertThrows(RegraNegocioException.class,
                () -> service.criar(new QuartoRequest(101, 3, 1, TipoQuarto.UTI)));
        assertEquals(3, service.listarTodos().size());
    }

    @Test
    void naoRemoveQuartoComPacienteInternado() {
        Quarto quarto = service.listar(null, null, TipoQuarto.UTI).get(0);
        quarto.adicionarPaciente();

        assertThrows(RegraNegocioException.class, () -> service.remover(quarto.getId()));
    }
}
