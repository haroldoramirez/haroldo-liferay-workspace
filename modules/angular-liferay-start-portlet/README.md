# Angular Liferay Start Portlet (`angular-liferay-start-portlet`)

Módulo híbrido desenvolvido para o **Liferay 7.4 CE**, combinando uma interface **SPA em Angular 21 (Zoneless e Standalone Components)** no front-end com o ecossistema nativo de portlets **OSGi (Java)** no back-end (`MVCPortlet`). O empacotamento final gera um único artefato `.jar` pronto para deploy no servidor Liferay.

---

## 🛠️ Tecnologias e Ambiente

* **Liferay Portal:** 7.4 CE (BOM `7.4.3.132`)
* **Java / JDK:** JDK 21
* **Gerenciador de Build:** Apache Maven (integrado ao `haroldo-liferay-workspace`)
* **Front-end:** Angular `^21.0.0` (Zoneless + Standalone Components) + TypeScript `~5.9.0` + RxJS `~7.8.1`
* **Empacotador Front-end:** Angular CLI `^21.0.0` com builder `@angular/build:application` (esbuild / ES Modules)
* **Node.js (gerenciado via Maven):** `v22.14.0` (`frontend-maven-plugin` `1.15.0`)
* **Empacotamento OSGi:** `bnd-maven-plugin` `7.0.0` (`biz.aQute.bndlib` `7.0.0` + `com.liferay.ant.bnd` `3.2.12`)

---

## 🚀 Arquitetura, Criação e Atualização para Angular 21

### 1. Criação Inicial via Liferay IDE / Developer Studio
O esqueleto base do módulo foi originalmente gerado com o assistente do **Liferay IDE Studio**:
1. Em **File ➔ New ➔ Liferay Module Project**, o módulo foi nomeado `angular-liferay-start-portlet` dentro da pasta `modules/` do workspace (`haroldo-liferay-workspace`).
2. Selecionado **Build Type** como **Maven** e template base **`npm-angular-portlet`**.
3. Em seguida, o projeto foi modernizado para abandonar o pipeline legado (`liferay-npm-bundler` + AMD + Angular antigo) e adotar o **Angular 21** nativo com ES Modules e execução **Zoneless**.

---

### 2. Ajustes no `pom.xml` (JDK 21, Node 22, Bnd 7 e Profiles)
O `pom.xml` foi ajustado para suportar o ecossistema moderno do Java e do Angular 21:

* **Suporte ao JDK 21:** Definidas as propriedades `<maven.compiler.source>21</maven.compiler.source>`, `<maven.compiler.target>21</maven.compiler.target>` e `<maven.compiler.release>21</maven.compiler.release>`, com `maven-compiler-plugin` `3.13.0`.
* **Bnd compatível com Bytecode Java 21:** `bnd-maven-plugin` e `biz.aQute.bndlib` na versão `7.0.0`, junto ao `com.liferay.ant.bnd` `3.2.12` e versionamento dinâmico (`Bundle-Version: ${bundle.version}`).
* **Node.js 22 no `frontend-maven-plugin` (`1.15.0`):** Baixa o Node `v22.14.0` isoladamente em `target/node`, executa `npm install --legacy-peer-deps` na fase `initialize` e `npm run build` na fase `process-classes`.
* **Profiles auxiliares:**
  * `deploy`: copia automaticamente o `.jar` gerado na fase `package` para `${liferay.deploy.dir}` via `maven-resources-plugin`.
  * `standalone`: importa os BOMs do Liferay (`7.4.3.132`) e repositórios públicos para compilar o módulo de forma isolada fora do workspace.

---

### 3. Alinhamento do `package.json` para Angular 21
O `liferay-npm-bundler`, o `zone.js` e as dependências legadas foram removidos em favor do stack moderno do Angular 21:

```json
{
	"name": "angular-liferay-start-portlet",
	"version": "1.3.0",
	"scripts": {
		"ng": "ng",
		"build": "ng build --configuration production"
	},
	"private": true,
	"dependencies": {
		"@angular/animations": "^21.0.0",
		"@angular/common": "^21.0.0",
		"@angular/compiler": "^21.0.0",
		"@angular/core": "^21.0.0",
		"@angular/forms": "^21.0.0",
		"@angular/platform-browser": "^21.0.0",
		"@angular/router": "^21.0.0",
		"rxjs": "~7.8.1",
		"tslib": "^2.8.0"
	},
	"devDependencies": {
		"@angular/build": "^21.0.0",
		"@angular/cli": "^21.0.0",
		"@angular/compiler-cli": "^21.0.0",
		"postcss": "^8.5.3",
		"typescript": "~5.9.0"
	}
}
```

