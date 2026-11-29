using Microsoft.EntityFrameworkCore;

var builder = WebApplication.CreateBuilder(args);

// Na nuvem a porta vem da variavel PORT; local usa 5001
var porta = Environment.GetEnvironmentVariable("PORT") ?? "5001";
builder.WebHost.UseUrls($"http://0.0.0.0:{porta}");

// Na nuvem usa PostgreSQL (DATABASE_URL); local continua com SQLite
var databaseUrl = Environment.GetEnvironmentVariable("DATABASE_URL");
builder.Services.AddDbContext<PedidosContext>(o =>
{
    if (!string.IsNullOrEmpty(databaseUrl))
        o.UseNpgsql(DbConfig.ConverterPostgresUrl(databaseUrl));
    else
        o.UseSqlite("Data Source=pedidos.db");
});
builder.Services.AddCors(o => o.AddDefaultPolicy(p => p.AllowAnyOrigin().AllowAnyHeader().AllowAnyMethod()));

var app = builder.Build();
app.UseCors();

// cria o banco (arquivo pedidos.db) se ainda nao existir
using (var scope = app.Services.CreateScope())
{
    scope.ServiceProvider.GetRequiredService<PedidosContext>().Database.EnsureCreated();
}

var statusValidos = new[] { "Aberto", "EmPreparo", "Pronto", "Finalizado", "Cancelado" };

// Criar pedido
app.MapPost("/pedidos", async (NovoPedido dto, PedidosContext db) =>
{
    if (string.IsNullOrWhiteSpace(dto.Mesa))
        return Results.BadRequest(new { erro = "Informe a mesa ou atendimento." });

    var pedido = new Pedido { Mesa = dto.Mesa.Trim() };

    if (dto.Itens != null)
    {
        foreach (var i in dto.Itens)
        {
            if (string.IsNullOrWhiteSpace(i.Produto) || i.Quantidade <= 0 || i.PrecoUnitario < 0)
                return Results.BadRequest(new { erro = "Item invalido." });

            pedido.Itens.Add(new ItemPedido
            {
                Produto = i.Produto.Trim(),
                Quantidade = i.Quantidade,
                PrecoUnitario = i.PrecoUnitario
            });
        }
    }

    db.Pedidos.Add(pedido);
    await db.SaveChangesAsync();
    return Results.Created($"/pedidos/{pedido.Id}", pedido);
});

// Listar pedidos
app.MapGet("/pedidos", async (PedidosContext db) =>
    await db.Pedidos.Include(p => p.Itens).OrderByDescending(p => p.Id).ToListAsync());

// Consultar um pedido
app.MapGet("/pedidos/{id}", async (int id, PedidosContext db) =>
{
    var pedido = await db.Pedidos.Include(p => p.Itens).FirstOrDefaultAsync(p => p.Id == id);
    if (pedido is null) return Results.NotFound(new { erro = "Pedido nao encontrado." });
    return Results.Ok(pedido);
});

// Adicionar item (so enquanto o pedido esta Aberto)
app.MapPost("/pedidos/{id}/itens", async (int id, NovoItem dto, PedidosContext db) =>
{
    var pedido = await db.Pedidos.Include(p => p.Itens).FirstOrDefaultAsync(p => p.Id == id);
    if (pedido is null) return Results.NotFound(new { erro = "Pedido nao encontrado." });
    if (pedido.Status != "Aberto")
        return Results.BadRequest(new { erro = "So e possivel alterar itens de pedido Aberto." });
    if (string.IsNullOrWhiteSpace(dto.Produto) || dto.Quantidade <= 0 || dto.PrecoUnitario < 0)
        return Results.BadRequest(new { erro = "Item invalido." });

    pedido.Itens.Add(new ItemPedido
    {
        Produto = dto.Produto.Trim(),
        Quantidade = dto.Quantidade,
        PrecoUnitario = dto.PrecoUnitario
    });
    await db.SaveChangesAsync();
    return Results.Ok(pedido);
});

// Remover item
app.MapDelete("/pedidos/{id}/itens/{itemId}", async (int id, int itemId, PedidosContext db) =>
{
    var pedido = await db.Pedidos.Include(p => p.Itens).FirstOrDefaultAsync(p => p.Id == id);
    if (pedido is null) return Results.NotFound(new { erro = "Pedido nao encontrado." });
    if (pedido.Status != "Aberto")
        return Results.BadRequest(new { erro = "So e possivel alterar itens de pedido Aberto." });

    var item = pedido.Itens.FirstOrDefault(i => i.Id == itemId);
    if (item is null) return Results.NotFound(new { erro = "Item nao encontrado." });

    db.Itens.Remove(item);
    await db.SaveChangesAsync();
    return Results.NoContent();
});

// Atualizar status do pedido
app.MapPatch("/pedidos/{id}/status", async (int id, StatusDto dto, PedidosContext db) =>
{
    var pedido = await db.Pedidos.Include(p => p.Itens).FirstOrDefaultAsync(p => p.Id == id);
    if (pedido is null) return Results.NotFound(new { erro = "Pedido nao encontrado." });
    if (!statusValidos.Contains(dto.Status))
        return Results.BadRequest(new { erro = "Status invalido." });
    if (pedido.Status == "Cancelado")
        return Results.BadRequest(new { erro = "Pedido cancelado nao pode ser alterado." });

    pedido.Status = dto.Status;
    await db.SaveChangesAsync();
    return Results.Ok(pedido);
});

// Cancelar pedido (nao pode se ja estiver finalizado ou pago)
app.MapPatch("/pedidos/{id}/cancelar", async (int id, PedidosContext db) =>
{
    var pedido = await db.Pedidos.Include(p => p.Itens).FirstOrDefaultAsync(p => p.Id == id);
    if (pedido is null) return Results.NotFound(new { erro = "Pedido nao encontrado." });
    if (pedido.Status == "Finalizado" || pedido.StatusFinanceiro == "Pago")
        return Results.BadRequest(new { erro = "Pedido finalizado ou pago nao pode ser cancelado." });

    pedido.Status = "Cancelado";
    await db.SaveChangesAsync();
    return Results.Ok(pedido);
});

// Rota usada pelo servico de Pagamentos para informar o resultado do pagamento
app.MapPatch("/pedidos/{id}/status-financeiro", async (int id, StatusFinanceiroDto dto, PedidosContext db) =>
{
    var pedido = await db.Pedidos.Include(p => p.Itens).FirstOrDefaultAsync(p => p.Id == id);
    if (pedido is null) return Results.NotFound(new { erro = "Pedido nao encontrado." });
    if (dto.StatusFinanceiro != "Pendente" && dto.StatusFinanceiro != "Pago")
        return Results.BadRequest(new { erro = "Status financeiro invalido." });

    pedido.StatusFinanceiro = dto.StatusFinanceiro;
    await db.SaveChangesAsync();
    return Results.Ok(pedido);
});

app.Run();
