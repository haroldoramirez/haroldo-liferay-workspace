# Autenticidade de Documentos (`autenticidade-de-documentos`)

Módulo híbrido desenvolvido para o **Liferay 7.4 CE**, combinando uma interface **SPA em Angular 21 (Zoneless e Standalone Components)** no front-end com portlets e `MVCResourceCommand`s **OSGi (Java)** no back-end, protegido com **Cloudflare Turnstile (CAPTCHA)** validado tanto no front-end quanto no back-end (`siteverify`). O empacotamento final gera um único artefato `.jar` pronto para deploy no servidor Liferay.

---

## 🛠️ Tecnologias e Ambiente

* **Liferay Portal:** 7.4 CE (BOM `7.4.3.132`)
* **Java / JDK:** JDK 21
* **Gerenciador de Build:** Apache Maven (integrado ao `haroldo-liferay-workspace`)
* **Front-end:** Angular `^21.0.0` (Zoneless + Standalone Components) + TypeScript `~5.9.0` + RxJS `~7.8.1`
* **CAPTCHA:** Cloudflare Turnstile (renderização explícita no front-end + validação server-side via `https://challenges.cloudflare.com/turnstile/v0/siteverify`)
* **Empacotador Front-end:** Angular CLI `^21.0.0` com builder `@angular/build:application` (esbuild / ES Modules)
* **Node.js (gerenciado via Maven):** `v22.14.0` (`frontend-maven-plugin` `1.15.0`)
* **Testes Unitários:** Vitest `^5.1.1` + jsdom `^29.1.1` (Angular) e JUnit 5 `5.11.4` + Mockito `5.14.2` (Java)
* **Empacotamento OSGi:** `bnd-maven-plugin` `7.0.0` (`biz.aQute.bndlib` `7.0.0` + `com.liferay.ant.bnd` `3.2.12`)

---

## 🚀 Funcionalidades e Arquitetura

A tela principal (`AutenticidadeDocumentosComponent`) organiza a verificação em duas abas independentes, cada uma com formulário próprio, widget **Cloudflare Turnstile** e `MVCResourceCommand` dedicado no backend:

1. **Aba `Validação de Documento`** (`ValidacaoDocumentoFormComponent`)
   * Campo de upload de documento que aceita exclusivamente arquivos **PDF** (`accept=".pdf,application/pdf"`), com validação no front-end e no back-end (extensão `.pdf`, MIME type, tamanho máximo de 10 MB e assinatura binária `%PDF-`).
   * Widget **Cloudflare Turnstile** obrigatório (resetado automaticamente após cada consulta ou limpeza).
   * Botões **Consultar** e **Limpar**.
   * `MVCResourceCommand` dedicado: `ValidarDocumentoMVCResourceCommand` (`mvc.command.name=/documento/validar`), que recebe o arquivo e `turnstileToken` via `multipart/form-data`, valida o PDF e o token na Cloudflare (`siteverify`) e retorna os metadados e o hash SHA-256 em JSON.

2. **Aba `Identificador do Arquivo`** (`IdentificadorArquivoFormComponent`)
   * Formulário com dois campos: **Código Verificador** e **Código CRC**, com validação de obrigatoriedade, tamanho e caracteres permitidos.
   * Widget **Cloudflare Turnstile** obrigatório (resetado automaticamente após cada consulta ou limpeza).
   * Botões **Consultar** e **Limpar**.
   * `MVCResourceCommand` dedicado: `ConsultarIdentificadorMVCResourceCommand` (`mvc.command.name=/documento/identificador`), que recebe `codigoVerificador`, `codigoCrc` e `turnstileToken` em JSON, valida os códigos e o token na Cloudflare (`siteverify`) e retorna o resultado em JSON.

---

## 🛡️ Configuração do Cloudflare Turnstile (Testes e Produção)

Por padrão, o módulo utiliza as **chaves oficiais de teste da Cloudflare** (que funcionam em `localhost` e sempre passam na validação):

* **Site Key (pública, enviada ao front-end):** `1x00000000000000000000AA`
* **Secret Key (privada, usada somente no backend Java):** `1x0000000000000000000000000000000AA`

Para testar cenários específicos (ex.: desafio interativo `3x00000000000000000000FF`, falha forçada `2x00000000000000000000AB` / `2x0000000000000000000000000000000AA`) ou configurar chaves de produção, basta definir as propriedades (ordem de precedência: JVM `-D` > variável de ambiente > `portal-ext.properties`):

```properties
# portal-ext.properties
autenticidade.documentos.turnstile.site.key=SUA_SITE_KEY
autenticidade.documentos.turnstile.secret.key=SUA_SECRET_KEY
```

Ou via variáveis de ambiente:
* `TURNSTILE_SITE_KEY`
* `TURNSTILE_SECRET_KEY`

---

## 🧪 Testes Unitários

### Back-end Java 21 (`JUnit 5` + `Mockito 5`)
```bash
mvn test
```

### Front-end Angular 21 (`Vitest` + `jsdom`)
```bash
mvn frontend:npm -Dfrontend.npm.arguments=test
```

---

## 📦 Compilação e Deploy no Liferay 7.4

Na raiz do workspace ou dentro de `modules/autenticidade-de-documentos`:

```bash
mvn clean package
```

Para compilar e copiar automaticamente o `.jar` para `${liferay.deploy.dir}`:

```bash
mvn clean package -Pdeploy
```

O pacote final é gerado em `target/autenticidade-de-documentos-1.3.0.jar` e disponibiliza o portlet **Autenticidade de Documentos** na categoria **Angular**.