using Microsoft.EntityFrameworkCore;

public class Pedido
{
    public int Id { get; set; }
    public string Mesa { get; set; } = "";
    public string Status { get; set; } = "Aberto";               // Aberto, EmPreparo, Pronto, Finalizado, Cancelado
    public string StatusFinanceiro { get; set; } = "Pendente";   // Pendente, Pago
    public DateTime Data { get; set; } = DateTime.UtcNow;
    public List<ItemPedido> Itens { get; set; } = new();

    // Calculado na hora (nao e coluna do banco)
    public decimal Total => Itens.Sum(i => i.Quantidade * i.PrecoUnitario);
}

public class ItemPedido
{
    public int Id { get; set; }
    public int PedidoId { get; set; }
    public string Produto { get; set; } = "";
    public int Quantidade { get; set; }
    public decimal PrecoUnitario { get; set; }   // preco no momento da compra
}

public class PedidosContext : DbContext
{
    public PedidosContext(DbContextOptions<PedidosContext> options) : base(options) { }

    public DbSet<Pedido> Pedidos => Set<Pedido>();
    public DbSet<ItemPedido> Itens => Set<ItemPedido>();
}

// DTOs (dados que chegam nas requisicoes)
public record NovoItem(string Produto, int Quantidade, decimal PrecoUnitario);
public record NovoPedido(string Mesa, List<NovoItem>? Itens);
public record StatusDto(string Status);
public record StatusFinanceiroDto(string StatusFinanceiro);
