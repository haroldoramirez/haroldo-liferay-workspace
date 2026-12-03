# Relatório Sorteio Instantâneo (`relatorio-sorteio-instantaneo`)

Módulo híbrido desenvolvido para o **Liferay 7.4 CE**, replicado a partir da arquitetura de `angular-liferay-start-portlet`, combinando uma interface **SPA em Angular 21 (Zoneless e Standalone Components)** no front-end com um portlet **OSGi (Java 21)** (`MVCPortlet` + `MVCResourceCommand`) no back-end.

---

## Funcionalidades

- **Tela de Consulta** (`/relatorio/consultar`): formulário em `container-fluid` utilizando Bootstrap nativo do Liferay com os 3 filtros na mesma linha:
  - **Código da Campanha** (`codigoCampanha`, apenas números)
  - **Data de Início** (`dataInicio`)
  - **Data do Fim** (`dataFim`, validada para não ser anterior à Data de Início)
- **Tela de Detalhes da Campanha** (`#/detalhes`): construída com Bootstrap nativo do Liferay, exibindo Código, Nome, Quantidade Máxima de Prêmios, Contador de Premiados, progresso da premiação e botão para **Exportar Ganhadores (XLSX)**.
- **Exportação XLSX** (`/relatorio/exportar-ganhadores`): gera a planilha `.xlsx` com a lista de ganhadores da campanha consultada.

---

## Como Compilar e Testar

Na raiz do módulo (`modules/relatorio-sorteio-instantaneo`):

```bash
# Build completo (Java + Angular + empacotamento OSGi .jar + testes Java)
mvn clean package

# Build + deploy automático no Liferay
mvn clean package -Pdeploy

# Testes unitários Java (JUnit 5 + Mockito)
mvn test

# Testes unitários Angular (Vitest + jsdom)
mvn frontend:npm -Dfrontend.npm.arguments=test
```
