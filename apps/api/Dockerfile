FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
RUN ./gradlew --no-daemon -q dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon -q bootJar && cp build/libs/*-SNAPSHOT.jar /app.jar

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 app
WORKDIR /app
COPY --from=build /app.jar /tmp/app.jar
# 한 번 띄워 보며 읽은 클래스를 app.jsa에 모아 둔다. 켜지는 시간이 줄어든다.
RUN java -Djarmode=tools -jar /tmp/app.jar extract --destination . && rm /tmp/app.jar \
  && SPRING_DATASOURCE_URL=jdbc:h2:mem:cds SPRING_PROFILES_ACTIVE=cloud \
     java -XX:ArchiveClassesAtExit=app.jsa -Dspring.context.exit=onRefresh -jar app.jar > /dev/null \
  && test -s app.jsa
USER app
# 매일 새벽 4시 수집이 한국 시간으로 돌게 한다.
ENV TZ=Asia/Seoul JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:SharedArchiveFile=app.jsa"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
