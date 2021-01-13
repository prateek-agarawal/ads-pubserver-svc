#!/bin/bash
#
### BEGIN INIT INFO
# Provides:          ads-beacon-server-application
# Required-Start:    $remote_fs $syslog
# Required-Stop:     $remote_fs $syslog
# Default-Start:
# Default-Stop:
# Short-Description: Start script for ads-beacon-server-application
# Description:       ads-beacon-server-application v1.0.0-SNAPSHOT
#                    start     starts the service
#                    stop      stops the service
### END INIT INFO
#

PATH=/usr/java/bin:/usr/local/java/bin:$PATH
DEBUG_PORT=9001
SERVER=$(hostname)
SERVER_VMARGS="-Dking.platform=on-prem "

SERVICE_NAME="ads-beacon-server-application"
SERVICE_MAIN="com.abm.beacon.AdsBeaconServer"
SERVICE_ARGS=""

USAGE="Usage: service.sh [-f --force] (start [debug] | stop)"

EXIT_BROKEN_INSTALL=1
EXIT_NO_JAVA_FOUND=1
EXIT_NO_JVM_CONF_FOUND=1

EXIT_BAD_ARGUMENTS=2
EXIT_SERVICE_RUNNING=3
EXIT_NO_SERVICE_RUNNING=4
EXIT_BAD_USER=5
EXIT_ILLEGAL_INVOCATION=6

do_rotate() {
    local logfile=$1
    local date=`date +%Y-%m-%d.%H%M`

    if [[ -f "$logfile" && ! -f "${logfile}.${date}" ]]; then
        mv -v "$logfile" "$logfile.${date}"
    fi
}

verifyNotRoot() {
   if [[ "root" = "${USER}" ]] ; then
        echo
        echo "ERROR: You can't start the server as user root"
        echo
        exit ${EXIT_BAD_USER}
   fi
}

verifySystemd() {
    local USING_SYSTEMD_FILE="${base_dir}/bin/using_systemd"

    if [[ "${SERVICE_INVOKER}" != "systemd" ]]; then
        echo "+ Non systemd invocation detected"
        if ! ${FORCE_START_WITHOUT_SYSTEMD} && [ -f ${USING_SYSTEMD_FILE} ]; then
            echo
            echo "ERROR: You must manage the server by using systemd:"
            echo "       systemctl "${FUNCNAME[1]}" ads-beacon-server-application"
            echo
            exit ${EXIT_ILLEGAL_INVOCATION}
        fi
    fi
}

setupBaseDir() {
    BINNAME="$0"
    [[ -L "$0" ]] && BINNAME=`readlink "$0"`
    STARTDIR=`dirname ${BINNAME}`
    cd ${STARTDIR}/..
    base_dir=`pwd`

    echo "+ Setting base_dir to ${base_dir}"

	# Check if the service is started from systemd
	# if not, put the pid file in the base dir
    if [[ "${SERVICE_INVOKER}" != "systemd" ]]; then
        PID_FILE="${base_dir}/pid.txt"
    else
        PID_FILE="/run/ads-beacon-server-application/ads-beacon-server-application.pid"
    fi
}

setupClasspath() {
    if  [[ ! -e ${base_dir}/lib ]]; then
        echo "ERROR: Missing lib directory"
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
    echo "Using Java Version: $JAVA"
}

setupJavaArguments() {
    local VMARGS_FILE

    if [[ "${VMARGS_OVERRIDE_FILE}" ]]; then
	    echo "+ WARNING: Using vmargs in file ${VMARGS_OVERRIDE_FILE} (VMARGS_OVERRIDE_FILE)"
	    VMARGS_FILE="${VMARGS_OVERRIDE_FILE}"
    else
	    VMARGS_FILE="${base_dir}/conf/vmargs.conf"
    fi

    if [[ -e "${VMARGS_FILE}" ]]
    then
        SERVER_VMARGS="$SERVER_VMARGS $(cat "${VMARGS_FILE}" | sed -e '/^[#$]/d' -e 's/\r$//' | xargs)"
    else
        echo "ERROR: ${VMARGS_FILE} was not found"
        exit ${EXIT_NO_JVM_CONF_FOUND}
    fi
}

