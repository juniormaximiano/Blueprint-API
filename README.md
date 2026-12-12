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

### Exemplo de resposta

```json
{
  "id": "35ca731a-82f4-4654-a57d-f8c541bd74c0",
  "title": "Aprovação de compras",
  "type": "compras",
  "status": "COMPLETED",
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

O serviço aplica regras locais à descrição, ignorando diferenças de acentuação e de maiúsculas e minúsculas. Uma mesma descrição pode acionar várias regras. A análise aponta o que o texto menciona e serve como ponto de partida para investigar o processo.

Quando nenhuma regra encontra uma correspondência, a API retorna `attentionPoints` vazio e recomenda detalhar as etapas, os responsáveis e os tempos de espera.

## Armazenamento

A aplicação usa **H2 em arquivo** e cria a tabela ao iniciar. O banco padrão fica em `data/blueprint.mv.db`, relativo ao diretório de execução. São salvos o ID, o título, o tipo, o status, o resumo, os pontos de atenção e as recomendações. A descrição original é usada durante a análise e descartada ao fim da requisição.

Para mudar o local do banco, defina `BLUEPRINT_STORAGE_URL` antes de iniciar a aplicação.

```powershell
$env:BLUEPRINT_STORAGE_URL = 'jdbc:h2:file:./outro-diretorio/blueprint'
```

Use a mesma URL e preserve o arquivo do banco entre reinícios para continuar consultando os IDs anteriores.

## Testes

Execute `.\mvnw.cmd test` no Windows ou `./mvnw test` no Linux e no macOS. A suíte cobre as regras de análise, a validação dos campos, os erros de consulta e o fluxo de criar uma análise e recuperá-la pelo mesmo ID após reiniciar a aplicação com um banco temporário.
