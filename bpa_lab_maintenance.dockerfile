FROM gradle:jdk21-alpine AS build

WORKDIR /workdir/bpa_lab_maintenance_process
COPY bpa_lab_maintenance_process/build.gradle /workdir/bpa_lab_maintenance_process/build.gradle
COPY bpa_lab_maintenance_process/settings.gradle /workdir/bpa_lab_maintenance_process/settings.gradle
COPY bpa_lab_maintenance_process/src /workdir/bpa_lab_maintenance_process/src
RUN gradle clean build -x test

FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /workdir/bpa_lab_maintenance_process
COPY --from=build /workdir/bpa_lab_maintenance_process/build/libs/bpa_lab_maintenance_process.jar bpa_lab_maintenance_process.jar
COPY bpa_lab_maintenance_process/bpmn /workdir/bpa_lab_maintenance_process/bpmn
CMD ["java", "-jar", "bpa_lab_maintenance_process.jar"]