setupJavaDebug() {
    echo "Classpath:"
    echo "$CLASSPATH"
    echo ""
    echo "Starting with debug options on port ${DEBUG_PORT}"
    SERVER_VMARGS="${SERVER_VMARGS} -Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=${DEBUG_PORT}"
}

getRunningPid() {
    # Because of Cygwin and Mac we can't run this line :(
    # PID=$(pgrep -f ${base_dir}/.+[j]etty)
    case $OSTYPE in
     cygwin)
         CPATH=$(cygpath -wp ${base_dir})
         ESCAPED_CPATH=$(echo "$CPATH" | sed 's/\\/\\\\/g')
         WINPID=$(wmic Path win32_process Where "CommandLine Like  '%%;${ESCAPED_CPATH}%%' and Caption='java.exe'" get processId | grep [0-9])
         STRIPPED_WINPID=$(echo "$WINPID" | sed 's/ //g')
         echo 'WINPID:' ${STRIPPED_WINPID}
         PID=$(ps | grep "java" | grep -E "[ ]+?[0..9]+?[ ]+?[0..9]+?[ ]+?[0..9]+?[ ]+?${STRIPPED_WINPID}[ ]?" | awk '{print $1}')
         ;;
     *)
          PID=$(ps x | grep "${base_dir}/" | grep [k]service | awk '{print $1}')
         ;;
    esac

    echo 'PID: ' ${PID}
}

check_uptime() {
	if [[ -f "/proc/uptime" ]]; then
		echo "+ Checking server uptime"
		up=$(cat /proc/uptime | awk '{printf("%.0f", $1)}')
		if [[ "$up" -lt 3600 ]]; then
			echo -e "\e[93m#"
			echo "# WARNING! Uptime of the server is less than 1 hour, the game version might not be up to date!"
			echo "#"

			version="n/a"
			if [[ -f "${base_dir}/meta-data/version" ]]; then
				version=$(cat ${base_dir}/meta-data/version)
			fi

			app=$(basename ${base_dir})
			live=$(curl --silent --connect-timeout 1 https://releaso.int.midasplayer.com/$app/server/default/live/meta-data/source.json | awk '/"version"/{print $3}' | sed -e "s/[\",]//g")

			echo "# Application version:"
			echo "#    Current server: $version"
			echo "#    Releaso / live: $live"
			echo "#"
			echo -e "\e[39m"
		fi
	fi
}

start_java() {
	PID_DIR=$(dirname ${PID_FILE})
	if [[ ! -e ${PID_DIR} ]]; then
		if [[ $(mkdir -p ${PID_DIR}) != 0 ]]; then
			echo
			echo "ERROR: The directory ${PID_DIR} could not be created!"
			echo
			exit ${EXIT_BROKEN_INSTALL}
		fi
	fi

    if [[ ! -z "$PID" ]]; then
        echo
        echo "ERROR: The server is already running!"
        echo
        ps -p $(echo ${PID} | sed 's/[\n ]/,/g') -o user,pid,pcpu,pmem,start,comm= | awk '{printf("  %s\n",$0)}'
        echo " "
        exit ${EXIT_SERVICE_RUNNING}
    fi

    if [[ -e "shutdown.txt" ]]; then
    	echo "Removing old shutdown.txt file"
    	rm shutdown.txt
    fi

    if [[ -e "updating.txt" ]]; then
    	echo "Removing old updating.txt file"
    	rm updating.txt
    fi

    cd ${base_dir}
    mkdir -p ${base_dir}/logs

    echo "+ Rotating log files"
    do_rotate "$base_dir/logs/jvm.log"
    do_rotate "$base_dir/logs/gc.log"

    SERVICE_ARGS="$SERVICE_ARGS $@"

    preStartup

    case $OSTYPE in
    cygwin)
        nohup "$JAVA" ${SERVER_VMARGS} -cp "`cygpath -wp $CLASSPATH`" ${SERVICE_MAIN} ${SERVICE_ARGS} > ${base_dir}/logs/jvm.log 2>&1 &
        ;;
    *)
        nohup ${JAVA} ${SERVER_VMARGS} -cp ${CLASSPATH} ${SERVICE_MAIN} ${SERVICE_ARGS} > ${base_dir}/logs/jvm.log 2>&1 &
        ;;
    esac

    if [[ -z $! ]]; then
        echo
        echo "ERROR: Unable to start server"
        exit ${EXIT_NO_SERVICE_RUNNING}
    else
        PID=$!
        echo ${PID} > ${PID_FILE}
        echo "+ Started $PID"
        touch ${base_dir}/logs/gc.log
        touch ${base_dir}/logs/jvm.log
        test -x /usr/bin/logger && logger -p warn -t service.sh "service started base_dir=$base_dir."

        postStartup
    fi
    echo
}

