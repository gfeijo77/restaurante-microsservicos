public static class DbConfig
{
    // Converte a DATABASE_URL (postgres://usuario:senha@host:porta/banco) para a connection string do Npgsql
    public static string ConverterPostgresUrl(string url)
    {
        var uri = new Uri(url);
        var info = uri.UserInfo.Split(':', 2);
        var porta = uri.Port > 0 ? uri.Port : 5432;
        var banco = uri.AbsolutePath.TrimStart('/');
        return $"Host={uri.Host};Port={porta};Database={banco};" +
               $"Username={Uri.UnescapeDataString(info[0])};Password={Uri.UnescapeDataString(info[1])};" +
               "SSL Mode=Prefer;Trust Server Certificate=true";
    }
}
