#!/bin/bash
#
# Entrypoint start script intended for container use.
# The script will block until the process exits or
# a SIGTERM / SIGINT signal is received and handled
# by the child process.
#

PATH=/usr/java/bin:/usr/local/java/bin:$PATH
SERVER=$(hostname)
SERVER_VMARGS="-Dking.platform=container "

SERVICE_NAME="ads-beacon-server-application"
SERVICE_MAIN="com.abm.beacon.AdsBeaconServer"
SERVICE_ARGS="container "

USAGE="Usage: service.sh (debug)"

EXIT_BROKEN_INSTALL=1
EXIT_NO_JAVA_FOUND=1
EXIT_NO_JVM_CONF_FOUND=1
EXIT_NO_SERVICE_RUNNING=4
EXIT_BAD_USER=5

DEBUG=0

verifyNotRoot() {
  if [[ "root" == "${USER}" ]]; then
    echo
    echo "ERROR: You can't start the server as user root"
    echo
    exit ${EXIT_BAD_USER}
  fi
}

setupBaseDir() {
  BINNAME="$0"
  [[ -L "$0" ]] && BINNAME=$(readlink "$0")
  STARTDIR=$(dirname ${BINNAME})
  cd ${STARTDIR}/..
  base_dir=$(pwd)

  debug_log "+ Setting base_dir to ${base_dir}"
}

setupClasspath() {
  if [[ ! -e ${base_dir}/lib ]]; then
    echo
    echo "ERROR: Missing lib directory"
    echo
    exit ${EXIT_BROKEN_INSTALL}
  fi

  CLASSPATH="$CLASSPATH:kservice"
  CLASSPATH="$CLASSPATH:$base_dir/conf"
  CLASSPATH="$CLASSPATH:/fjord/config"
  CLASSPATH="$CLASSPATH:$base_dir/resources"
  CLASSPATH="$CLASSPATH:$base_dir/lib/*"
}

setupJavaHome() {
  # If conf/java_home.conf exists, JAVA_HOME will be read from there
  if [[ -e ${base_dir}/conf/java_home.conf ]]; then
    source ${base_dir}/conf/java_home.conf
  fi

  if [[ -z "$JAVA_HOME" ]]; then
    echo
    echo "ERROR: JAVA_HOME is not set!"
    echo "ERROR: Define JAVA_HOME in system environment or in $base_dir/conf/java_home.conf"
    echo
    exit ${EXIT_NO_JAVA_FOUND}
  fi

  JAVA="$JAVA_HOME/bin/java"
  JAVA_VERSION=$($JAVA -version 2>&1 | awk '/version/{print $3}')
  debug_log "+ Using Java: $JAVA $JAVA_VERSION"
}

setupJavaArguments() {
  local APPLICATION_VMARGS_FILE
  local SYSTEM_VMARGS_FILE

  APPLICATION_VMARGS_FILE="${base_dir}/conf/vmargs.conf"
  SYSTEM_VMARGS_FILE="/fjord/config/vmargs.conf"

  if [[ -e "${APPLICATION_VMARGS_FILE}" ]]; then
    SERVER_VMARGS="$SERVER_VMARGS $(cat "${APPLICATION_VMARGS_FILE}" | sed -e '/^[#$]/d' -e 's/\r$//' | xargs)"
  else
    if [[ -e "${SYSTEM_VMARGS_FILE}" ]]; then
      SERVER_VMARGS="$SERVER_VMARGS $(cat "${SYSTEM_VMARGS_FILE}" | sed -e '/^[#$]/d' -e 's/\r$//' | xargs)"
    else
      echo
      echo "ERROR: Neither ${APPLICATION_VMARGS_FILE} nor ${SYSTEM_VMARGS_FILE} was not found"
      echo
      exit ${EXIT_NO_JVM_CONF_FOUND}
    fi
  fi
}

start_java() {
  cd "${base_dir}"
  mkdir -p "${base_dir}/logs"

  if [ ! -f "$base_dir/logs/gc.log" ]; then
    debug_log "+ Creating logs/gc.log"
    touch "$base_dir/logs/gc.log"
  fi

  SERVICE_ARGS="$SERVICE_ARGS $@"

  preStartup

  case $OSTYPE in
  cygwin)
    "$JAVA" ${SERVER_VMARGS} -cp "$(cygpath -wp $CLASSPATH)" ${SERVICE_MAIN} ${SERVICE_ARGS} 2>&1 &
    ;;
  *)
    ${JAVA} ${SERVER_VMARGS} -cp ${CLASSPATH} ${SERVICE_MAIN} ${SERVICE_ARGS} 2>&1 &
    ;;
  esac

  if [[ -z $! ]]; then
    echo
    echo "ERROR: Unable to start server"
    echo
    exit ${EXIT_NO_SERVICE_RUNNING}
  fi

  PID=$!
  debug_log "+ Java process PID: $PID"

  trap 'gracefulShutdown' SIGTERM SIGINT

  postStartup

  debug_log "+ Waiting for Java process"
  wait $PID

  echo
  debug_log "+ Java process terminated"

  postShutdown
  echo
}

gracefulShutdown() {
  echo "SIGTERM received, initiating graceful shutdown"
  kill -15 $PID

  preShutdown
}

preStartup() {
  if [[ -f "${base_dir}/bin/pre-startup.sh" ]]; then
    debug_log "+ Executing pre startup hook"
    source "${base_dir}/bin/pre-startup.sh"
  fi
}

postStartup() {
  if [[ -f "${base_dir}/bin/post-startup.sh" ]]; then
    debug_log "+ Executing post startup hook"
    source "${base_dir}/bin/post-startup.sh" ${PID}
  fi
}

preShutdown() {
  if [[ -f "${base_dir}/bin/pre-shutdown.sh" ]]; then
    debug_log "+ Executing pre shutdown hook"
    source "${base_dir}/bin/pre-shutdown.sh" ${PID}
  fi
}

postShutdown() {
  if [[ -f "${base_dir}/bin/post-shutdown.sh" ]]; then
    debug_log "+ Executing post shutdown hook"
    source "${base_dir}/bin/post-shutdown.sh"
  fi
}

if [[ "$1" == "debug" ]]; then
  DEBUG=1
fi

debug_log() {
  if [ $DEBUG -eq 1 ]; then
    echo $@
  fi
}

echo "${SERVICE_NAME} v1.0.0-SNAPSHOT Startup Script"
verifyNotRoot

setupBaseDir
setupJavaHome
setupClasspath
setupJavaArguments

start_java $@
