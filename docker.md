# Docker Expert Interview Guide 

## 1. Core Concepts and Internals

### 1.1 What is a container?
A container is an isolated Linux process. It shares the host kernel, but has its own:
- Filesystem view
- Network stack (namespace)
- Process tree (PID namespace)
- User mapping (user namespace)

### 1.2 What creates isolation?
Two Linux primitives:
- Namespaces: isolate processes, network, mounts, IPC, users, UTS
- Cgroups: limit and account CPU, memory, IO, PIDs

### 1.3 Container vs VM
| VM | Container |
| --- | --- |
| Full guest OS | Shares host kernel |
| Heavy, slower boot | Lightweight, fast start |
| Hardware-level isolation | Process-level isolation |

Mental model: VM is a house; container is a locked room.

### 1.4 Filesystems and layers
Docker images are made of layers (typically overlayfs).
- Each Dockerfile instruction adds a layer
- Layers are cached and shared between images
- Containers add a writable layer on top

### 1.5 Why containers for microservices?
- Same artifact in dev/test/prod
- Fast scale-out and recovery
- One service per process fits container model
- Immutable deployments with rollbacks

## 2. Images, Tags, and Registries

### 2.1 Image vs container
- Image: immutable template
- Container: running instance of an image

### 2.2 Tagging strategy (important in interviews)
- Use semantic versions: `orders:1.4.2`
- Avoid `latest` in production
- Add build metadata: `orders:1.4.2-20240210.sha`

### 2.3 Registries
Common registries:
- Docker Hub
- ECR, GCR, ACR, GitHub Container Registry

Key operations:
```bash
docker login
docker tag orders:1.4.2 registry.example.com/orders:1.4.2
docker push registry.example.com/orders:1.4.2
```

### 2.4 Multi-arch images
Build images for multiple platforms:
```bash
docker buildx build --platform linux/amd64,linux/arm64 -t org/orders:1.4.2 --push .
```

## 3. Dockerfile Mastery

### 3.1 Minimal Spring Boot Dockerfile
```dockerfile
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/orders.jar app.jar
ENTRYPOINT ["java","-jar","/app/app.jar"]
```

### 3.2 Multi-stage build (best practice)
```dockerfile
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
ENTRYPOINT ["java","-jar","/app/app.jar"]
```

### 3.3 Build cache optimization
- Copy `pom.xml` before `src` to cache dependencies
- Use `.dockerignore` to reduce context size
- Avoid invalidating layers with frequent changes

### 3.4 ENTRYPOINT vs CMD
- ENTRYPOINT: fixed executable
- CMD: default args or command override

### 3.5 Healthcheck
```dockerfile
HEALTHCHECK --interval=30s --timeout=3s \
  CMD curl -f http://localhost:8080/actuator/health || exit 1
```

### 3.6 Signals and PID 1
- PID 1 ignores some signals by default
- Use `exec` form to forward signals properly
- For Java, prefer `ENTRYPOINT ["java", ...]` not shell form

## 4. Runtime: Networking, Storage, and Config

### 4.1 Networks
Network types:
- bridge (default, single host)
- host (no isolation, best performance)
- overlay (multi-host, Swarm/K8s)

Common usage:
```bash
docker network create app-net
docker run --network app-net --name db postgres:15
docker run --network app-net --name app -p 8080:8080 orders:1.4.2
```

### 4.2 Volumes vs bind mounts
- Volume: managed by Docker, portable
- Bind mount: host path, good for dev

```bash
docker volume create pgdata
docker run -v pgdata:/var/lib/postgresql/data postgres:15
```

### 4.3 Environment configuration
```bash
docker run \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/orders \
  orders:1.4.2
```

## 5. Docker Compose (local orchestration)

### 5.1 Example for Spring Boot + Postgres
```yaml
version: "3.8"
services:
  app:
    image: orders:1.4.2
    ports:
      - "8080:8080"
    depends_on:
      - db
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://db:5432/orders

  db:
    image: postgres:15
    environment:
      POSTGRES_PASSWORD: secret
```

Use:
```bash
docker compose up -d
docker compose logs -f app
```

