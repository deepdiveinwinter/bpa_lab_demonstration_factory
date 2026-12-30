FROM gradle:jdk21-alpine AS build

WORKDIR /workdir/bpa_lab_iot_checker
COPY bpa_lab_iot_checker/build.gradle /workdir/bpa_lab_iot_checker/build.gradle
COPY bpa_lab_iot_checker/settings.gradle /workdir/bpa_lab_iot_checker/settings.gradle
COPY bpa_lab_iot_checker/src /workdir/bpa_lab_iot_checker/src
RUN gradle clean build -x test

FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /workdir/bpa_lab_iot_checker
COPY --from=build /workdir/bpa_lab_iot_checker/build/libs/bpa_lab_iot_checker.jar bpa_lab_iot_checker.jar
CMD ["java", "-jar", "bpa_lab_iot_checker.jar"]
