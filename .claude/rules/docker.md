---
paths:
  - "**/Dockerfile*"
  - "docker-compose*.yml"
---

# Docker

- Don't run `apt-get update` or scripts downloaded from elsewhere. Write the commands in the Dockerfile.
- Don't change the JVM memory settings or the base images unless the user asks. The heap is set as a percentage so that it adjusts to the memory of the server it runs on.
- Build steps must not change files that are tracked in git, such as `pom.xml`, in the checkout.
