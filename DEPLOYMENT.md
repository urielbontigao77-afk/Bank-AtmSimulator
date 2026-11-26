# Deploying JavaBank on Render

This project is a Spring Boot server application, so GitHub Pages cannot host it. The Render Blueprint in `render.yaml` builds and runs it from `javabank/Dockerfile`.

## Deploy

1. Sign in to [Render](https://dashboard.render.com/).
2. Select **New** → **Blueprint** and connect the `urielbontigao77-afk/Bank-AtmSimulator` GitHub repository.
3. Select the `main` branch and apply the Blueprint.
4. Wait for the `bank-atm-simulator-demo` web service to finish deploying, then open its `onrender.com` URL.

The service uses Render's free plan. It uses SQLite at `data/javabank.db` with no persistent disk, so demo data can be lost when the service restarts or redeploys. Use fictional data only; this project is not suitable for real banking or customer information.

The GitHub Pages URL (`github.io`) will remain separate and will not run this Java application.
