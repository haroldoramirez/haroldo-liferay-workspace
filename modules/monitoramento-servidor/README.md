# Monitoramento do Servidor (`monitoramento-servidor`)

Módulo híbrido para **Liferay 7.4 CE**, replicado da arquitetura do `angular-liferay-start-portlet` (**Angular 21 Zoneless + Standalone Components** no front-end e **OSGi `MVCPortlet` + `MVCResourceCommand` em Java 21** no back-end), focado no monitoramento em tempo real das métricas e do status do servidor onde o Liferay está em execução.

---

## 📊 Funcionalidades Implementadas

### Back-end Java 21 / OSGi
* **Coleta via JMX / `java.lang.management` + `ReleaseInfo` (`ServerMetricsCollector`):**
  * **Status Geral & Alertas (`SAUDAVEL`, `ATENCAO`, `CRITICO`):** classificação automática baseada em limiares de Heap, RAM física, CPU, discos e detecção de deadlocks.
  * **CPU & Sistema Operacional:** uso de CPU do sistema, uso de CPU do processo JVM, número de núcleos e load average (via `PlatformMBeanServer`, sem dependência de pacotes proprietários no OSGi).
  * **Memória JVM & Física:** Heap, Non-Heap, RAM física, Swap e detalhamento por pools de memória (Metaspace, CodeCache, gerações do GC).
  * **Threads & Classes:** threads ativas, pico, daemon, total iniciadas, detecção de deadlocks, distribuição por estado (`RUNNABLE`, `WAITING`, `TIMED_WAITING`, `BLOCKED`, etc.) e classes carregadas/descarregadas.
  * **Garbage Collectors & Armazenamento:** execuções/tempo de cada coletor de lixo e ocupação de cada volume/disco acessível pela JVM.
  * **Ambiente & Liferay:** hostname, SO/arquitetura, versão/build do Liferay, servidor de aplicação (Tomcat), versão/vendor da JVM e uptime formatado.
* **Endpoints `MVCResourceCommand`:**
  * `GET /metricas/status` (`ObterMetricasServidorMVCResourceCommand`): retorna o snapshot completo em JSON com cabeçalhos `no-store`/`no-cache`.
  * `POST /metricas/gc` (`ExecutarGcMVCResourceCommand`): solicita Garbage Collection sob demanda e devolve o comparativo de Heap antes/depois e memória liberada.

### Front-end Angular 21 (Zoneless + Standalone)
* **Cabeçalho em Tempo Real:** indicador visual de status (`Saudável`, `Atenção`, `Crítico`), latência da coleta, pausa/retomada de auto-refresh, seletor de intervalo (`2s`, `5s`, `10s`, `30s`) e botão **Atualizar agora**.
* **Aba Visão Geral (`/`):**
  * Faixa de alertas ativos (ou confirmação de operação normal).
  * Cards KPI de **CPU (gauge circular SVG)**, **Memória Heap**, **Memória Física (RAM)** e **Threads & Uptime**.
  * **Gráficos SVG em tempo real** (últimas 30 amostras) para CPU (Sistema vs JVM) e Memória (Heap vs RAM).
  * Painel de **Armazenamento / Volumes** com barras de ocupação.
* **Aba Detalhes da JVM & Ambiente (`#/detalhes`):**
  * Grade completa de identificação do ambiente, Liferay e JVM.
  * Tabela de **Garbage Collectors** com botão **Solicitar GC** e retorno da memória liberada.
  * Distribuição visual de **Threads por Estado** e alerta de deadlock.
  * Detalhamento de todos os **Pools de Memória da JVM**.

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

Na raiz do módulo (`modules/monitoramento-servidor`):

```bash
mvn clean package
```

Para compilar e copiar automaticamente o `.jar` para `${liferay.deploy.dir}`:

```bash
mvn clean package -Pdeploy
```

O portlet será registrado na categoria **Angular** com o nome **Monitoramento do Servidor**.
