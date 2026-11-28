package br.com.restaurante.funcionarios.controller;

import br.com.restaurante.funcionarios.dto.FuncionarioRequest;
import br.com.restaurante.funcionarios.dto.StatusRequest;
import br.com.restaurante.funcionarios.model.Funcionario;
import br.com.restaurante.funcionarios.service.FuncionarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/funcionarios")
public class FuncionarioController {

    private final FuncionarioService service;

    public FuncionarioController(FuncionarioService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Funcionario cadastrar(@Valid @RequestBody FuncionarioRequest req) {
        return service.cadastrar(req);
    }

    @GetMapping
    public List<Funcionario> listar(@RequestParam(required = false) String cargo,
                                    @RequestParam(required = false) String turno,
                                    @RequestParam(required = false) Boolean ativo) {
        return service.listar(cargo, turno, ativo);
    }

    @GetMapping("/{id}")
    public Funcionario buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PutMapping("/{id}")
    public Funcionario atualizar(@PathVariable Long id, @Valid @RequestBody FuncionarioRequest req) {
        return service.atualizar(id, req);
    }

    @PatchMapping("/{id}/status")
    public Funcionario alterarStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req) {
        return service.alterarStatus(id, req.ativo());
    }
}
