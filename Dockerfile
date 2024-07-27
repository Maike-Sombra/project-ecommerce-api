# Estágio 1: Build da aplicação
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

# Copia apenas o pom.xml primeiro para cachear as dependências Maven
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copia o código-fonte e gera o JAR executável
COPY src ./src
RUN mvn clean package -DskipTests -B

# Estágio 2: Runtime leve e seguro
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Cria usuário não-root por segurança
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

# Copia o artefato gerado no estágio anterior
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

# Flags de otimização de memória para containers
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]