## 6. Performance and JVM-in-Container Tuning

### 6.1 JVM memory
Always consider container memory limits:
```bash
-XX:MaxRAMPercentage=75.0
-XX:InitialRAMPercentage=50.0
```

### 6.2 CPU limits
```bash
docker run --cpus="1.5" --memory="512m" orders:1.4.2
```

### 6.3 Spring Boot optimizations
- Enable layered JARs for faster image rebuilds
- Use buildpacks for standardized images:
```bash
./mvnw spring-boot:build-image
```

## 7. Security and Hardening

### 7.1 Run as non-root
```dockerfile
RUN useradd -r -u 1001 appuser
USER appuser
```

### 7.2 Reduce attack surface
- Use minimal base images (distroless or slim)
- Remove build tools from final image
- Use `--read-only` where possible

### 7.3 Capabilities and seccomp
- Drop unnecessary capabilities:
```bash
docker run --cap-drop ALL --cap-add NET_BIND_SERVICE ...
```

### 7.4 Secrets
- Avoid baking secrets into images
- Use env vars, files, or secret managers

## 8. Observability and Troubleshooting

### 8.1 Logs and shell
```bash
docker logs -f <id>
docker exec -it <id> sh
```

### 8.2 Inspect and stats
```bash
docker inspect <id>
docker stats
```

### 8.3 Common issues
- Port conflicts: check `-p` mappings
- DNS issues: ensure same network
- Slow builds: optimize layers and `.dockerignore`
- OOMKilled: set JVM max RAM and memory limits

## 9. Interview Scenarios and Model Answers

### 9.1 "Explain how Docker isolates processes."
Answer: "Docker uses Linux namespaces for isolation and cgroups for resource control. It packages a process with its own filesystem view, network stack, and PID tree."

### 9.2 "Why not use latest tag in prod?"
Answer: "It is mutable and breaks repeatability. Use explicit versions and immutable digests for rollback and auditing."

### 9.3 "What happens when a container's main process exits?"
Answer: "The container stops. Orchestration or restart policy determines if it should be restarted."

### 9.4 "How do you optimize image build time?"
Answer: "Order layers by stability, cache dependencies early, use multi-stage builds, and keep build context small."

### 9.5 "How do you debug a container that keeps crashing?"
Answer: "Start it with a shell override, inspect logs, check exit code, validate env vars, and verify the entrypoint."

### 9.6 "How do you handle config in Dockerized Spring Boot?"
Answer: "Use env vars or external config. Avoid embedding config into images. Use profiles and secret managers."

### 9.7 "What is PID 1 problem?"
Answer: "PID 1 does not handle signals and zombies the same way. Use exec form in ENTRYPOINT or an init process."

### 9.8 "Explain Docker networking in one minute."
Answer: "By default containers run in a bridge network. User-defined networks provide DNS-based service discovery. Host network removes isolation for performance."

### 9.9 "How do you make containers secure?"
Answer: "Run as non-root, reduce base image size, drop capabilities, use read-only FS, and scan images."

### 9.10 "Why multi-stage builds?"
Answer: "They separate build and runtime, reducing image size and attack surface."

## 10. Most Used Commands (with use cases)

### 10.1 Build and run
```bash
docker build -t orders:1.4.2 .
docker run -p 8080:8080 orders:1.4.2
```

### 10.2 List and clean
```bash
docker ps
docker ps -a
docker images
docker system prune
```

### 10.3 Logs and debug
```bash
docker logs -f <id>
docker exec -it <id> sh
docker inspect <id>
```

### 10.4 Networking
```bash
docker network ls
docker network create app-net
docker network inspect app-net
```

### 10.5 Volumes
```bash
docker volume ls
docker volume create pgdata
docker volume inspect pgdata
```

### 10.6 Compose
```bash
docker compose up -d
docker compose logs -f app
docker compose down -v
```

## 11. Typical Use Cases

### 11.1 Local development
- Run database and dependencies in Compose
- Hot reload app on host, containerize only dependencies

### 11.2 CI/CD build
- Build image, run tests, push to registry
- Use tags per build and immutable digests