preStartup() {
    if [[ -f "${base_dir}/bin/pre-startup.sh" ]]; then
        source ${base_dir}/bin/pre-startup.sh
    fi
}

postStartup() {
    if [[ -f "${base_dir}/bin/post-startup.sh" ]]; then
        source ${base_dir}/bin/post-startup.sh ${PID}
    fi
}

preShutdown() {
    if [[ -f "${base_dir}/bin/pre-shutdown.sh" ]]; then
        source ${base_dir}/bin/pre-shutdown.sh ${PID}
    fi
}

postShutdown() {
    if [[ -f "${base_dir}/bin/post-shutdown.sh" ]]; then
        source ${base_dir}/bin/post-shutdown.sh
    fi
}

send_signal() {
    SIGNAL="-${1}"
    running=0
    for PID in ${@:2:10}
    do
		if $(kill ${SIGNAL} ${PID} > /dev/null 2>&1); then
		    running=$(( running + 1 ))
		fi
    done
    echo ${running}
}

start() {
    verifyNotRoot

    setupBaseDir
    setupJavaHome
    setupClasspath
    setupJavaArguments
    verifySystemd

    if [[ "$1" = "debug" ]]; then
        shift 1
        setupJavaDebug
    fi

    getRunningPid

    start_java $@
}

stop() {
    setupBaseDir
    verifySystemd
    getRunningPid

    if [[ -z "$PID" ]]; then
        echo
        echo "ERROR: No service running!"
        exit ${EXIT_NO_SERVICE_RUNNING}
    else
        preShutdown

        echo "+ Stopping process:"
        for p in ${PID}; do
            kill ${p}
            if [[ $? -eq 0 ]]; then
                echo "  $p [OK]"
                test -x /usr/bin/logger && logger -p warn -t service.sh "service stopped base_dir=$base_dir."
            else
                echo "  $p [FAILED]"
            fi
        done

		seconds=1
		while [[ $(send_signal 0 ${PID}) -gt 0 ]]; do
		    sleep 1
		    if [[ ${seconds} -gt 10 ]]; then
		        echo ""
		        echo "+ Killing processes"
		        send_signal 9 ${PID}
		        break
		    fi
		    echo -n "."
		    seconds=$(($seconds + 1))
		done

		postShutdown
    fi

    if [[ -e ${PID_FILE} ]]; then
        rm ${PID_FILE}
    fi
    echo
}

FORCE_START_WITHOUT_SYSTEMD=false
TEMP=`getopt -o f --long force -n 'service.sh' -- "$@"`
eval set -- "${TEMP}"

while true ; do
    case "$1" in
        -f|--force)
            FORCE_START_WITHOUT_SYSTEMD=true
            shift
        ;;
        --)
            shift
            break
        ;;
    esac
done

case $1 in
    start)
        shift 1
        start $@
    ;;
    stop)
        stop $2
    ;;
    *)
        echo "${SERVICE_NAME} v1.0.0-SNAPSHOT Startup Script"
        echo ${USAGE}
        exit ${EXIT_BAD_ARGUMENTS}
    ;;
esac
