package br.pucminas.sistema_hospitalar.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // 1. Tratamento para os erros de validação (@Valid do CPF, Email, NotBlank, etc.)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> tratarErrosValidacao(MethodArgumentNotValidException ex) {
        Map<String, String> erros = new HashMap<>();
        
        // Pega todos os campos que falharam e as respetivas mensagens definidas na classe Paciente
        for (FieldError erro : ex.getBindingResult().getFieldErrors()) {
            erros.put(erro.getField(), erro.getDefaultMessage());
        }
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(erros); // Retorna 400
    }

    // 2. Tratamento para as regras de negócio violadas exigidas no roteiro
    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<String> tratarRegraNegocio(RegraNegocioException ex) {
        // Retorna 400 (Bad Request) com a mensagem clara, conforme o roteiro
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ex.getMessage()); 
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<String> tratarNaoEncontrado(RecursoNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<String> tratarCorpoInvalido(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("O corpo da requisição é inválido ou contém um valor não permitido");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<String> tratarParametroInvalido(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Valor inválido para o parâmetro " + ex.getName());
    }

    // horário já ocupado pelo profissional ou pelo paciente: conflito com a agenda atual, por isso 409
    @ExceptionHandler(AtendimentoIndisponivelException.class)
    public ResponseEntity<String> tratarAtendimentoIndisponivel(AtendimentoIndisponivelException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ex.getMessage());
    }

    // o pedido é inválido para aquele profissional (especialidade ou habilitação), por isso 400
    @ExceptionHandler(ProfissionalIncompativelException.class)
    public ResponseEntity<String> tratarProfissionalIncompativel(ProfissionalIncompativelException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ex.getMessage());
    }

    // 3. Tratamento genérico para o "Paciente não encontrado" que definimos no Service
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> tratarErrosGerais(RuntimeException ex) {
        if (ex.getMessage().contains("não encontrado")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ex.getMessage()); // Retorna 404
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Ocorreu um erro interno no servidor."); // Retorna 500
    }
}