### 11.3 Production deploy
- Pull immutable image
- Run behind orchestration (Kubernetes, ECS, Swarm)
- Monitor health and restart policies

## 12. Quick Recall Statements
- "A container is an isolated process with namespaces and cgroups."
- "Images are immutable; containers are disposable."
- "If PID 1 exits, the container exits."
- "Multi-stage builds reduce image size and attack surface."
- "Use explicit tags, not latest, for production."


----------------------------------------

Docker images are made of read-only layers. At runtime, Docker adds one writable layer and merges them using OverlayFS. The container sees a single filesystem. When a file is read, it’s served from the image layers. When it’s modified, copy-on-write copies it into the writable layer and changes only that copy.

        ┌─────────────────────────┐
        │   Container View ( / )  │  ← what app sees
        └─────────────────────────┘
                    │
        ┌─────────────────────────┐
        │   Writable Layer        │  ← container changes
        └─────────────────────────┘
        ┌─────────────────────────┐
        │   App Layer             │  ← COPY app.jar
        └─────────────────────────┘
        ┌─────────────────────────┐
        │   Java Layer            │  ← JRE
        └─────────────────────────┘
        ┌─────────────────────────┐
        │   OS Base Layer         │  ← Linux
        └─────────────────────────┘

Docker stacks read-only image layers and adds one writable layer on top. The container sees one merged filesystem.

-------------------------------------

Before write:

[ Writable Layer ]   → empty <br>
[ Image Layers  ]   → libc.so

After write:

[ Writable Layer ]   → libc.so (copied + modified) <br>
[ Image Layers  ]   → libc.so (unchanged)

Reads come from shared layers. First write triggers a copy-up into the writable layer teh update the changes

Delete: Deletes don’t remove files from image layers. Docker creates a whiteout file to hide them.
[ Writable Layer ]   →  ❌ libc.so (whiteout marker) <br>
[ Image Layers  ]   →  libc.so (still exists)

Merged View:
→ File is hidden

-------------------------
## Storage on host the file system

**/var/lib/docker/overlay2/**

java17-layer/ <br>
diff/usr/bin/java

java21-layer/ <br>
diff/usr/bin/java

container-A-writable/ <br>
diff/

container-B-writable/ <br>
diff/


## At Runtime how container sees
Container A sees:

[ writable-A ] [ app-layer ] <br>
[ java17-layer ] [ os-layer ]

Container B sees:

[ writable-B ] [ app-layer ] <br>
[ java21-layer ] [ os-layer ]

-----------------------------------------

Docker stores image layers as directories under /var/lib/docker. Identical layers are stored only once and shared. At runtime, Docker uses OverlayFS to mount selected layer directories read-only plus one writable directory into a merged filesystem. Each container runs in its own mount namespace, so it sees only its own merged filesystem, even though the underlying files live on the host.

## Containers do NOT “use the host filesystem”. They use a filesystem that is stored on the host.

The host is a library. Containers are illusions created by mount tricks.


## How docker inspect shows layer chains
docker inspect shows the image layer chain in RootFS.Layers and the actual OverlayFS mount configuration in GraphDriver.Data, including LowerDir, UpperDir, and MergedDir. This is exactly how Docker stacks image layers and the container writable layer to form the container filesystem.
<br>
The logical chain (RootFS.Layers)
The physical mount wiring (GraphDriver.Data)

 - docker inspect <container-id>

This returns a huge JSON. The interesting parts are:
- GraphDriver
- RootFS
- Mounts

------------------------------------------

100 containers can mount the same lowerdir layers

Each has its own upperdir

Kernel enforces isolation

Disk usage is minimal

Copy-on-write is automatic

## The interview-grade explanation

Docker uses OverlayFS by mounting image layers as lowerdir, the container writable layer as upperdir, and exposes a merged directory which becomes the container’s root filesystem. The mount command looks like mount -t overlay overlay -o lowerdir=...,upperdir=...,workdir=... merged_dir.
<br><br>
Image layers → go into LowerDir <br>
Container layer → becomes UpperDir
## Containers are not VMs. They are mount tricks plus namespaces.

