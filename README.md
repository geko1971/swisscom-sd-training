# CPQ

CPQ is a solution for HPE Telco Service Orchestrator 5.3.0, generated from the `com.hpe.activator.maven:hpsa-solution-archetype:0.5.0` archetype. The Maven parent sets the Java compiler release to 17.

## Course chapters

The `main` branch is the starting point for the course exercises. Each chapter's official solution is on its own branch. Every branch starts from the previous chapter, so it is also the starting point for the next one.

| Chapter | Branch | Exercise |
| --- | --- | --- |
| 1 | `feature/chapter-1` | Add the missing `CPQDiscount` inventory bean (`src/main/solution/inventory/CPQDiscount.xml`) and its demo catalog rows. |
| 2 | `feature/chapter-2` | Create the `CPQ_CalculateQuoteItemTotal` workflow that calculates the quote item total. |
| 2.1 | `feature/chapter-2.1` | Bind the workflow to the `PROVISIONED_activate` transition in `Quote.dsd`. |
| 3 | `feature/chapter-3` | Create the `GenerateQuotePdf` custom workflow node (Java class and designer node XML). |
| 3.1 | `feature/chapter-3.1` | Create the `CPQ_GenerateQuotePdf` workflow. |
| 3.2 | `feature/chapter-3.2` | Add the `generatepdf` operation to `Quote.dsd`. |
| 4 | `feature/chapter-4` | Create a Quote instance through the SD REST API (`http/create-quote.http`). |

Do the exercise on your own branch first, then compare your work with the official solution:

```sh
# Show what the official solution of chapter 2 changes
git diff feature/chapter-1 feature/chapter-2

# Or check out the solution directly
git checkout feature/chapter-2
```

