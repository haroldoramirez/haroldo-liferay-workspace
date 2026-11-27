# Autenticidade de Documentos (`autenticidade-de-documentos`)

Módulo híbrido desenvolvido para o **Liferay 7.4 CE**, combinando uma interface **SPA em Angular 21 (Zoneless e Standalone Components)** no front-end com o ecossistema nativo de portlets **OSGi (Java)** no back-end (`MVCPortlet`). O empacotamento final gera um único artefato `.jar` pronto para deploy no servidor Liferay.

---

## 🛠️ Tecnologias e Ambiente

* **Liferay Portal:** 7.4 CE (BOM `7.4.3.132`)
* **Java / JDK:** JDK 21
* **Gerenciador de Build:** Apache Maven (integrado ao `haroldo-liferay-workspace`)
* **Front-end:** Angular `^21.0.0` (Zoneless + Standalone Components) + TypeScript `~5.9.0` + RxJS `~7.8.1`
* **Empacotador Front-end:** Angular CLI `^21.0.0` com builder `@angular/build:application` (esbuild / ES Modules)
* **Node.js (gerenciado via Maven):** `v22.14.0` (`frontend-maven-plugin` `1.15.0`)
* **Testes Unitários:** Vitest `^5.1.1` + jsdom `^29.1.1` (Angular) e JUnit 5 `5.11.4` + Mockito `5.14.2` (Java)
* **Empacotamento OSGi:** `bnd-maven-plugin` `7.0.0` (`biz.aQute.bndlib` `7.0.0` + `com.liferay.ant.bnd` `3.2.12`)

---

## 🚀 Arquitetura

### 1. Integração com Liferay 7.4 e Navegação SPA (SennaJS)
Para garantir que a aplicação Angular 21 seja montada corretamente tanto no acesso direto via URL quanto durante a navegação SPA do Liferay (SennaJS):

* **Componente Standalone (`lib/app/app.component.ts`):** Define o componente raiz standalone com seletor `<app-autenticidade-de-documentos>` contendo o banner de usuário autenticado (`<app-usuario-autenticado>`) e o `<router-outlet></router-outlet>`.
* **Bootstrap controlado (`lib/main.ts`):** Usa `bootstrapApplication` com `provideZonelessChangeDetection()`, `provideHttpClient()`, `provideRouter(appRoutes, withHashLocation())` e `PORTLET_CONFIG`. Expõe `window.mountAutenticidadeDeDocumentosPortlet`, que protege contra montagens concorrentes (`isMounting`), destrói instâncias anteriores (`appRef.destroy()`) e limpa o elemento host antes do novo bootstrap.
* **Carregamento dinâmico no JSP (`view.jsp`):** Gera as `<portlet:resourceURL>` (`/cadastro/salvar` e `/cadastro/estados`), injeta os atributos `data-salvar-cadastro-url`, `data-obter-estados-url`, `data-portlet-namespace`, `data-usuario-autenticado`, `data-usuario-nome` e `data-usuario-email` em `<app-autenticidade-de-documentos>` e executa um `<script data-senna-track="temporary">` que carrega `<%= request.getContextPath() %>/dist/main.js` via `import()` nativo (ES Module) e chama `window.mountAutenticidadeDeDocumentosPortlet()` a cada navegação.

---

## 🧭 Roteamento Interno no Angular (`HashLocationStrategy`)

* `''` ➔ `CadastroFormComponent`: tela inicial com o formulário de cadastro (Nome/Razão Social, CPF/CNPJ, Telefone, Data de Nascimento e Estado), carregamento automático dos estados brasileiros via `MVCResourceCommand` (`/cadastro/estados`), animação de carregamento em tela cheia e envio do `CadastroDTO` para `/cadastro/salvar`.
* `'teste-rotas'` ➔ `TesteRotasComponent`: tela dedicada para validar o roteamento interno do Angular.
* `'**'` ➔ redireciona automaticamente para a rota padrão (`''`).

---

## 🧪 Testes Unitários (Front-end e Back-end)

### Front-end Angular 21 (`Vitest` + `jsdom`)
```bash
mvn frontend:npm -Dfrontend.npm.arguments=test
```

### Back-end Java 21 (`JUnit 5` + `Mockito 5`)
```bash
mvn test
```

---

## 📦 Como Compilar e Gerar o Pacote `.jar`

Na raiz do módulo (`modules/autenticidade-de-documentos`), execute:

```bash
mvn clean package
```

Para compilar e copiar automaticamente o `.jar` para a pasta `deploy` configurada no `pom.xml`:

```bash
mvn clean package -Pdeploy
```

> **Dica:** Caso precise compilar o módulo isoladamente (fora do `pom.xml` pai do workspace), adicione o profile `-Pstandalone`.

O pacote final será gerado em:
```text
target/autenticidade-de-documentos-1.3.0.jar
```

---

## 🚢 Deploy no Liferay 7.4

* **Via Maven (automático):** Execute `mvn clean package -Pdeploy` (é possível sobrescrever o caminho do servidor com `-Dliferay.home=/caminho/do/liferay`).
* **Manual:** Copie o arquivo `target/autenticidade-de-documentos-1.3.0.jar` para a pasta `${LIFERAY_HOME}/deploy` da sua instância Liferay 7.4.

Após o processamento pelo container OSGi, o portlet **Autenticidade de Documentos** estará disponível na categoria **Angular** (configurada via `com.liferay.portlet.display-category=Angular` em `AutenticidadeDeDocumentosPortlet.java`) para ser adicionado a qualquer página do portal.