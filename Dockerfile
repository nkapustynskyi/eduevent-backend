FROM alpine:3.23 AS builder
ARG MAVEN_VERSION="3.10.0"
ARG JAVA_MAJOR_VERSION="25"
RUN apk add --no-cache openjdk${JAVA_MAJOR_VERSION}-jdk gettext
RUN mkdir /maven
RUN wget -O /maven/apache-maven-${MAVEN_VERSION}-bin.tar.gz https://dlcdn.apache.org/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz
WORKDIR /maven
RUN tar xzvf apache-maven-${MAVEN_VERSION}-bin.tar.gz
ENV PATH=/maven/apache-maven-${MAVEN_VERSION}/bin:$PATH
RUN mkdir -pv ~/.m2
RUN mkdir -pv /build
WORKDIR /build
COPY . .
RUN mvn -DskipTests clean install

FROM alpine:3.23
ARG USER="app-worker"
ARG JAVA_MAJOR_VERSION="25"
RUN apk add --no-cache openjdk${JAVA_MAJOR_VERSION}-jre
RUN mkdir /opt/app
RUN addgroup -S ${USER}
RUN adduser -G ${USER} -s /sbin/nologin -S -h /opt/app ${USER}
COPY --from=builder /build/target/*.jar /opt/app/app.jar
RUN find /opt/app -type d -exec chmod 0555 {} \;
RUN find /opt/app -type f -exec chmod 0444 {} \;
WORKDIR /opt/app
USER ${USER}:${USER}
EXPOSE 8080
ENTRYPOINT [ "java", "-jar", "app.jar" ]