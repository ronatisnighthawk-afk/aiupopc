# Builds RuoYi-Vue-Plus inside Docker, so no local JDK or Maven is needed.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
# 国内构建：依赖和插件都走镜像（pom 里的华为云源只管依赖，插件默认还是去中央仓库）
ARG MAVEN_MIRROR=https://maven.aliyun.com/repository/public
RUN printf '<settings><mirrors><mirror><id>cn</id><mirrorOf>*</mirrorOf><url>%s</url></mirror></mirrors></settings>' "$MAVEN_MIRROR"     > /usr/share/maven/conf/settings.xml
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp clean package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre
WORKDIR /ruoyi/server
COPY --from=build /src/ruoyi-admin/target/ruoyi-admin.jar app.jar
ENV TZ=Asia/Shanghai LANG=C.UTF-8 LC_ALL=C.UTF-8 JAVA_OPTS=""
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java -Djava.security.egd=file:/dev/./urandom -XX:+UseZGC $JAVA_OPTS -jar app.jar"]
