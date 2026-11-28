package br.com.restaurante.funcionarios.service;

import br.com.restaurante.funcionarios.dto.FuncionarioRequest;
import br.com.restaurante.funcionarios.exception.ConflitoException;
import br.com.restaurante.funcionarios.exception.RecursoNaoEncontradoException;
import br.com.restaurante.funcionarios.model.Funcionario;
import br.com.restaurante.funcionarios.repository.FuncionarioRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class FuncionarioService {

    private final FuncionarioRepository repository;

    public FuncionarioService(FuncionarioRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Funcionario cadastrar(FuncionarioRequest req) {
        if (repository.existsByCpf(req.cpf())) {
            throw new ConflitoException("Já existe um funcionário com o CPF informado");
        }
        Funcionario f = new Funcionario();
        copiar(req, f);
        f.setAtivo(true);
        return repository.save(f);
    }

    @Transactional(readOnly = true)
    public List<Funcionario> listar(String cargo, String turno, Boolean ativo) {
        Specification<Funcionario> spec = (root, query, cb) -> {
            List<Predicate> filtros = new ArrayList<>();
            if (cargo != null && !cargo.isBlank()) {
                filtros.add(cb.equal(cb.lower(root.get("cargo")), cargo.trim().toLowerCase()));
            }
            if (turno != null && !turno.isBlank()) {
                filtros.add(cb.equal(cb.lower(root.get("turno")), turno.trim().toLowerCase()));
            }
            if (ativo != null) {
                filtros.add(cb.equal(root.get("ativo"), ativo));
            }
            return cb.and(filtros.toArray(new Predicate[0]));
        };
        return repository.findAll(spec);
    }

    @Transactional(readOnly = true)
    public Funcionario buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Funcionário " + id + " não encontrado"));
    }

    @Transactional
    public Funcionario atualizar(Long id, FuncionarioRequest req) {
        Funcionario f = buscar(id);
        if (repository.existsByCpfAndIdNot(req.cpf(), id)) {
            throw new ConflitoException("Já existe outro funcionário com o CPF informado");
        }
        copiar(req, f);
        return repository.save(f);
    }

    @Transactional
    public Funcionario alterarStatus(Long id, boolean ativo) {
        Funcionario f = buscar(id);
        f.setAtivo(ativo);
        return repository.save(f);
    }

    private void copiar(FuncionarioRequest req, Funcionario f) {
        f.setNome(req.nome().trim());
        f.setCpf(req.cpf());
        f.setCargo(req.cargo().trim());
        f.setTurno(req.turno().trim());
        f.setTelefone(req.telefone());
        f.setEmail(req.email());
        f.setSalario(req.salario());
        f.setDataAdmissao(req.dataAdmissao());
    }
}
