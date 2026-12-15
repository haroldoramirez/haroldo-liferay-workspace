# Monitoramento Servidor Configuration (`monitoramento-servidor-config`)

Módulo OSGi independente (Java 21 / Liferay 7.4 CE) responsável por definir, registrar no **System Settings (Metatype)** e expor o serviço de configuração do monitoramento multi-nó do servidor Liferay (`MonitoramentoServidorConfiguration` e `MonitoramentoServidorConfigurationProvider`).

---

## 📦 O que este bundle exporta

* **Pacote exportado (`Export-Package`):** `monitoramento.servidor.configuration`
* **Serviço OSGi registrado:** `monitoramento.servidor.configuration.MonitoramentoServidorConfigurationProvider`
* **Metatype PID:** `monitoramento.servidor.configuration.MonitoramentoServidorConfiguration`
* **Categoria no Liferay:** *Painel de Controle → Configurações do Sistema → Plataforma → Monitoramento do Servidor (Cluster HTTP)*
* **Resource Bundle:** `content.Language`

---

## ⚙️ Configuração via `.config` (deploy em múltiplos nós)

Crie o arquivo `${LIFERAY_HOME}/osgi/configs/monitoramento.servidor.configuration.MonitoramentoServidorConfiguration.config`:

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

## 🛠️ Build, Testes e Deploy

Na raiz do módulo (`modules/monitoramento-servidor-config`):

```bash
mvn clean test
mvn clean install
mvn clean package -Pdeploy
```

> **Standalone:** fora do workspace pai, adicione `-Pstandalone`.

O artefato deployável é gerado em:

```text
target/monitoramento-servidor-config-1.3.0.jar
```

Copie este `.jar` (junto ao `monitoramento-servidor-1.3.0.jar`) para `${LIFERAY_HOME}/deploy` em cada nó do Liferay.
