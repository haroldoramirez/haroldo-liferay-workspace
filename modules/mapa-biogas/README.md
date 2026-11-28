# Mapa Biogás (`mapa-biogas`)

Módulo híbrido desenvolvido para o **Liferay 7.4 CE**, replicando a arquitetura do módulo `autenticidade-de-documentos`: interface **SPA em Angular 21 (Zoneless e Standalone Components)** no front-end combinada com portlet e `MVCResourceCommand` **OSGi (Java 21)** no back-end. O empacotamento final gera um único artefato `.jar` pronto para deploy no servidor Liferay.

---

## 🛠️ Tecnologias e Ambiente

* **Liferay Portal:** 7.4 CE (BOM `7.4.3.132`)
* **Java / JDK:** JDK 21
* **Gerenciador de Build:** Apache Maven (integrado ao `haroldo-liferay-workspace`)
* **Front-end:** Angular `^21.0.0` (Zoneless + Standalone Components) + TypeScript `~5.9.0` + RxJS `~7.8.1`
* **Mapa:** Google Maps centralizado no Brasil (`-14.2350, -51.9253`, zoom `4`, idioma `pt-BR`)
* **Empacotador Front-end:** Angular CLI `^21.0.0` com builder `@angular/build:application` (esbuild / ES Modules)
* **Node.js (gerenciado via Maven):** `v22.14.0` (`frontend-maven-plugin` `1.15.0`)
* **Testes Unitários:** Vitest `^5.1.1` + jsdom `^29.1.1` (Angular) e JUnit 5 `5.11.4` + Mockito `5.14.2` (Java)
* **Empacotamento OSGi:** `bnd-maven-plugin` `7.0.0` (`biz.aQute.bndlib` `7.0.0` + `com.liferay.ant.bnd` `3.2.12`)

---

## 🗺️ Funcionalidades

A página principal (`MapaBiogasComponent`) carrega o **Google Maps** centralizado no **Brasil** com:

* **Marcadores de plantas de biogás** carregados via `MVCResourceCommand` (`/mapa/plantas`), seguindo o contrato JSON preparado para futura integração com API externa:
  ```json
  {
    "id": 1,
    "nome": "Usina Biogás Itaipu — Foz do Iguaçu",
    "latitude": -25.4081,
    "longitude": -54.5889,
    "codigo": "BIO-PR-001"
  }
  ```
* **Filtros por Região e Estado (UF)** em cascata + busca por nome/código + botão **Limpar filtros**:
  * O estado (UF) e a região (`Norte`, `Nordeste`, `Centro-Oeste`, `Sudeste`, `Sul`) são resolvidos automaticamente a partir do `codigo` e/ou das coordenadas `(latitude, longitude)`, mantendo compatibilidade mesmo quando a API retornar apenas `{ id, nome, latitude, longitude, codigo }`.
* **Painel lateral de plantas + detalhes da planta selecionada:** clicar em uma planta centraliza o mapa na localização exata, destaca o marcador e exibe seus metadados e link direto para o Google Maps.
* **Todos os marcadores visíveis desde o primeiro carregamento (com ou sem chave de API):**
  * **Sem chave:** utiliza o componente **Mapa Interativo (`MapaInterativoComponent`)** baseado em tiles do **Google Maps** (com fallback automático para OpenStreetMap) e projeção Web Mercator — exibindo **todos os pontos das plantas no Brasil** desde a primeira carga, atualizando e enquadrando automaticamente os marcadores ao filtrar por Região, Estado ou busca, com pan/zoom e popup clicável em cada marcador.
  * **Com chave (`mapa.biogas.google.maps.api.key` / `GOOGLE_MAPS_API_KEY`):** ativa a **Google Maps JavaScript API** com todos os marcadores simultâneos (`google.maps.Marker`), `InfoWindow` interativo e ajuste automático de enquadramento (`fitBounds`), com fallback automático para o modo interativo em caso de indisponibilidade.

---

## 🔌 Evolução Futura para API Externa

Os dados iniciais ficam em `src/main/resources/data/plantas-biogas.json` e são expostos pelo `ListarPlantasBiogasMVCResourceCommand` (`/mapa/plantas`) através do `PlantaBiogasProvider`. Quando a API externa estiver disponível, basta adaptar o `PlantaBiogasProvider` no back-end Java (ou apontar a URL) mantendo o mesmo contrato `{ id, nome, latitude, longitude, codigo }` no front-end Angular.

---

## 🔑 Configuração Opcional da Chave do Google Maps

Ordem de precedência: JVM `-D` > variável de ambiente > `portal-ext.properties`:

```properties
# portal-ext.properties
mapa.biogas.google.maps.api.key=SUA_GOOGLE_MAPS_API_KEY
```

Ou via variável de ambiente: `GOOGLE_MAPS_API_KEY`.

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

```bash
mvn clean package
# ou com deploy automático para ${liferay.deploy.dir}:
mvn clean package -Pdeploy
```
