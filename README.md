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
4. Salvar e consultar analises em uma etapa futura.

## API atual

`POST /api/v1/processes` recebe um processo e retorna `201 Created` com a
analise e um identificador. `GET /api/v1/processes/{id}` consulta o resultado.
Por enquanto, os resultados ficam em memoria e desaparecem ao reiniciar a API.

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
