# Monitoramento do Servidor (`monitoramento-servidor`)

Módulo híbrido para **Liferay 7.4 CE**, replicado da arquitetura do `angular-liferay-start-portlet` (**Angular 21 Zoneless + Standalone Components** no front-end e **OSGi `MVCPortlet` + `MVCResourceCommand` + HTTP Whiteboard em Java 21** no back-end), focado no monitoramento em tempo real de **múltiplos nós Liferay via fan-out HTTP paralelo** e na **quantidade de requisições HTTP recebidas** por cada servidor.

---

## 📊 Funcionalidades Implementadas

### 1. Monitoramento Multi-Nó via Fan-out HTTP Paralelo (ex.: 9 nós)
* **Endpoint interno por nó (`MonitoramentoNodeServlet`):** exposto automaticamente via OSGi HTTP Whiteboard em cada instância Liferay:
  * `GET /o/monitoramento-servidor/internal/metrics`: devolve o snapshot completo do nó local em JSON.
  * `POST /o/monitoramento-servidor/internal/gc`: executa Garbage Collection na JVM daquele nó e devolve o comparativo de Heap antes/depois.
  * **Segurança:** autenticado por token compartilhado no cabeçalho `X-Monitoramento-Token` (comparação em tempo constante via `MessageDigest.isEqual`). Sem token configurado, apenas chamadas `loopback` são permitidas (`403` para origens externas).
* **Fan-out paralelo (`ClusterHttpMetricsClient`):** consulta todos os nós cadastrados simultaneamente (`CompletableFuture` + `java.net.http.HttpClient` com timeout configurável), mede a latência individual de cada nó e marca automaticamente como **`OFFLINE`** qualquer nó que falhe ou exceda o timeout sem travar a resposta dos demais.
* **GC direcionado por nó:** permite solicitar Garbage Collection na JVM de qualquer nó específico do cluster diretamente pela interface.

### 2. Monitoramento de Requisições HTTP Recebidas
* **Filtro HTTP OSGi (`MonitoramentoRequestMetricsFilter`) + `RequestMetricsTracker`:** contabiliza com janela deslizante de 60 segundos (e taxa recente de 10s) sem bloquear requisições:
  * Taxa em tempo real (**req/s**) e **pico de req/s** observado.
  * Volume no **último minuto (req/min)** e **total acumulado**.
  * Requisições **em andamento agora** (in-flight).
  * **Erros HTTP (4xx/5xx)** e **tempo médio de resposta (ms)**.
  * Ignora automaticamente as chamadas internas do próprio painel (`/monitoramento-servidor/internal/` e `/metricas/status`) para não inflar o tráfego real.
* **Integração Tomcat JMX (`Catalina:type=GlobalRequestProcessor,name=*`):** complementa os totais acumulados do conector HTTP/AJP do Tomcat e o tráfego de rede (**bytes recebidos / enviados**).
* **Visão Consolidada do Cluster:** soma `req/s`, `req/min`, total de requisições, requisições em andamento e erros HTTP de todos os nós online.

### 3. Métricas de Infraestrutura, JVM e Liferay
* **Status Geral & Alertas (`SAUDAVEL`, `ATENCAO`, `CRITICO`, `OFFLINE`)** por limiares de Heap, RAM, CPU, discos e deadlocks.
* **CPU & SO**, **Memória Heap/Non-Heap/RAM/Swap/Pools**, **Threads por estado + deadlocks**, **Garbage Collectors**, **Armazenamento/Discos** e **Ambiente/Liferay** (`ReleaseInfo`).

### 4. Interface Angular 21 (3 abas via `HashLocationStrategy`)
* **`/` (`Cluster & Requisições`):** KPIs consolidados do cluster, gráficos SVG em tempo real (`req/s` total do cluster e CPU/Heap médios) e tabela comparativa dos 9 nós com filtros (`Todos`, `Online`, `Com alerta`, `Offline`) e botão **Inspecionar**.
* **`#/no` (`Painel do Nó`):** seletor rápido de nó no topo, faixa dedicada de **Requisições HTTP Recebidas**, cards KPI (CPU, Heap, RAM, Threads/Uptime), gráficos SVG em tempo real (Requisições, CPU e Memória) e volumes de disco.
* **`#/detalhes` (`Detalhes da JVM & Ambiente`):** seletor rápido de nó, identificação do ambiente/Liferay, tabela de Garbage Collectors com botão **Solicitar GC (nó selecionado)**, distribuição de threads por estado e pools de memória.

---

## ⚙️ Como Configurar os 9 Nós Liferay

> **Módulo de configuração isolado:** a configuração OSGi (`MonitoramentoServidorConfiguration` e `MonitoramentoServidorConfigurationProvider`) foi isolada no bundle independente `modules/monitoramento-servidor-config` (`monitoramento-servidor-config-1.3.0.jar`). Faça o deploy de ambos os `.jar` em cada nó Liferay.

### Opção A — Via Painel de Controle (System Settings)
1. Acesse **Painel de Controle → Configurações do Sistema → Plataforma → Monitoramento do Servidor (Cluster HTTP)**.
2. Ative **Habilitar monitoramento multi-nó via HTTP**.
3. Em **URLs internas dos nós Liferay**, informe os 9 servidores (aceita `URL` ou `Apelido|URL`):
   ```text
   Nó 01|http://10.0.0.11:8080
   Nó 02|http://10.0.0.12:8080
   Nó 03|http://10.0.0.13:8080
   Nó 04|http://10.0.0.14:8080
   Nó 05|http://10.0.0.15:8080
   Nó 06|http://10.0.0.16:8080
   Nó 07|http://10.0.0.17:8080
   Nó 08|http://10.0.0.18:8080
   Nó 09|http://10.0.0.19:8080
   ```
4. Defina o **Token compartilhado do cluster** (mesmo valor em todos os nós) e o **Timeout HTTP por nó** (padrão `3000` ms).

### Opção B — Via arquivo `.config` em `osgi/configs/` (recomendado para deploy automatizado)
Crie o arquivo `${LIFERAY_HOME}/osgi/configs/monitoramento.servidor.configuration.MonitoramentoServidorConfiguration.config` em todos os 9 nós:

```properties
habilitarClusterHttp=B"true"
nosClusterUrls=[ \
  "Nó 01|http://10.0.0.11:8080", \
  "Nó 02|http://10.0.0.12:8080", \
  "Nó 03|http://10.0.0.13:8080", \
  "Nó 04|http://10.0.0.14:8080", \
  "Nó 05|http://10.0.0.15:8080", \
  "Nó 06|http://10.0.0.16:8080", \
  "Nó 07|http://10.0.0.17:8080", \
  "Nó 08|http://10.0.0.18:8080", \
  "Nó 09|http://10.0.0.19:8080" \
]
tokenAutenticacao="troque-por-um-segredo-forte"
timeoutHttpMs=I"3000"
```

---

## 🧪 Testes Unitários & Build

### Testes Java 21 (`JUnit 5` + `Mockito 5`)
```bash
mvn test
```

### Testes Angular 21 (`Vitest` + `jsdom`)
```bash
mvn frontend:npm -Dfrontend.npm.arguments=test
```

### Compilação e Deploy no Liferay 7.4
```bash
mvn clean package
mvn clean package -Pdeploy
```
