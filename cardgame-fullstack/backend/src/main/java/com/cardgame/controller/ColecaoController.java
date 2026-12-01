package com.cardgame.controller;

import com.cardgame.dto.ColecaoRequest;
import com.cardgame.dto.ColecaoResponse;
import com.cardgame.model.Colecao;
import com.cardgame.service.ColecaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/colecoes")
public class ColecaoController {

    private final ColecaoService service;

    public ColecaoController(ColecaoService service) {
        this.service = service;
    }

    @GetMapping
    public List<ColecaoResponse> listar() {
        return service.listar().stream().map(ColecaoResponse::de).toList();
    }

    @GetMapping("/{id}")
    public ColecaoResponse buscarPorId(@PathVariable Long id) {
        return ColecaoResponse.de(service.buscarPorId(id));
    }

    @PostMapping
    public ResponseEntity<ColecaoResponse> criar(@Valid @RequestBody ColecaoRequest req) {
        Colecao criada = service.criar(req);
        URI local = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.getId()).toUri();
        return ResponseEntity.created(local).body(ColecaoResponse.de(criada));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletar(@PathVariable Long id) {
        service.deletar(id);
    }
}