* **Destaque (Zoneless):** A remoção do `zone.js` e o uso de `provideZonelessChangeDetection()` eliminam conflitos clássicos em portais Liferay (como `Zone already loaded`) quando múltiplos portlets ou bibliotecas coexistem na mesma página.

---

### 4. Configuração do Angular (`angular.json`) e TypeScript (`tsconfig.json`)
* **`angular.json`:** Configurado com o builder `@angular/build:application`:
  * `sourceRoot`: `src/main/resources/META-INF/resources`
  * `browser`: `src/main/resources/META-INF/resources/lib/main.ts`
  * `outputPath`: `target/classes/META-INF/resources/dist` (com `browser: ""`, gravando os arquivos diretamente em `dist/`)
  * `outputHashing: "none"`: mantém o nome fixo `main.js` para importação direta pelo `view.jsp`
  * `polyfills: []`: sem polyfills de `zone.js`
  * `index`: `src/main/resources/META-INF/resources/index.html` (exigido pelo builder durante o build, embora em runtime o Liferay utilize o `view.jsp`)
* **`tsconfig.json`:** Configurado com `"target": "ES2022"`, `"module": "ES2022"`, `"moduleResolution": "bundler"`, `"skipLibCheck": true` e escopo focado em `src/main/resources/META-INF/resources/lib/**/*.ts`.

---

### 5. Integração com Liferay 7.4 e Navegação SPA (SennaJS)
Para garantir que a aplicação Angular 21 seja montada corretamente tanto no acesso direto via URL quanto durante a navegação SPA do Liferay (SennaJS):

* **Componente Standalone (`lib/app/app.component.ts`):** Define o componente raiz standalone com seletor `<app-start-portlet>`.
* **Bootstrap controlado (`lib/main.ts`):** Usa `bootstrapApplication` com `provideZonelessChangeDetection()` e `provideHttpClient()`. Em vez de inicializar automaticamente no carregamento do módulo, expõe a função `window.mountStartPortlet`, que protege contra montagens concorrentes (`isMounting`), destrói instâncias anteriores (`appRef.destroy()`) e limpa o elemento host antes do novo bootstrap.
* **Carregamento dinâmico no JSP (`view.jsp`):** Declara `<app-start-portlet></app-start-portlet>` e executa um `<script data-senna-track="temporary">` que carrega `<%= request.getContextPath() %>/dist/main.js` via `import()` nativo (ES Module) na primeira visita e chama `window.mountStartPortlet()` a cada navegação.

---

## 📦 Como Compilar e Gerar o Pacote `.jar`

Na raiz do módulo (`modules/angular-liferay-start-portlet`), execute:

```bash
mvn clean package
```

Para compilar e copiar automaticamente o `.jar` para a pasta `deploy` configurada no `pom.xml`:

```bash
mvn clean package -Pdeploy
```

> **Dica:** Caso precise compilar o módulo isoladamente (fora do `pom.xml` pai do workspace), adicione o profile `-Pstandalone`.

### O que acontece durante o build:
1. O `frontend-maven-plugin` baixa o Node `v22.14.0` isoladamente na pasta `target/node`.
2. Executa `npm install --legacy-peer-deps` para instalar as dependências do Angular 21.
3. O `maven-compiler-plugin` compila as classes Java (`MVCPortlet`) com target para **JDK 21**.
4. Na fase `process-classes`, executa `npm run build` (`ng build --configuration production`), gerando o bundle otimizado em `target/classes/META-INF/resources/dist/main.js`.
5. O `bnd-maven-plugin` gera o `MANIFEST.MF` com os metadados OSGi e o `maven-jar-plugin` empacota tudo em:
   ```text
   target/angular-liferay-start-portlet-1.3.0.jar
   ```

---

## 🚢 Deploy no Liferay 7.4

* **Via Maven (automático):** Execute `mvn clean package -Pdeploy` (é possível sobrescrever o caminho do servidor com `-Dliferay.home=/caminho/do/liferay`).
* **Manual:** Copie o arquivo `target/angular-liferay-start-portlet-1.3.0.jar` para a pasta `${LIFERAY_HOME}/deploy` da sua instância Liferay 7.4.

Após o processamento pelo container OSGi, o portlet estará disponível na categoria **Angular** (configurada via `com.liferay.portlet.display-category=Angular` em `AngularLiferayStartPortlet.java`) para ser adicionado a qualquer página do portal.
