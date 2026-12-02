# Mapa Biogás (`mapa-biogas`)

Módulo híbrido desenvolvido para o **Liferay 7.4 CE**, combinando uma interface **SPA em Angular 21 (Zoneless e Standalone Components)** + **OpenLayers (`ol`)** no front-end com portlet e `MVCResourceCommand` **OSGi (Java 21)** no back-end. 100% open-source, sem necessidade de chave de API paga.

---

## 🛠️ Tecnologias e Ambiente

* **Liferay Portal:** 7.4 CE (BOM `7.4.3.132`)
* **Java / JDK:** JDK 21
* **Gerenciador de Build:** Apache Maven (integrado ao `haroldo-liferay-workspace`)
* **Front-end:** Angular `^21.0.0` (Zoneless + Standalone Components) + TypeScript `~5.9.0` + RxJS `~7.8.1`
* **Mapa:** **OpenLayers (`ol ^10.11.0`)** centralizado no Brasil (`-14.2350, -51.9253`, zoom `4`) com camadas abertas da comunidade:
  * **OpenStreetMap** (`ol/source/OSM`)
  * **CARTO Claro** (`basemaps.cartocdn.com`)
  * **Satélite** (ESRI World Imagery)
  * **Relevo** (OpenTopoMap)
* **Empacotador Front-end:** Angular CLI `^21.0.0` com builder `@angular/build:application` (esbuild / ES Modules)
* **Node.js (gerenciado via Maven):** `v22.14.0` (`frontend-maven-plugin` `1.15.0`)
* **Testes Unitários:** Vitest `^5.1.1` + jsdom `^29.1.1` (Angular) e JUnit 5 `5.11.4` + Mockito `5.14.2` (Java)
* **Empacotamento OSGi:** `bnd-maven-plugin` `7.0.0` (`biz.aQute.bndlib` `7.0.0` + `com.liferay.ant.bnd` `3.2.12`)

---

## 🗺️ Funcionalidades

A página principal (`MapaBiogasComponent` + `MapaOpenlayersComponent`) carrega o **OpenLayers** centralizado no **Brasil** com:

* **Marcadores vetoriais de todas as plantas de biogás desde o primeiro carregamento** (`ol/layer/Vector` + `ol/Feature`), carregados via `MVCResourceCommand` (`/mapa/plantas`) no contrato JSON preparado para futura integração com API externa:
  ```json
  {
    "id": 1,
    "nome": "Usina Biogás Itaipu — Foz do Iguaçu",
    "latitude": -25.4081,
    "longitude": -54.5889,
    "codigo": "BIO-PR-001"
  }
  ```
* **Filtros em cascata por Região e Estado (UF)** + busca por nome/código + botão **Limpar filtros**:
  * Ao filtrar, o OpenLayers atualiza os marcadores no mapa e ajusta automaticamente o enquadramento (`view.fit`) sobre os pontos filtrados.
  * O estado (UF) e a região (`Norte`, `Nordeste`, `Centro-Oeste`, `Sudeste`, `Sul`) são resolvidos automaticamente a partir do `codigo` e/ou das coordenadas `(latitude, longitude)`.
* **Interação completa no mapa:** popup ancorado (`ol/Overlay`) ao clicar em um marcador ou na lista lateral, tooltip no hover, barra de escala métrica (`ScaleLine`), alternância de camadas abertas e controles de zoom/centralização no Brasil.

---

## 🔌 Evolução Futura para API Externa

Os dados iniciais ficam em `src/main/resources/data/plantas-biogas.json` e são expostos pelo `ListarPlantasBiogasMVCResourceCommand` (`/mapa/plantas`) através do `PlantaBiogasProvider`. Quando a API externa estiver disponível, basta adaptar o `PlantaBiogasProvider` no back-end Java mantendo o contrato `{ id, nome, latitude, longitude, codigo }` no front-end Angular.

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
