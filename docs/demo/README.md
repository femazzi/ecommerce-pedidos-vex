# Demonstração da Aula 16

Use um PostgreSQL local chamado `vex_demo`. O [schema da aplicação](../../backend/src/main/resources/schema.sql) cria as tabelas, os [dados iniciais](dados.sql) incluem dois produtos e uma cliente fictícia e as [consultas](consultas.sql) mostram o que acontece antes e depois do pagamento. O banco começa sem pedidos para deixar o resultado da apresentação visível.

## Preparar antes do ensaio

Na máquina já preparada, o container `vex-demo-a16` usa a porta local 55432. Se estiver parado, use `docker start vex-demo-a16`.

Em outra máquina com Docker, execute na raiz do repositório para criar o banco pela primeira vez:

```powershell
$env:POSTGRES_PASSWORD = Read-Host 'Senha para o PostgreSQL da demo' -MaskInput
docker run -d --name vex-demo-a16 -p 127.0.0.1:55432:5432 -e POSTGRES_DB=vex_demo -e POSTGRES_USER=vex -e POSTGRES_PASSWORD postgres:17
Remove-Item Env:POSTGRES_PASSWORD
docker exec vex-demo-a16 pg_isready -h 127.0.0.1 -U vex -d vex_demo
```

Quando o PostgreSQL aceitar conexões, aplique o schema uma vez no banco vazio. Os dados iniciais podem ser carregados novamente sem duplicar registros nem repor o estoque de pedidos anteriores.

```powershell
Get-Content -Raw backend/src/main/resources/schema.sql | docker exec -i vex-demo-a16 psql -v ON_ERROR_STOP=1 -1 -U vex -d vex_demo
Get-Content -Raw docs/demo/dados.sql | docker exec -i vex-demo-a16 psql -v ON_ERROR_STOP=1 -U vex -d vex_demo
npm --prefix frontend ci
```

## Abrir as três janelas

**Spring Boot.** Em PowerShell, a partir da raiz, recupere a senha do container para a variável de ambiente e inicie o Spring. Deixe o terminal preparado antes da apresentação.

```powershell
$env:VEX_DB_URL = 'jdbc:postgresql://127.0.0.1:55432/vex_demo'
$env:VEX_DB_USUARIO = 'vex'
$env:VEX_DB_SENHA = (docker inspect vex-demo-a16 --format '{{range .Config.Env}}{{println .}}{{end}}' |
    Where-Object { $_.StartsWith('POSTGRES_PASSWORD=') }).Substring('POSTGRES_PASSWORD='.Length)
mvn -f backend/pom.xml spring-boot:run
```

**React.** Abra um segundo terminal, também na raiz. Use o endereço que o Vite mostrar.

```powershell
$env:VITE_VEX_MODO = 'real'
$env:VEX_API_PROXY = 'http://127.0.0.1:8080'
npm --prefix frontend run dev
```

**PostgreSQL.** Use o cliente que vocês vão projetar ou rode este comando antes do checkout, após a recusa e após a aprovação.

```powershell
Get-Content -Raw docs/demo/consultas.sql | docker exec -i vex-demo-a16 psql -U vex -d vex_demo
```

Para o JaCoCo, gere um relatório com `mvn -f backend/pom.xml clean test` antes de iniciar o Spring. Configure as variáveis de uma [base de teste separada](../a14-migracao-spring.md#iniciar-e-testar) para incluir os testes com PostgreSQL. Abra `backend/target/site/jacoco/index.html`.

## Executar a compra ao vivo

1. **Felipe** cadastra o produto **Hub USB-C**, código `DEMO-HUB-03`, categoria **Conectividade**, preço **R$ 59,90** e estoque **5**.
2. **Felipe** cadastra **Lia Demo**, CPF de teste `123.456.789-09`, e-mail `lia.demo@example.com`, telefone `(16) 00000-0001`, CEP `13560-002` e endereço **Rua Fictícia, 20**. O primeiro bloco de consultas mostra os novos cadastros.
3. **Eduardo** coloca dois mouses sem fio e um hub no carrinho. O pedido deve ter **dois itens distintos** e total de **R$ 219,70**.
4. **Eduardo** seleciona Lia Demo e Pix. Simula a recusa e confere que ainda não há pedido para Lia, que o carrinho continua preenchido e que os saldos permanecem em **10 mouses e 5 hubs**.
5. **Eduardo** troca o resultado para aprovado. As consultas mostram pedido **PAGO**, comprovante, dois itens e saldos de **8 mouses e 4 hubs**. A consulta de itens exibe o preço praticado de cada linha.

O cadastro e as consultas presumem uma primeira execução. Para ensaiar de novo com os mesmos códigos e saldos, prepare outro banco descartável com o schema e os dados iniciais.
