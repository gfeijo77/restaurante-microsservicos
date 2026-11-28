package br.com.restaurante.produtos.client;

import br.com.restaurante.produtos.dto.FuncionarioResumo;
import br.com.restaurante.produtos.exception.RegraDeNegocioException;
import br.com.restaurante.produtos.exception.ServicoIndisponivelException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Consumidor da API do microsserviço de Funcionários.
 * Chama GET /funcionarios/{id} para validar o responsável por uma operação.
 */
@Component
public class FuncionarioClient {

    private final RestClient restClient;

    public FuncionarioClient(RestClient funcionariosRestClient) {
        this.restClient = funcionariosRestClient;
    }

    /** Garante que o funcionário existe e está ativo; caso contrário lança exceção. */
    public void validarFuncionarioAtivo(Long funcionarioId) {
        FuncionarioResumo funcionario;
        try {
            funcionario = restClient.get()
                    .uri("/funcionarios/{id}", funcionarioId)
                    .retrieve()
                    .body(FuncionarioResumo.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new RegraDeNegocioException("Funcionário " + funcionarioId + " não existe");
        } catch (RestClientException e) {
            throw new ServicoIndisponivelException(
                    "Não foi possível consultar o serviço de Funcionários. Tente novamente mais tarde.", e);
        }

        if (funcionario == null || !funcionario.ativo()) {
            throw new RegraDeNegocioException("Funcionário " + funcionarioId + " está inativo");
        }
    }
}
