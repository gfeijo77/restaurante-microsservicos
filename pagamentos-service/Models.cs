using Microsoft.EntityFrameworkCore;

public class Pagamento
{
    public int Id { get; set; }
    public int PedidoId { get; set; }          // so o id: o pedido mora no outro servico/banco
    public decimal Valor { get; set; }
    public string Forma { get; set; } = "";    // PIX, Cartao, Dinheiro
    public string Status { get; set; } = "Pendente";   // Pendente, Confirmado, Recusado
    public DateTime Data { get; set; } = DateTime.UtcNow;
}

public class PagamentosContext : DbContext
{
    public PagamentosContext(DbContextOptions<PagamentosContext> options) : base(options) { }

    public DbSet<Pagamento> Pagamentos => Set<Pagamento>();
}

// DTOs
public record NovoPagamento(int PedidoId, string Forma);
public record StatusPagamentoDto(string Status);

// Resposta do servico de Pedidos (so os campos que interessam)
public record PedidoDto(int Id, string Mesa, string Status, string StatusFinanceiro, decimal Total);
