FROM eclipse-temurin:17-jdk-alpine AS build

WORKDIR /app

# Opciones para conexiones lentas o inestables: Maven corta una descarga trabada
# a los 60 s y la reintenta hasta 5 veces, en vez de quedarse esperando.
ENV MAVEN_ARGS="-B -Daether.connector.connectTimeout=20000 -Daether.connector.requestTimeout=60000 -Daether.connector.http.retryHandler.count=5"

COPY .mvn/ .mvn
COPY mvnw pom.xml ./

RUN chmod +x mvnw

# /root/.m2 es una caché compartida entre los 9 servicios: Maven y las librerías
# se descargan una sola vez en el PC, no una vez por servicio.
RUN --mount=type=cache,target=/root/.m2,sharing=locked ./mvnw -Pnube dependency:go-offline

COPY src ./src

RUN --mount=type=cache,target=/root/.m2,sharing=locked ./mvnw -Pnube clean package -Dmaven.test.skip=true


FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Sin privilegios de administrador dentro del contenedor (si alguien lo vulnera, no es root)
RUN addgroup -S -g 10001 origin && adduser -S -u 10001 -G origin origin \
    && mkdir -p /data/archivos && chown -R origin:origin /app /data

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

USER 10001

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
