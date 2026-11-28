package br.com.restaurante.funcionarios.repository;

import br.com.restaurante.funcionarios.model.Funcionario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface FuncionarioRepository
        extends JpaRepository<Funcionario, Long>, JpaSpecificationExecutor<Funcionario> {

    boolean existsByCpf(String cpf);

    boolean existsByCpfAndIdNot(String cpf, Long id);
}
