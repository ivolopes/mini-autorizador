@REM ----------------------------------------------------------------------------
@REM Licensed to the Apache Software Foundation (ASF) under one
@REM or more contributor license agreements.  See the NOTICE file
@REM distributed with this work for additional information
@REM regarding copyright ownership.  The ASF licenses this file
@REM to you under the Apache License, Version 2.0 (the
@REM "License"); you may not use this file except in compliance
@REM with the License.  You may obtain a copy of the License at
@REM
@REM    http://www.apache.org/licenses/LICENSE-2.0
@REM
@REM Unless required by applicable law or agreed to in writing,
@REM software distributed under the License is distributed on an
@REM "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
@REM KIND, either express or implied.  See the License for the
@REM specific language governing permissions and limitations
@REM under the License.
@REM ----------------------------------------------------------------------------

@REM Apache Maven Wrapper startup batch script, version 3.3.2

@IF "%__MVNW_ARG0_NAME__%"=="" (SET "BASE_DIR=%~dp0") ELSE SET "BASE_DIR=%__MVNW_ARG0_NAME__%"

@SET MAVEN_PROJECTBASEDIR=%BASE_DIR%
@SET WRAPPER_JAR=%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.jar
@SET WRAPPER_PROPERTIES=%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.properties

@IF NOT EXIST "%JAVA_HOME%\bin\java.exe" (
  @FOR /F "tokens=*" %%i IN ('where java 2^>NUL') DO SET "JAVA_CMD=%%i"
) ELSE (
  SET "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
)

@IF "%JAVA_CMD%"=="" (
  @ECHO Error: JAVA_HOME is not set and java is not in PATH. 1>&2
  @EXIT /B 1
)

@IF NOT EXIST "%WRAPPER_JAR%" (
  @FOR /F "usebackq tokens=2 delims==" %%A IN (`findstr /i "wrapperUrl" "%WRAPPER_PROPERTIES%"`) DO SET "WRAPPER_URL=%%A"
  @IF NOT "%WRAPPER_URL%"=="" (
    @ECHO Downloading Maven Wrapper jar from %WRAPPER_URL%...
    @powershell -Command "Invoke-WebRequest -Uri '%WRAPPER_URL%' -OutFile '%WRAPPER_JAR%'" 2>NUL
  )
)

@"%JAVA_CMD%" ^
  -classpath "%WRAPPER_JAR%" ^
  "-Dmaven.multiModuleProjectDirectory=%MAVEN_PROJECTBASEDIR%" ^
  org.apache.maven.wrapper.MavenWrapperMain ^
  %*
