# Blueprint API

A Blueprint API transforma a descrição de um processo de trabalho em uma análise inicial. Ela identifica menções a **trabalho manual**, **espera ou aprovação** e **retrabalho**, e sugere o que investigar ou melhorar em cada caso.

Por exemplo, ao receber uma descrição em que a equipe preenche uma planilha e aguarda a aprovação de um gestor, a API sugere avaliar a automação das tarefas repetitivas e definir prazos e responsáveis pelas aprovações. O resultado recebe um ID e pode ser consultado depois, inclusive após reiniciar a aplicação.

## Rodar localmente

Você precisa do **JDK 21**. Use o Maven Wrapper incluído no repositório.

**Windows (PowerShell)**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux ou macOS**

```bash
./mvnw spring-boot:run
```

Com a aplicação rodando, abra o [Swagger UI](http://localhost:8080/swagger-ui/index.html) para testar os endpoints pelo navegador ou consulte a [especificação OpenAPI](http://localhost:8080/v3/api-docs).

### Rodar pelo JAR

Gere o pacote e inicie a aplicação a partir da raiz do repositório.

```powershell
.\mvnw.cmd verify
java -jar target/blueprint-api-0.0.1-SNAPSHOT.jar
```

No Linux ou macOS, use `./mvnw verify` para gerar o JAR. A aplicação usa o mesmo arquivo H2 enquanto for iniciada no mesmo diretório com a configuração padrão.

## Criar e consultar uma análise

Em outro terminal, envie um processo. O exemplo usa PowerShell e guarda o ID retornado para a consulta.

```powershell
$baseUrl = 'http://localhost:8080'
$processo = @{
    title = 'Aprovação de compras'
    description = 'A equipe preenche uma planilha manual e espera a aprovação do gestor.'
    type = 'compras'
} | ConvertTo-Json

$analise = Invoke-RestMethod -Method Post -Uri "$baseUrl/api/v1/processes" `
    -ContentType 'application/json; charset=utf-8' -Body $processo

$resultado = Invoke-WebRequest -UseBasicParsing -Uri "$baseUrl/api/v1/processes/$($analise.id)"
[System.Text.Encoding]::UTF8.GetString($resultado.RawContentStream.ToArray())
```

O `POST` retorna `201 Created` e o cabeçalho `Location` com o caminho para consultar o resultado. O `GET` retorna `200 OK` com os mesmos dados. Para conferir a persistência, guarde o ID, reinicie a aplicação e repita apenas o `GET`.

### Exemplo de resposta com regras locais

```json
{
  "id": "35ca731a-82f4-4654-a57d-f8c541bd74c0",
  "title": "Aprovação de compras",
  "type": "compras",
  "status": "COMPLETED",
  "analysisSource": "LOCAL",
  "summary": "Análise inicial concluída com regras locais.",
  "attentionPoints": [
    "O processo menciona trabalho manual.",
    "O processo menciona espera ou aprovação."
  ],
  "recommendations": [
    "Avalie quais tarefas repetitivas podem ser automatizadas.",
    "Defina prazos e responsáveis para cada etapa de aprovação."
  ]
}
```

## Contrato da API

| Método e rota | Sucesso | Erros previstos |
| --- | --- | --- |
| `POST /api/v1/processes` | `201 Created` com a análise | `400 Bad Request` para campos inválidos |
| `GET /api/v1/processes/{id}` | `200 OK` com a análise salva | `400 Bad Request` para UUID inválido e `404 Not Found` para UUID válido sem análise correspondente |

| Campo do `POST` | Validação |
| --- | --- |
| `title` | Texto obrigatório com até 120 caracteres |
| `description` | Texto obrigatório de 20 a 5.000 caracteres |
| `type` | Texto obrigatório que identifica a categoria do processo, como `compras` |

Erros de validação incluem `fieldErrors`, com as mensagens agrupadas por campo.

## Como a análise funciona

Sem chave de API, o serviço aplica regras locais à descrição, ignorando diferenças de acentuação e de maiúsculas e minúsculas. Uma mesma descrição pode acionar várias regras. A análise aponta o que o texto menciona e serve como ponto de partida para investigar o processo.

Quando nenhuma regra encontra uma correspondência, a API retorna `attentionPoints` vazio e recomenda detalhar as etapas, os responsáveis e os tempos de espera.

### Ativar a análise com OpenAI

Defina `BLUEPRINT_LLM_API_KEY` no ambiente do backend e reinicie a aplicação.

```powershell
$env:BLUEPRINT_LLM_API_KEY = '<sua-chave-da-OpenAI>'
.\mvnw.cmd spring-boot:run
```

O modelo padrão é `gpt-5-mini`. Para usar outro modelo da OpenAI que aceite saída estruturada, defina também `BLUEPRINT_LLM_MODEL`. O Swagger e o corpo da requisição continuam iguais. A chave permanece no backend, que envia título, descrição e tipo do processo à OpenAI.

O campo `analysisSource` indica como o resultado foi gerado:

| Valor | Quando aparece |
| --- | --- |
| `LLM` | A OpenAI retornou uma análise válida. |
| `LOCAL` | A chave não está configurada ou a chamada falhou, excedeu o tempo limite ou retornou um resultado inválido. |

O resultado e sua origem são salvos juntos. Consultas pelo ID leem a análise salva. Análises antigas aparecem como `LOCAL`.

Com o backend rodando e a chave configurada nele, execute o teste manual em outro terminal PowerShell.

```powershell
.\scripts\check-openai.ps1
```

Use `-BaseUrl http://localhost:8081` se a aplicação estiver em outra porta. O script envia um processo de exemplo, exige `analysisSource: "LLM"` e confirma que o resultado salvo é igual ao recebido na criação. A execução pode gerar uma chamada cobrada à OpenAI e grava uma análise no banco usado pelo backend.

## Armazenamento

A persistência usa Spring Data JPA (`JpaRepository`). As análises são armazenadas como JSON na tabela `process_analysis`, no mesmo formato usado pelas versões anteriores.

A aplicação usa **H2 em arquivo** e cria a tabela ao iniciar. O banco padrão fica em `data/blueprint.mv.db`, relativo ao diretório de execução. São salvos o ID, o título, o tipo, o status, a origem, o resumo, os pontos de atenção e as recomendações. A descrição original não é gravada no H2 como campo da análise.

Para mudar o local do banco, defina `BLUEPRINT_STORAGE_URL` antes de iniciar a aplicação.

```powershell
$env:BLUEPRINT_STORAGE_URL = 'jdbc:h2:file:./outro-diretorio/blueprint'
```

Use a mesma URL e preserve o arquivo do banco entre reinícios para continuar consultando os IDs anteriores.

## Testes

Execute `.\mvnw.cmd test` no Windows ou `./mvnw test` no Linux e no macOS. A suíte cobre as regras locais, a validação e a recuperação de análises `LOCAL` e `LLM` após reiniciar a aplicação. A OpenAI é simulada nos testes automatizados, inclusive em casos de erro HTTP, timeout, recusa e resposta inválida.

O GitHub Actions executa `verify` no Java 21 e testa a inicialização do JAR com H2 e Swagger, usando um banco temporário. Para repetir o teste do JAR localmente após gerar o pacote, execute `.\scripts\verify-jar.ps1` no PowerShell.

## Demo e checklist do MVP

- [ ] Confirme que o workflow **Maven verification** passou no GitHub Actions.
- [ ] Inicie o JAR e abra o Swagger UI. Com as regras locais, crie uma análise e confirme `analysisSource: "LOCAL"`.
- [ ] Reinicie com o mesmo banco H2 e consulte o ID criado, conferindo que o resultado continua disponível.
- [ ] Inicie o backend com a chave da OpenAI e rode `check-openai.ps1`. Confirme que a análise retorna como `LLM` tanto na criação quanto na consulta.
