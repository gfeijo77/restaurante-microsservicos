using System.Net.Http.Json;
using Microsoft.EntityFrameworkCore;

var builder = WebApplication.CreateBuilder(args);

// Na nuvem a porta vem da variavel PORT; local usa 5002
var porta = Environment.GetEnvironmentVariable("PORT") ?? "5002";
builder.WebHost.UseUrls($"http://0.0.0.0:{porta}");

// Na nuvem usa PostgreSQL (DATABASE_URL); local continua com SQLite
var databaseUrl = Environment.GetEnvironmentVariable("DATABASE_URL");
builder.Services.AddDbContext<PagamentosContext>(o =>
{
    if (!string.IsNullOrEmpty(databaseUrl))
        o.UseNpgsql(DbConfig.ConverterPostgresUrl(databaseUrl));
    else
        o.UseSqlite("Data Source=pagamentos.db");
});
builder.Services.AddCors(o => o.AddDefaultPolicy(p => p.AllowAnyOrigin().AllowAnyHeader().AllowAnyMethod()));

// HttpClient para conversar com o servico de Pedidos (na nuvem: variavel PedidosUrl)
var pedidosUrl = builder.Configuration["PedidosUrl"] ?? "http://localhost:5001";
builder.Services.AddHttpClient("pedidos", c =>
{
    c.BaseAddress = new Uri(pedidosUrl);
    c.Timeout = TimeSpan.FromSeconds(60);   // o servico gratuito pode demorar para acordar
});

var app = builder.Build();
app.UseCors();

using (var scope = app.Services.CreateScope())
{
    scope.ServiceProvider.GetRequiredService<PagamentosContext>().Database.EnsureCreated();
}

var formasValidas = new[] { "PIX", "Cartao", "Dinheiro" };
var statusValidos = new[] { "Pendente", "Confirmado", "Recusado" };

// Registrar pagamento: consulta o pedido no servico de Pedidos para pegar o valor
app.MapPost("/pagamentos", async (NovoPagamento dto, PagamentosContext db, IHttpClientFactory factory) =>
{
    if (!formasValidas.Contains(dto.Forma))
        return Results.BadRequest(new { erro = "Forma de pagamento invalida (PIX, Cartao ou Dinheiro)." });

    var client = factory.CreateClient("pedidos");
    HttpResponseMessage resp;
    try
    {
        resp = await client.GetAsync($"/pedidos/{dto.PedidoId}");
    }
    catch (HttpRequestException)
    {
        return Results.Problem("Servico de Pedidos indisponivel.", statusCode: 503);
    }

    if (resp.StatusCode == System.Net.HttpStatusCode.NotFound)
        return Results.NotFound(new { erro = "Pedido nao encontrado." });

    var pedido = await resp.Content.ReadFromJsonAsync<PedidoDto>();
    if (pedido is null || pedido.Total <= 0)
        return Results.BadRequest(new { erro = "Pedido sem valor a pagar." });
    if (pedido.Status == "Cancelado")
        return Results.BadRequest(new { erro = "Pedido cancelado." });

    var jaPago = await db.Pagamentos.AnyAsync(p => p.PedidoId == dto.PedidoId && p.Status == "Confirmado");
    if (jaPago)
        return Results.BadRequest(new { erro = "Este pedido ja tem pagamento confirmado." });

    var pagamento = new Pagamento
    {
        PedidoId = pedido.Id,
        Valor = pedido.Total,
        Forma = dto.Forma,
        Status = "Pendente"
    };
    db.Pagamentos.Add(pagamento);
    await db.SaveChangesAsync();
    return Results.Created($"/pagamentos/{pagamento.Id}", pagamento);
});

// Listar todos os pagamentos (historico)
app.MapGet("/pagamentos", async (PagamentosContext db) =>
    await db.Pagamentos.OrderByDescending(p => p.Id).ToListAsync());

// Pedidos sem pagamento confirmado
app.MapGet("/pagamentos/pendencias", async (PagamentosContext db, IHttpClientFactory factory) =>
{
    var client = factory.CreateClient("pedidos");
    List<PedidoDto>? pedidos;
    try
    {
        pedidos = await client.GetFromJsonAsync<List<PedidoDto>>("/pedidos");
    }
    catch (HttpRequestException)
    {
        return Results.Problem("Servico de Pedidos indisponivel.", statusCode: 503);
    }

    var confirmados = await db.Pagamentos
        .Where(p => p.Status == "Confirmado")
        .Select(p => p.PedidoId)
        .ToListAsync();

    var pendentes = (pedidos ?? new List<PedidoDto>())
        .Where(p => p.Status != "Cancelado" && !confirmados.Contains(p.Id))
        .ToList();

    return Results.Ok(pendentes);
});

// Consultar um pagamento
app.MapGet("/pagamentos/{id}", async (int id, PagamentosContext db) =>
{
    var pagamento = await db.Pagamentos.FindAsync(id);
    if (pagamento is null) return Results.NotFound(new { erro = "Pagamento nao encontrado." });
    return Results.Ok(pagamento);
});

// Pagamentos de um pedido
app.MapGet("/pedidos/{id}/pagamentos", async (int id, PagamentosContext db) =>
    await db.Pagamentos.Where(p => p.PedidoId == id).ToListAsync());

// Atualizar situacao (Confirmado / Recusado). Se confirmar, avisa o servico de Pedidos.
app.MapPatch("/pagamentos/{id}/status", async (int id, StatusPagamentoDto dto, PagamentosContext db, IHttpClientFactory factory) =>
{
    var pagamento = await db.Pagamentos.FindAsync(id);
    if (pagamento is null) return Results.NotFound(new { erro = "Pagamento nao encontrado." });
    if (!statusValidos.Contains(dto.Status))
        return Results.BadRequest(new { erro = "Status invalido." });

    pagamento.Status = dto.Status;
    await db.SaveChangesAsync();

    if (dto.Status == "Confirmado")
    {
        // O Pagamentos nao mexe no banco de Pedidos: chama a API dele
        var client = factory.CreateClient("pedidos");
        var req = new HttpRequestMessage(HttpMethod.Patch, $"/pedidos/{pagamento.PedidoId}/status-financeiro")
        {
            Content = JsonContent.Create(new { statusFinanceiro = "Pago" })
        };
        try
        {
            await client.SendAsync(req);
        }
        catch (HttpRequestException)
        {
            Console.WriteLine("Aviso: nao foi possivel atualizar o pedido no servico de Pedidos.");
        }
    }

    return Results.Ok(pagamento);
});

app.Run();
