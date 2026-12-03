# Relatório Sorteio Instantâneo (`relatorio-sorteio-instantaneo`)

Módulo híbrido desenvolvido para o **Liferay 7.4 CE**, replicado a partir da arquitetura de `angular-liferay-start-portlet`, combinando uma interface **SPA em Angular 21 (Zoneless e Standalone Components)** no front-end com um portlet **OSGi (Java 21)** (`MVCPortlet` + `MVCResourceCommand`) no back-end.

---

## Funcionalidade

Tela de consulta para o backend Liferay (`/relatorio/consultar`) com os 3 filtros obrigatórios:
- **Código da Campanha** (`codigoCampanha`)
- **Data de Início** (`dataInicio`)
- **Data do Fim** (`dataFim`, validada para não ser anterior à Data de Início)

Inclui validação no front-end e no back-end, identificação de usuário autenticado no Liferay, overlay de carregamento durante a consulta e geração de hash SHA-256 por requisição.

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
