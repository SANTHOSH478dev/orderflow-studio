# Azure App Service Deployment Guide (Tomcat 10.1 + Java 17 + Application Insights)

> **Status note:** Azure integration in OrderPulse is **configured but untested** in this repository until you provision an Application Insights resource and Azure App Service and verify live telemetry.

---

## 1. Prerequisites
- An Azure subscription
- Azure CLI (`az`) installed and signed in (`az login`)
- Built `target/orderpulse.war` (`mvn clean package`)
- An **Azure Database for MySQL – Flexible Server** instance initialized with `database/schema.sql` (and optionally `database/sample-data.sql`)

---

## 2. Create Azure Resources (Example CLI Commands)

```bash
# 1. Resource Group
az group create --name orderpulse-rg --location centralindia

# 2. Application Insights (Workspace-based)
az monitor app-insights component create \
  --app orderpulse-ai \
  --location centralindia \
  --resource-group orderpulse-rg

# Copy the connectionString from the output
az monitor app-insights component show \
  --app orderpulse-ai \
  --resource-group orderpulse-rg \
  --query connectionString -o tsv

# 3. App Service Plan + Web App (Java 17, Tomcat 10.1 on Linux)
az appservice plan create \
  --name orderpulse-plan \
  --resource-group orderpulse-rg \
  --sku B1 \
  --is-linux

az webapp create \
  --name orderpulse-demo-app \
  --resource-group orderpulse-rg \
  --plan orderpulse-plan \
  --runtime "TOMCAT:10.1-java17"
```

---

## 3. Configure Application Settings (Environment Variables)

Never hardcode secrets in `pom.xml`, `web.xml`, or `applicationinsights.json`. Configure them in **Azure Portal -> App Service -> Settings -> Environment variables**:

| Setting Name | Example Value | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:mysql://<server>.mysql.database.azure.com:3306/orderpulse_db?useSSL=true&requireSSL=true&serverTimezone=UTC` | Azure MySQL SSL JDBC URL |
| `DB_USER` | `orderpulse_admin` | MySQL username |
| `DB_PASSWORD` | `<your-strong-password>` | MySQL password |
| `APPLICATIONINSIGHTS_CONNECTION_STRING` | `InstrumentationKey=...;IngestionEndpoint=...` | Connects OpenTelemetry Java Agent to Application Insights |
| `APPLICATIONINSIGHTS_ROLE_NAME` | `OrderPulse` | Identifies app in Application Map |
| `DEMO_MODE` | `false` (set `true` only during live monitoring demos) | Enables `/api/demo/*` for ADMIN users |

### Enabling the OpenTelemetry Java Agent on Azure App Service
1. **Option A (Built-in Azure Portal toggle):** Open **App Service -> Monitoring -> Application Insights -> Turn on Application Insights**, select `orderpulse-ai`, and save. Azure App Service automatically injects `APPLICATIONINSIGHTS_CONNECTION_STRING` and attaches the Java agent for Tomcat runtimes.
2. **Option B (Custom Docker container):** Deploy the provided `Dockerfile` (which bundles `applicationinsights-agent-3.7.10.jar`, `azure/applicationinsights.json`, and `azure/setenv.sh`) to Azure Web App for Containers.

---

## 4. Deploy the WAR File

```bash
az webapp deploy \
  --resource-group orderpulse-rg \
  --name orderpulse-demo-app \
  --src-path target/orderpulse.war \
  --type war
```

Verify health:
```bash
curl https://orderpulse-demo-app.azurewebsites.net/health
```
Expected response: `{"status":"UP","database":"UP",...}`