Set up the environment first, as described in [Demo setup for participants](#demo-setup-for-participants). The *Catalog inventory model* and *Download a quote PDF* sections describe the complete solution, as it is at the end of the course.

### Chapter 4: create a Quote through the REST API

`http/create-quote.http` is an IntelliJ HTTP Client file. It gets a token, creates an `ACTIVE` Quote for *Business Internet* with three configured options, reads the Quote back to check `totalitemcost`, and runs **Generate PDF**. Before you run it, create `http/http-client.private.env.json` with your SD password. Git ignores this file.

```json
{
  "local": {
    "password": "<your SD admin password>"
  }
}
```

Then select the `local` environment and run the requests in order.

## Demo setup for participants

Follow these steps in order to build the CPQ solution and run it in a local Service Director (SD) environment.

### 1. Check the prerequisites

| Requirement | Notes |
| --- | --- |
| Git | To clone this repository. |
| JDK 17 | Set `JAVA_HOME` to it. Run `mvn -version` and check that Maven reports Java 17. |
| Maven 3.9 | Used to build the solution ZIP. |
| Docker with Compose v2 | Docker Desktop, Rancher Desktop, or an equivalent. Give Docker at least 8 GB of memory. |
| Access to the SD base image | `msd-docker-virtual.bin.swisscom.com/sd-sp/sd-sp:5.4.1`. |
| Service Director license | Your own `license.dat` content. |

The SD image runs as `linux/amd64`. On Apple Silicon Macs, enable Rosetta emulation for x86/amd64 images in Docker Desktop.

### 2. Clone the repository

```sh
git clone <repository-url> cpq
cd cpq
```

Run all the following commands from the repository root.

### 3. Build the solution

```sh
mvn clean package
```

The build produces:

- `target/cpq-1.0.0.zip`, the solution package that SD imports and deploys at startup.
- `docker/pdf/extensions/cpq-common.jar`, the WireMock extension that stores generated PDFs.

Check that the package exists before you continue:

```sh
ls target/cpq-*.zip
```

### 4. Add your Service Director license

The repository contains an empty placeholder at `docker/sd/license.dat`. Open it and paste the full content of your license, then save it.

```sh
# Example: copy your license file over the placeholder
cp /path/to/your/license.dat docker/sd/license.dat
```

Check that the file is not empty:

```sh
test -s docker/sd/license.dat && echo "License OK" || echo "License is empty"
```

The license is personal. Do not commit it. To make Git ignore your local changes to the placeholder, run:

```sh
git update-index --skip-worktree docker/sd/license.dat
```

The Docker build copies the license into the SD image at `/opt/OV/ServiceActivator/license.dat`, and the `LICENSEFILE` variable in `docker/compose.yaml` points SD to it. If you change the license later, rebuild the image with `--build` (see step 6).

### 5. Log in to the image registry

Log in with the credentials you received for the registry that hosts the SD base image:

```sh
docker login msd-docker-virtual.bin.swisscom.com
```

### 6. Start the demo environment

```sh
docker compose -f docker/compose.yaml up --build --wait
```

Compose builds the SD image from `docker/sd/Dockerfile` and starts three services:

| Service | Purpose | Host port |
| --- | --- | --- |
| `sd` | Service Director with the CPQ solution | `8081` (`CPQ_SD_PORT`), SSH on `2222` |
| `postgres` | PostgreSQL 15 database for SD | `5432` |
| `wiremock-pdf` | Mock PDF storage service | `15020` (`CPQ_PDF_PORT`) |

On first start, SD imports and deploys CPQ during initial setup. This can take several minutes. The command returns when every service is healthy.

### 7. Verify the installation

1. Open the [Service Activator login page](http://localhost:8081/activator/jsf/login/login.jsf) and log in.
2. Check that the `CPQ` solution and the `CPQ::Quote::Quote` service are available.

To follow the SD startup and deployment logs, run:

```sh
docker compose -f docker/compose.yaml logs -f sd
```

To open a shell in the SD container over SSH, connect as `root` with password `secret`:

```sh
ssh -p 2222 root@localhost
```

### 8. Stop or reset the environment

Stop the containers and keep the data:

```sh
docker compose -f docker/compose.yaml down
```

Remove the containers and the database volume to start over from a clean deployment:

```sh
docker compose -f docker/compose.yaml down -v
```

### Troubleshooting

| Problem | Fix |
| --- | --- |
| Maven cannot resolve `com.hpe.activator` artifacts | Check that your Maven settings (`~/.m2/settings.xml`) give access to a repository that hosts the HPE artifacts. |
| Docker build fails at `COPY target/cpq-*.zip` | Run step 3 before starting Compose. |
| Docker build fails to pull the base image | Run `docker login` (step 5) and check that your account can access the image. |
| SD does not become healthy or reports a license error | Check that `docker/sd/license.dat` has your full license, then run `docker compose -f docker/compose.yaml up --build --wait` again. |
| Port `8081`, `15020`, or `5432` is already in use | Set `CPQ_SD_PORT` or `CPQ_PDF_PORT` before `docker compose up`, or stop the process that uses the port. |

The *HPE Telco Service Orchestrator 5.3.0 Customization Guide* covers the build setup in sections 11.2.1, 11.2.2, and 11.3.1. The Deployment Manager reads `src/main/solution/deploy.xml`, and `src/main/solution/version.xml` defines the solution name and version.

## Catalog inventory model

The four catalog beans are standalone inventory resources. Each has a string `ID` primary key. The quote reads products and items through the DSD `@bean` function, so new catalog data is available the next time SD evaluates the quote form.

| Table | Inventory relationship |
| --- | --- |
| `CPQ_PRODUCT` | Commercial product |
| `CPQ_PRODUCT_ITEM` | `PRODUCT_ID` references `CPQ_PRODUCT` |
| `CPQ_PRODUCT_ITEM_PRICE` | `PRODUCT_ITEM_ID` references `CPQ_PRODUCT_ITEM` |
| `CPQ_DISCOUNT` | Discounts keyed by code in `ID` |

Inventory Builder generates foreign keys that prevent deletion of a referenced product or item. An item's `ALLOWED_VALUES` holds a JSON array of enum values. Item names are unique per product because `@cpqitemoptions` uses them as the keys of the allowed-values map. Store prices and fixed discounts as integers in currency minor units, such as `1299` for EUR 12.99. Store percentage discounts in basis points, such as `750` for 7.5%.

The Deployment Manager uses automatic inventory deployment to generate the beans and database schema. The *HPE Telco Service Activator Inventory Guide* covers field types and foreign keys under *Resource Definitions*.

## Download a quote PDF

Open a `CPQ::Quote::Quote` in `PROVISIONED` or `ACTIVE` state and run **Generate PDF**. Open **Download PDF** in the operation result to download the file. The result also shows the PDF filename. For a Quote created with descriptor `001.01`, save the Quote under `001.02` to populate the new product fields before generating a PDF.

To run the operation over REST, send a synchronous `PUT /v2/{tenantid}/services/{servicekey}/operation/generatepdf?fullmeta=true` with an `X-Auth-Token` header and a standard operation request body such as `{"service":{"transactionid":"quote-pdf-1","service":{}}}`. The operation returns `pdffilename` and `pdfurl`.

Service Director sends the PDF to `http://wiremock-pdf:8080/api/pdf`. The browser link defaults to `http://localhost:15020/api/pdf/<filename>`. Set `CPQ_PDF_PORT` to publish WireMock on another port or `CPQ_PDF_PUBLIC_BASE_URL` to use a browser-accessible host or proxy URL.
