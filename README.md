# Blueprint API

API para receber a descricao de um processo e produzir uma analise inicial.

## Objetivo do MVP

Uma pessoa descreve um processo, recebe uma analise estruturada e pode consultar
analises anteriores. O resultado inicial usa regras locais e previsiveis; o
projeto ainda esta em desenvolvimento.

## Escopo previsto

1. Receber titulo, descricao e tipo do processo.
2. Validar os dados recebidos.
3. Retornar um resumo, pontos de atencao e recomendacoes.
4. Salvar as análises e consultar o resultado pelo identificador.

## API atual

`POST /api/v1/processes` recebe um processo e retorna `201 Created` com a
analise e um identificador. `GET /api/v1/processes/{id}` consulta o resultado.
Os resultados ficam em um banco H2 em arquivo e continuam disponíveis após
reiniciar a API.

Exemplo de requisicao:

```json
{
  "title": "Aprovacao de compras",
  "description": "A equipe preenche uma planilha manual e espera a aprovacao do gestor.",
  "type": "compras"
}
```

A resposta inclui `id`, `title`, `type`, `status`, `summary`,
`attentionPoints` e `recommendations`. A documentacao interativa fica em
`/swagger-ui/index.html` quando a aplicacao esta em execucao.

## Requisitos

- Java 21
- Maven Wrapper incluido no repositorio

Para iniciar: `./mvnw spring-boot:run` (Linux/macOS) ou `mvnw.cmd spring-boot:run` (Windows).

## Armazenamento das análises

A API cria o esquema na inicialização e grava por padrão em
`data/blueprint.mv.db`, relativo ao diretório de execução. Para usar outro
local, configure `BLUEPRINT_STORAGE_URL` com uma URL H2 em arquivo, como
`jdbc:h2:file:./outro-diretorio/blueprint`. Use a mesma URL e mantenha o arquivo
entre reinícios para consultar as análises existentes.

Para verificar a persistência, crie uma análise com `POST /api/v1/processes`,
guarde o valor do cabeçalho `Location` e consulte esse caminho com `GET` após
reiniciar a API. O comando `./mvnw test` (Linux/macOS) ou `mvnw.cmd test`
(Windows) inclui um teste que repete esse fluxo com um banco temporário.
