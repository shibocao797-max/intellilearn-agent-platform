# Security

## Reporting

Do not publish API keys, passwords, tokens, private learner data, or exploit details in a public issue. Use GitHub's private vulnerability reporting when available. Otherwise contact the repository maintainer through a private channel before sharing sensitive reproduction material.

This repository does not currently promise a vulnerability-response SLA or a supported-version schedule. Check maintenance activity before using it in a production environment.

## Deployment Precautions

- Generate a random JWT signing secret of at least 32 characters. Replace every template credential and use separate application and database administrator accounts.
- Keep `config/local-secrets.yml`, private environment overrides, logs, uploads, and database backups outside Git.
- Do not expose development MySQL, Redis, or MinIO administration ports publicly.
- Restrict administration and API documentation access according to your deployment policy; use HTTPS at the reverse proxy.
- Back up before a database upgrade. The initialization scripts are not a safe replayable upgrade mechanism.
- Treat attachments and model-generated HTML, code, and resource content as untrusted input.
- Review external model providers' data handling before sending learner information to them.

Startup placeholder validation and CI checks reduce configuration mistakes; they are not a substitute for secret rotation, access controls, dependency reviews, or a deployment-specific security assessment.
