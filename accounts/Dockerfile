
# start with a base image containing Java Runtime
FROM openjdk:21-ea-oracle

# Imformtion who maintains this image
LABEL maintainer="ms"

# Add the application jar to the image
COPY target/accounts-0.0.1-SNAPSHOT.jar accounts-0.0.1-SNAPSHOT.jar

#execute the application
ENTRYPOINT ["java","-jar", "accounts-0.0.1-SNAPSHOT.jar"]

